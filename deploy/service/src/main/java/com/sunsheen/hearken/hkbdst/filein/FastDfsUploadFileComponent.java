package com.sunsheen.hearken.hkbdst.filein;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.github.tobato.fastdfs.domain.fdfs.StorePath;
import com.github.tobato.fastdfs.service.FastFileStorageClient;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * FastDfs上传文件构件
 */
@Service("FastDfsUploadFileComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class FastDfsUploadFileComponent extends ABaseComponent {

    @Autowired
    private FastFileStorageClient storageClient;

    @Value("${fdfs.web-server-url}")
    private String webServerUrl;

    @Override
    @WebRemote
    @Component(name = "FastDfsUploadFileComponent", memo = "FastDfs上传文件组件", type = "data")
    @Params({
        @ParamItem(type = "java.util.List", name = "files", comment = "文件列表")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "上传文件结果")
    })
    public Object run(Map param) {
        List<MultipartFile> files = (List<MultipartFile>) param.get("files");
        Map<String, String> result = new HashMap<>();
        for (MultipartFile file : files) {
            try {
                String fullPath = upload(file);
                result.put(file.getOriginalFilename(), getAccessUrl(fullPath));
            } catch (Exception e) {
                throw new RuntimeException("上传"+file.getOriginalFilename()+"文件失败", e);
            }
        }
        
        return result;
    }

    /**
     * MultipartFile 上传
     */
    private String upload(MultipartFile file) throws Exception {
        StorePath storePath = storageClient.uploadFile(
                file.getInputStream(),
                file.getSize(),
                file.getOriginalFilename().substring(
                        file.getOriginalFilename().lastIndexOf(".") + 1
                ),
                null
        );
        // 返回 group1/M00/00/00/xxx.jpg
        return storePath.getFullPath();
    }

    /**
     * 获取可访问 URL
     */
    private String getAccessUrl(String fullPath) {
        return webServerUrl + (webServerUrl.endsWith("/") ? "" : "/") + fullPath;
    }   
}
