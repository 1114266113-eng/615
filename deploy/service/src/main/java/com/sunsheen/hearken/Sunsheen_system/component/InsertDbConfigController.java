package com.sunsheen.hearken.Sunsheen_system.component;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import lombok.extern.slf4j.Slf4j;

/**
 * 数据库 配置（数据源类型）新增/编辑，含数据库驱动 jar 上传。
 *
 * 驱动上传不再依赖平台 FileUploadComponent，而是参照 Sqldm 目录（/app/data/hkbdst2026/sqldm）
 * 已验证成功的方式由本类自己落盘，原因：
 *  1) 平台 FileUpload 会原样使用 DM 的 CDATA 内容作为目标路径，
 *     而 DbConfig.uploadJar 的 CDATA 带大量前导空格缩进，平台不会 trim，导致写不到真实目录；
 *  2) 平台不会自动创建目录，也不会在写入失败时抛异常，
 *     而是静默返回“拼好的预期路径”，造成“前端提示成功、磁盘上却没有文件”的假成功现象。
 * 本实现：自读 DM 路径并 trim -> mkdirs 确保目录存在 -> transferTo 写文件 -> 写后校验文件存在且非空。
 */
@RestController
@RequestMapping("/data")
@Slf4j
public class InsertDbConfigController {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    /** 用于读取 uploadJar.data 中配置的驱动上传目录（与 Sqldm.dir 同一读取方式） */
    @Autowired
    @Qualifier("DaoEngine")
    IDataPort daoEngineComponent;

    /**
     * 添加/修改数据库配置（支持驱动 jar 文件上传 + 普通参数）
     *
     * @param databaseDriverJar     上传的数据库驱动 jar 文件（新增必传；编辑时可不传，保留原驱动）
     * @param databaseDriver        数据库驱动类名
     * @param code                  数据库配置编码
     * @param text                  数据库配置名称
     * @param memo                  备注
     * @param sequence              排序号
     * @param url_config            URL 配置
     * @return 处理结果；成功返回 SaveData 影响行数(1)，失败返回错误原因文本
     */
    @PostMapping("/insertDbConfig")
    @MultiTransactional
    public Object insertDbConfig(
            @RequestParam(value = "databaseDriverJar", required = false) MultipartFile databaseDriverJar,
            @RequestParam(value = "databaseDriver", required = false) String databaseDriver,
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "text", required = false) String text,
            @RequestParam(value = "memo", required = false) String memo,
            @RequestParam(value = "database_driver_jar_name", required = false) String databaseDriverJarName,
            @RequestParam(value = "sequence", required = false) Integer sequence,
            @RequestParam(value = "url_config", required = false) String url_config) {
        try {
            // 1. 先判断是新增还是修改（修改且未上传新文件时需保留原驱动路径）
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", "DbConfig.selectDbConfig");
            param.put("code", code);
            List<Map> existsList = (List<Map>) queryData.run(param);
            boolean exists = existsList != null && !existsList.isEmpty();

            Map<String, Object> data = new HashMap<>();
            data.put("code", code);
            data.put("text", text);
            data.put("memo", memo);
            data.put("database_driver", databaseDriver);
            data.put("sequence", sequence);
            data.put("url_config", url_config);

            // 2. 处理驱动 jar 上传
            if (databaseDriverJar != null && !databaseDriverJar.isEmpty()) {
                String uploadDir = getUploadDir();
                File dir = new File(uploadDir);
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new RuntimeException("创建驱动上传目录失败: " + uploadDir);
                }
                if (!dir.isDirectory() || !dir.canWrite()) {
                    throw new RuntimeException("驱动上传目录不可写: " + dir.getAbsolutePath());
                }
                String fileName = databaseDriverJar.getOriginalFilename();
                if (fileName == null || fileName.trim().isEmpty()) {
                    throw new RuntimeException("驱动文件名不能为空");
                }
                // 仅取文件名，防止客户端传入带路径的文件名造成目录穿越
                fileName = new File(fileName).getName();
                File dest = new File(dir, fileName);
                databaseDriverJar.transferTo(dest);
                // 写后校验：文件必须真实存在且非空，杜绝“假成功”
                if (!dest.exists() || !dest.isFile() || dest.length() <= 0) {
                    throw new RuntimeException("驱动文件上传失败，目标文件未写入或为空: " + dest.getAbsolutePath());
                }
                log.info("驱动jar上传成功: path={}, size={} bytes", dest.getAbsolutePath(), dest.length());
                data.put("database_driver_jar", dest.getAbsolutePath());
                data.put("database_driver_jar_name", fileName);
            } else {
                // 未上传新文件：新增必传驱动；编辑则保留原有驱动配置
                if (!exists) {
                    throw new RuntimeException("请上传数据库驱动包");
                }
                Map<String, Object> old = existsList.get(0);
                data.put("database_driver_jar", old.get("database_driver_jar"));
                data.put("database_driver_jar_name", old.get("database_driver_jar_name"));
            }

            Map<String, Object> dataMap = new HashMap<>();
            dataMap.put("data", data);
            dataMap.put("dataId", exists ? "DbConfig.updateDbConfig" : "DbConfig.insertDbConfig");
            return saveData.run(dataMap);
        } catch (Exception e) {
            log.error("保存数据库配置失败", e);
            return "保存失败: " + e.getMessage();
        }
    }

    /**
     * 读取驱动上传目录（dataId=DbConfig.uploadJar）
     * DM 的 CDATA 内容带缩进与换行，此处统一 trim，避免拼接出带空白字符的非法路径
     */
    private String getUploadDir() {
        Map<String, Object> param = new HashMap<>();
        param.put("dataId", "DbConfig.uploadJar");
        Object text = daoEngineComponent.executeFunc("getText", param);
        if (text == null || text.toString().trim().isEmpty()) {
            throw new RuntimeException("未配置驱动上传目录(dataId=DbConfig.uploadJar)");
        }
        return text.toString().trim();
    }
}
