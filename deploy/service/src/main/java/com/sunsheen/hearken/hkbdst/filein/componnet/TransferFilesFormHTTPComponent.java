package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.github.drinkjava2.jdialects.springsrc.utils.StringUtils;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 从HTTP传输文件构件
 */
@Service("TransferFilesFormHTTPComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class TransferFilesFormHTTPComponent extends ABaseComponent {
    private static final Logger logger = LoggerFactory.getLogger(TransferFilesFormHTTPComponent.class);

    @Autowired
    InterfaceUtils inter;

    @Override
    @WebRemote
    @Component(name = "TransferFilesFormHTTPComponent", memo = "从HTTP传输文件组件", type = "data")
    @Params({
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig", name = "cfg", comment = "文件传输配置"),
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo", name = "singleFile", comment = "单文件")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "上传文件结果")
    })
    public Object run(Map param) {
        FileInfo singleFile = (FileInfo) param.get("singleFile");
        BdstInFileConfig cfg = (BdstInFileConfig) param.get("cfg");
        try {
            String fileUrl = singleFile.getPath();
            UploadedMsg um = uploadFileFromUrl(fileUrl,cfg);
            return um;
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
            return null;
        }
    }


    /**
     * 通过 URL 下载文件并上传到 FastDFS
     * @param fileUrl 文件 URL
     * @return FastDFS 存储路径
     */
    public UploadedMsg uploadFileFromUrl(String fileUrl,BdstInFileConfig cfg) throws Exception {
        
        logger.info("开始从 URL 下载并上传文件: {}", fileUrl);

        URL url = new URL(fileUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(30000); // 30秒连接超时
        connection.setReadTimeout(3000000);   // 50分钟读取超时
        connection.setInstanceFollowRedirects(true);

        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new RuntimeException("下载文件失败，HTTP 状态码: " + responseCode + ", URL: " + fileUrl);
        }

        // 获取文件大小
        long fileSize = connection.getContentLengthLong();
        if (fileSize <= 0) {
            logger.warn("无法获取文件大小，将使用流式上传");
        }

        // 从 URL 中提取文件名和扩展名
        String fileName = extractFileNameFromUrl(fileUrl);
        String ext = StringUtils.getFilenameExtension(fileName);
        
        logger.info("文件名: {}, 扩展名: {}, 大小: {} bytes", fileName, ext, fileSize);

        try (InputStream in = connection.getInputStream()) {
            //文件存储配置
            String storage_type = cfg.getStorage_type();
            String getComponentName = storage_type + "UploadFileComponent";
            IDataPort uploadFileComponent = inter.getIDataPortByComponentName(getComponentName);
            UploadMsg uploadMsg = new UploadMsg(ext,fileSize,in,fileUrl);
            return (UploadedMsg)uploadFileComponent.run(cfg,uploadMsg);
        } catch (Exception e) {
            logger.error("文件上传失败: {}", fileUrl, e);
            throw e;
        } finally {
            connection.disconnect();
        }
    }

    /**
     * 从 URL 中提取文件名
     */
    private String extractFileNameFromUrl(String fileUrl) {
        try {
            // 移除 URL 参数
            int queryIndex = fileUrl.indexOf('?');
            if (queryIndex > 0) {
                fileUrl = fileUrl.substring(0, queryIndex);
            }
            // 获取最后一部分作为文件名
            int lastSlash = fileUrl.lastIndexOf('/');
            if (lastSlash >= 0) {
                fileUrl = fileUrl.substring(lastSlash + 1);
            }
            // URL 解码
            return java.net.URLDecoder.decode(fileUrl, "UTF-8");
        } catch (Exception e) {
            logger.warn("从 URL 提取文件名失败: {}", fileUrl, e);
            return "unknown_file";
        }
    }
}
