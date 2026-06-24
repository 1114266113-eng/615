package com.sunsheen.hearken.Sunsheen_system.component.hkbdst;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/data")
public class InsertDbConfigController {


    @Autowired
    @Qualifier("FileUploadComponent")
    IDataPort fileUpload;

    
    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;


    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

    /**
     * 添加数据库配置（支持两个文件上传 + 普通参数）
     *
     * @param databaseDriverJar     上传的数据库驱动 jar 文件
     * @param databaseDriver        上传的数据库驱动文件
     * @param code                  数据库配置编码
     * @param text                  数据库配置名称
     * @param memo                  备注
     * @param databaseDriverJarName 驱动 jar 包名称
     * @param sequence              排序号
     * @return 处理结果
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
            Map<String, Object> jarResult = new HashMap<>();
            Map<Object, Object> jarData = new HashMap<>();
            if (databaseDriverJar != null && !databaseDriverJar.isEmpty()) {
                List<MultipartFile> fileJar = new ArrayList<>();
                fileJar.add(databaseDriverJar);
                Map<Object, Object> fileData = new HashMap<>();
                jarData.put("files", fileJar);
                fileData.put("dataId", "DbConfig.uploadJar");
                fileData.put("saveType", 2);
                jarData.put("data", fileData);
                 jarResult = (Map<String, Object>) fileUpload.run(jarData);       
            }
            Map<String, Object> data = new HashMap<>();
            data.put("code", code);
            data.put("text", text);
            data.put("memo", memo);
            data.put("database_driver_jar_name", databaseDriverJarName);
            data.put("database_driver", databaseDriver);
            data.put("sequence", sequence);
            data.put("url_config", url_config);
            data.put("database_driver_jar", (String) jarResult.get("path")+"/"+jarResult.get("fileName"));
            Map<String, Object> dataMap = new HashMap<>();
            dataMap.put("data", data);
            Map<String, Object> param = new HashMap<>();
            param.put("dataId", "DbConfig.selectDbConfig");
            param.put("code", code);
            List<Map> result = (List<Map>) queryData.run(param);
            if (result.size() > 0) {
//                修改
                dataMap.put("dataId", "DbConfig.updateDbConfig");
            }else {
                dataMap.put("dataId", "DbConfig.insertDbConfig");
            }
           return saveData.run(dataMap);
        } catch (Exception e) {
            e.printStackTrace();
            return e.getMessage();
        }
    }
}