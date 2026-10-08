package com.sunsheen.hearken.hkbdst.dataimport;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sunsheen.hearken.hkbdst.dataimport.util.DataImportStorage;
import com.sunsheen.hearken.hkbdst.dataimport.util.ImportRecordState;
import com.sunsheen.jfids.system.bizass.port.IDataPort;

import cn.hutool.json.JSONUtil;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 数据导入 · 导入文件下载接口。
 *
 * 请求：GET /data/downloadDataImportFile?data_import_record_id=xxx
 *
 * 前端只传导入记录ID，不接触服务器磁盘路径：本接口按ID查导入记录表（bdst_data_import_record）拿到
 * 落盘文件路径，校验文件确实位于上传落盘目录内且存在后，把文件流直接写回 HTTP 响应
 * （Content-Disposition 带原始文件名，浏览器按原文件名保存）。
 *
 * 为什么不用平台构件（@WebRemote + setReturns(byte[], fileName)）：
 *  1) 平台的文件返回把整个文件读进内存（byte[]），且下载文件名由 URL 后缀决定，中文名与后缀不好对齐；
 *  2) 构件里直接写响应后，平台仍会再包一层 JSON 返回，响应已提交时会留下服务端异常日志与错误提示。
 * 本接口与 InsertDbConfigController 同一做法：自写 @RestController，流式回写、按记录ID定位文件。
 *
 * 失败一律以 JSON {code, msg} + 对应 HTTP 状态码返回，前端据此提示，不会让浏览器落下一个打不开的“文件”。
 */
@RestController
@RequestMapping("/data")
public class DataImportFileDownloadController {

    private static final Logger logger = LoggerFactory.getLogger(DataImportFileDownloadController.class);

    /** 下载缓冲区大小：按块回写，避免把文件整体读进内存 */
    private static final int BUFFER_SIZE = 8192;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    private IDataPort queryDataForList;

    @Autowired
    private DataImportStorage storage;

    /**
     * 下载某条导入记录对应的原始文件（Excel / CSV）。
     *
     * @param dataImportRecordId 导入记录ID（前端导入记录列表的 data_import_record_id）
     * @param response           文件流写回的目标响应
     */
    @GetMapping("/downloadDataImportFile")
    public void downloadDataImportFile(
            @RequestParam(value = "data_import_record_id", required = false) String dataImportRecordId,
            HttpServletResponse response) throws IOException {
        String recordId = dataImportRecordId == null ? "" : dataImportRecordId.trim();
        if (recordId.isEmpty()) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "参数 data_import_record_id 必传（导入记录ID）");
            return;
        }

        // 1. 按记录ID查库：磁盘路径只存在于数据库里，前端拿不到也不需要知道
        Map<String, Object> record = loadRecord(recordId);
        if (record == null) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, "导入记录不存在或已被删除");
            return;
        }
        String filePath = str(record.get("file_path"));
        if (filePath.isEmpty()) {
            writeError(response, HttpServletResponse.SC_NOT_FOUND, "该导入记录没有关联可下载的文件");
            return;
        }
        String fileName = str(record.get("file_name"));
        if (fileName.isEmpty()) {
            // 兜底用落盘文件名（UUID + 后缀），至少保证下载下来的文件能打开
            fileName = Paths.get(filePath).getFileName().toString();
        }

        // 2. 校验文件可用性：只允许读取上传落盘目录内的文件（防目录穿越/越权读取），且必须是真实文件
        Path file;
        try {
            file = storage.resolveLandedFile(filePath);
        } catch (RuntimeException e) {
            logger.warn("导入文件下载失败：记录ID={}，落盘路径={}，原因={}", recordId, filePath, e.getMessage());
            writeError(response, HttpServletResponse.SC_NOT_FOUND, "导入文件不存在或已被清理，无法下载");
            return;
        }

        // 3. 文件流写回响应：类型、下载文件名（中文按 RFC 5987 编码）、长度都给全，浏览器直接保存
        writeFile(response, file, fileName);
        logger.info("导入文件下载完成：记录ID={}，文件={}，大小={}字节", recordId, fileName, lengthOf(file));
    }

    /** 按主键查询导入记录（复用重跑用的同一数据映射，读到的 file_path/file_name 与执行阶段完全一致） */
    private Map<String, Object> loadRecord(String recordId) {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", ImportRecordState.ID_SELECT_RECORD_BY_ID);
        param.put(ImportRecordState.FIELD_RECORD_ID, recordId);
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    /**
     * 把落盘文件按块写回响应。
     *
     * Content-Disposition 同时给出 filename（兼容老浏览器）与 filename*=UTF-8''（中文/空格按规范编码），
     * 前端也能据此头还原原始文件名。
     */
    private void writeFile(HttpServletResponse response, Path file, String fileName) throws IOException {
        String encodedName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName);
        response.setContentLengthLong(Files.size(file));
        // 按块回写，不把整个文件读进内存（上传上限 50MB，但仍按流处理）
        try (InputStream in = Files.newInputStream(file);
                OutputStream out = response.getOutputStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
    }

    /** 下载失败：以 JSON 返回提示语（前端按 blob 读文本后取 msg 展示），不返回文件流 */
    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", status);
        body.put("msg", message);
        response.getWriter().write(JSONUtil.toJsonStr(body));
    }

    private long lengthOf(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return 0L;
        }
    }

    private String str(Object value) {
        return value == null ? "" : value.toString().trim();
    }
}
