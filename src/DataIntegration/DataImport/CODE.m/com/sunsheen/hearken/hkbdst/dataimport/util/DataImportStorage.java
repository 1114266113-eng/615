package com.sunsheen.hearken.hkbdst.dataimport.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.jfids.system.bizass.port.IDataPort;

/**
 * 数据导入的上传落盘配置与文件落地工具。
 *
 * <p>落盘目录按以下优先级解析，做到“可运维调整、可环境隔离、开箱可用”：
 * <ol>
 *   <li>数据映射 {@code DataImportDir.uploadDir}（.data 类型，运维改配置即可生效，无需重新打包）</li>
 *   <li>配置项 {@code hearken.data-import.upload-dir}（application*.yml，按环境隔离）</li>
 *   <li>兜底目录 {@link #DEFAULT_UPLOAD_DIR}</li>
 * </ol>
 *
 * <p>所有对外暴露的读取入口都强制校验路径必须位于落盘目录内，避免通过 file_path 参数越权读取服务器任意文件。
 */
@Service
public class DataImportStorage {

    private static final Logger logger = LoggerFactory.getLogger(DataImportStorage.class);

    /** 兜底落盘目录（与 /app/data/hkbdst2026 下其它模块的数据目录保持一致） */
    public static final String DEFAULT_UPLOAD_DIR = "/app/data/hkbdst2026/dataimport";

    /** 落盘目录的数据映射 dataId */
    public static final String UPLOAD_DIR_DATA_ID = "DataImportDir.uploadDir";

    /** 允许上传的文件后缀 */
    private static final String[] ALLOWED_EXTENSIONS = {".xlsx", ".csv" };

    @Autowired
    @Qualifier("DaoEngine")
    private IDataPort daoEngine;

    @Value("${hearken.data-import.upload-dir:}")
    private String configuredUploadDir;

    /** 解析落盘目录（始终返回绝对路径） */
    public String resolveUploadDir() {
        String fromDataMapping = null;
        try {
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", UPLOAD_DIR_DATA_ID);
            Object text = daoEngine.executeFunc("getText", param);
            fromDataMapping = text == null ? null : text.toString().trim();
        } catch (Exception e) {
            // 数据映射未配置时不算错误，继续走配置项/兜底目录
            logger.debug("读取上传落盘目录数据映射[{}]失败：{}", UPLOAD_DIR_DATA_ID, e.getMessage());
        }
        if (fromDataMapping != null && !fromDataMapping.isEmpty()) {
            return normalize(fromDataMapping);
        }
        if (configuredUploadDir != null && !configuredUploadDir.trim().isEmpty()) {
            return normalize(configuredUploadDir.trim());
        }
        return normalize(DEFAULT_UPLOAD_DIR);
    }

    /** 上传文件落盘：重命名为 UUID + 原后缀，返回落盘后的绝对路径 */
    public Path land(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("上传文件为空，请重新选择 Excel 文件");
        }
        String originalName = file.getOriginalFilename();
        String extension = extensionOf(originalName);
        validateExtension(extension);

        Path dir = Paths.get(resolveUploadDir());
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("创建上传落盘目录失败：" + dir + "，" + e.getMessage(), e);
        }
        Path target = dir.resolve(UUID.randomUUID().toString().replace("-", "") + extension).normalize();
        if (!target.startsWith(dir)) {
            throw new RuntimeException("非法的落盘路径：" + target);
        }
        try {
            file.transferTo(target);
        } catch (IOException | IllegalStateException e) {
            throw new RuntimeException("上传文件落盘失败：" + e.getMessage(), e);
        }
        logger.info("Excel 导入文件已落盘：{}（原始文件名：{}）", target, originalName);
        return target;
    }

    /**
     * 校验并解析已落盘文件路径。
     * 只允许读取落盘目录内的文件，防止 file_path 参数被构造为任意路径。
     */
    public Path resolveLandedFile(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new RuntimeException("参数 file_path 必传（请先调用 ExcelImportParse 接口上传并解析文件）");
        }
        Path dir = Paths.get(resolveUploadDir()).toAbsolutePath().normalize();
        Path path = Paths.get(filePath.trim()).toAbsolutePath().normalize();
        if (!path.startsWith(dir)) {
            throw new RuntimeException("文件路径必须位于上传落盘目录内：" + dir);
        }
        if (!Files.isRegularFile(path)) {
            throw new RuntimeException("文件不存在或不可读：" + path);
        }
        String extension = extensionOf(path.getFileName().toString());
        validateExtension(extension);
        return path;
    }

    private void validateExtension(String extension) {
        for (String allowed : ALLOWED_EXTENSIONS) {
            if (allowed.equalsIgnoreCase(extension)) {
                return;
            }
        }
        throw new RuntimeException("仅支持 .xlsx / .csv 格式的文件，当前文件后缀：" + (extension.isEmpty() ? "无" : extension));
    }

    private String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        if (index < 0) {
            return "";
        }
        return fileName.substring(index).toLowerCase();
    }

    private String normalize(String dir) {
        return Paths.get(dir).toAbsolutePath().normalize().toString();
    }
}
