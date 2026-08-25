package com.sunsheen.hearken.bdst.external.api;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.UploadedMsg;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化数据录入构件
 * 通过 rescatalog_id 向非结构化资料集对应的存储介质（FastDFS 等）上传文件，
 * 并在文件记录表 bdst_rescatalog_file 中登记。
 * 请求方式 POST /file/UnStructuredDataPush.json （multipart/form-data）
 * 请求参数:
 *   files: 文件集合，可一次推送多个文件
 *   rescatalog_id: 资料集ID
 * 存储方式沿用资料集配置的 storage_type（按 storage_type + "UploadFileComponent" 复用系统上传构件）。
 */
@Service("UnStructuredDataPushComponent")
@Slf4j
@BixComponentPackage(dirname = "hkbdst/api", type = "SYSTEM")
public class UnStructuredDataPushComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort savedata;

    @Autowired
    InterfaceUtils inter;

    @Override
    @WebRemote(paramsType = {"file", "data"})
    @Component(name = "UnStructuredDataPushComponent", memo = "非结构化数据录入", type = "data")
    @Params({
        @ParamItem(type = "java.util.List", name = "files", comment = "文件集合，可一次推送多个文件"),
        @ParamItem(type = "java.lang.String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "上传结果，包含成功/失败文件列表")
    })
    public Object run(Map param) {
        // rescatalog_id 可能位于 param 顶层，也可能位于 data 子结构
        Object rescatalogIdObj = param.get("rescatalog_id");
        Object filesObj = param.get("files");
        Object dataObj = param.get("data");
        if (dataObj instanceof Map) {
            Map<?, ?> dataMap = (Map<?, ?>) dataObj;
            if (rescatalogIdObj == null) {
                rescatalogIdObj = dataMap.get("rescatalog_id");
            }
            if (filesObj == null) {
                filesObj = dataMap.get("files");
            }
        }
        String rescatalogId = rescatalogIdObj == null ? null : rescatalogIdObj.toString();
        if (rescatalogId == null || rescatalogId.trim().isEmpty()) {
            throw new RuntimeException("参数 rescatalog_id 必传");
        }
        List<MultipartFile> files = (List<MultipartFile>) filesObj;
        if (files == null || files.isEmpty()) {
            throw new RuntimeException("参数 files 不能为空，至少上传一个文件");
        }

        // 1. 查询资料集配置（含 storage_id、rescatalog_type）
        Map<String, Object> rescatalog = getRescatalogConfig(rescatalogId);
        if (rescatalog == null) {
            throw new RuntimeException("未找到 rescatalog_id=" + rescatalogId + " 对应的资料集配置");
        }
        String rescatalogType = rescatalog.get("rescatalog_type") == null ? "" : rescatalog.get("rescatalog_type").toString();
        if (!"02".equals(rescatalogType)) {
            throw new RuntimeException("资料集为结构化类型，请调用结构化录入接口");
        }
        String storageId = rescatalog.get("storage_id") == null ? "" : rescatalog.get("storage_id").toString();
        if (storageId.isEmpty()) {
            throw new RuntimeException("资料集未配置存储方式(storage_id)，无法上传文件");
        }

        // 2. 查询存储连接配置
        Map<String, Object> storage = getStorageConfig(storageId);
        if (storage == null) {
            throw new RuntimeException("未找到存储配置 storage_id=" + storageId);
        }
        String storageType = storage.get("storage_type") == null ? "" : storage.get("storage_type").toString();
        if (storageType.isEmpty()) {
            throw new RuntimeException("存储方式 storage_type 为空");
        }

        // 3. 构造上传配置
        BdstInFileConfig cfg = new BdstInFileConfig();
        cfg.setRescatalog_id(rescatalogId);
        cfg.setStorage_id(storageId);
        cfg.setStorage_type(storageType);
        cfg.setStorage_server_ip(storage.get("storage_server_ip") == null ? "" : storage.get("storage_server_ip").toString());
        cfg.setStorage_server_port(storage.get("storage_server_port") == null ? "" : storage.get("storage_server_port").toString());
        cfg.setStorage_username(storage.get("storage_username") == null ? "" : storage.get("storage_username").toString());
        cfg.setStorage_password(storage.get("storage_password") == null ? "" : storage.get("storage_password").toString());

        // 4. 按 storage_type 取上传构件（FastDfsUploadFileComponent 等）
        IDataPort uploadFileComponent;
        try {
            uploadFileComponent = inter.getIDataPortByComponentName(storageType + "UploadFileComponent");
        } catch (Exception e) {
            throw new RuntimeException("未找到存储上传构件: " + storageType + "UploadFileComponent", e);
        }

        // 5. 逐个上传文件并登记记录
        List<Map<String, Object>> successList = new ArrayList<>();
        List<Map<String, Object>> failList = new ArrayList<>();
        for (MultipartFile multipartFile : files) {
            Map<String, Object> fileResult = new HashMap<>();
            fileResult.put("origin_file_name", multipartFile.getOriginalFilename());
            try (InputStream in = multipartFile.getInputStream()) {
                FileInfo fileInfo = new FileInfo();
                fileInfo.setName(multipartFile.getOriginalFilename());
                fileInfo.setIn(in);
                fileInfo.setOldIndex(null);

                uploadFileComponent.run(cfg, fileInfo);
                UploadedMsg um = fileInfo.getUploadedMsg();
                if (fileInfo.getStatus() == 1 && um != null) {
                    // 写文件记录表
                    Map<String, Object> recordMap = buildFileMap(multipartFile, cfg, um);
                    recordMap.put("duration_time", 0L);
                    savedata.run("FileInDbcon.insertFile", recordMap);

                    fileResult.put("file_name", um.getFile_name());
                    fileResult.put("file_path", um.getFile_path());
                    fileResult.put("file_download_url", um.getFile_download_url());
                    fileResult.put("file_size", multipartFile.getSize());
                    fileResult.put("status", 1);
                    successList.add(fileResult);
                } else {
                    fileResult.put("status", 0);
                    fileResult.put("msg", um == null ? "上传失败" : um.getMsg());
                    failList.add(fileResult);
                }
            } catch (Exception e) {
                log.error("非结构化文件上传失败: {}", multipartFile.getOriginalFilename(), e);
                fileResult.put("status", 0);
                fileResult.put("msg", e.getMessage());
                failList.add(fileResult);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("rescatalog_id", rescatalogId);
        result.put("storage_id", storageId);
        result.put("storage_type", storageType);
        result.put("success_count", successList.size());
        result.put("fail_count", failList.size());
        result.put("files", successList);
        result.put("fail_files", failList);
        result.put("msg", "非结构化数据录入完成，成功" + successList.size() + "个，失败" + failList.size() + "个");

        // 6. 记录数据推送日志（bdst_data_push_record）
        int pushStatus = failList.isEmpty() ? 0 : (successList.isEmpty() ? 2 : 1);
        savePushRecord(rescatalogId, successList.size(), failList.size(), storageType, pushStatus, successList);
        return result;
    }

    /**
     * 写入数据推送记录（bdst_data_push_record）
     */
    private void savePushRecord(String rescatalogId, int successCount, int failCount,
                                String storageType, int pushStatus,
                                List<Map<String, Object>> successList) {
        try {
            // 组装推送文件明细（origin_file_name + file_download_url）
            List<Map<String, Object>> detailList = new ArrayList<>();
            if (successList != null) {
                for (Map<String, Object> fileResult : successList) {
                    Map<String, Object> detail = new HashMap<>();
                    detail.put("origin_file_name", fileResult.get("origin_file_name"));
                    detail.put("file_download_url", fileResult.get("file_download_url"));
                    detail.put("file_path", fileResult.get("file_path"));
                    detailList.add(detail);
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("data_push_record_id", UUID.randomUUID().toString().replace("-", ""));
            data.put("rescatalog_id", rescatalogId);
            data.put("rescatalog_name", "");
            data.put("rescatalog_type", "02");
            data.put("target_type", "unstructured_" + storageType);
            data.put("table_code", "");
            data.put("data_count", successCount + failCount);
            data.put("success_count", successCount);
            data.put("fail_count", failCount);
            data.put("push_status", pushStatus);
            data.put("push_time", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            data.put("duration_time", null);
            data.put("push_data", toJson(detailList));
            data.put("error_msg", null);
            data.put("created_user_id", null);

            Map<String, Object> record = new HashMap<>();
            record.put("dataId", "DataPush.insertPushRecord");
            record.put("data", data);
            savedata.run(record);
        } catch (Exception e) {
            // 推送记录写入失败不影响主流程，仅打印日志
            log.error("数据推送记录写入失败", e);
        }
    }

    /**
     * 将推送文件明细序列化为 JSON 字符串
     */
    private String toJson(List<Map<String, Object>> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(data);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 查询资料集配置
     */
    private Map<String, Object> getRescatalogConfig(String rescatalogId) {
        Map<String, Object> param = new HashMap<>();
        param.put("rescatalog_id", rescatalogId);
        param.put("dataId", "DataPush.selectRescatalogConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 查询存储连接配置
     */
    private Map<String, Object> getStorageConfig(String storageId) {
        Map<String, Object> param = new HashMap<>();
        param.put("storage_id", storageId);
        param.put("dataId", "DataPush.selectStorageConfig");
        List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(param);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return null;
    }

    /**
     * 构造文件记录 map（用于 FileInDbcon.insertFile）
     */
    private Map<String, Object> buildFileMap(MultipartFile multipartFile, BdstInFileConfig cfg, UploadedMsg um) {
        Map<String, Object> map = new HashMap<>();
        map.put("in_file_config_id", null);
        map.put("rescatalog_id", cfg.getRescatalog_id());
        map.put("origin_file_name", multipartFile.getOriginalFilename());
        map.put("origin_file_path", "");
        map.put("file_modifyTime", null);
        map.put("file_size", multipartFile.getSize());
        map.put("file_type", getExtension(multipartFile.getOriginalFilename()));
        map.put("storage_id", cfg.getStorage_id());
        map.put("file_path", um.getFile_path());
        map.put("file_download_url", um.getFile_download_url());
        map.put("file_name", um.getFile_name());
        map.put("memo", null);
        return map;
    }

    private String getExtension(String name) {
        if (name == null || name.isEmpty()) {
            return "";
        }
        int idx = name.lastIndexOf('.');
        if (idx > 0 && idx < name.length() - 1) {
            return name.substring(idx + 1).toLowerCase();
        }
        return "";
    }
}
