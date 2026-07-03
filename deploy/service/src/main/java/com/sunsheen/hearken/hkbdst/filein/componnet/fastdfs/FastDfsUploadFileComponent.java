package com.sunsheen.hearken.hkbdst.filein.componnet.fastdfs;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.github.drinkjava2.jdialects.springsrc.utils.StringUtils;

import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.UploadedMsg;
import com.sunsheen.hearken.hkbdst.filein.componnet.utils.FastdfsUtil;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * FastDfs上传文件构件
 */
@Service("FastDfsUploadFileComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class FastDfsUploadFileComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(FastDfsUploadFileComponent.class);

    @Autowired
    private FastdfsUtil fastdfsUtil;

    @Override
    @WebRemote
    @Component(name = "FastDfsUploadFileComponent", memo = "FastDfs上传文件组件", type = "data")
    @Params({
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig", name = "cfg", comment = "文件上传配置"),
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo", name = "fileInfo", comment = "文件信息")
    })
    @Returns({
        @ReturnItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.UploadedMsg", name = "result", comment = "上传文件结果")
    })
    public Object run(Map param) {
        //fastdfs上传文件的配置,storage_server_ip,storage_server_port,storage_username,storage_password
        BdstInFileConfig cfg = (BdstInFileConfig) param.get("cfg");
        FileInfo fileInfo = (FileInfo) param.get("fileInfo");
        UploadedMsg uploadedMsg = new UploadedMsg();
        try {
            // 传入 cfg，使用 cfg 中的 FastDFS 配置
            String ext = StringUtils.getFilenameExtension(fileInfo.getName());
            String fileId = uploadInputStreamWithProgress(fileInfo.getIn(), fileInfo, ext, cfg);
            fileInfo.setStatus(1);
            fileInfo.setStatusName("文件上传完成");
            File file = new File(fileId);
            uploadedMsg.setFile_name(file.getName());
            uploadedMsg.setFile_path("/" + fileId);
            // 使用 cfg 配置获取下载 URL
            uploadedMsg.setFile_download_url(fastdfsUtil.getFullUrl(fileId, cfg));
            //采集成功删除以前上传的文件
            deleteFile(fileInfo.getOldIndex(),cfg);
            fileInfo.setUploadedMsg(uploadedMsg);
            return 1;
        } catch (Exception e) {
            logger.error("FastDFS 上传失败", e);
            uploadedMsg.setFile_name(fileInfo.getPath());
            uploadedMsg.setMsg("FastDFS 上传失败," + e.getMessage());
            fileInfo.setStatus(-1);
            fileInfo.setStatusName("文件上传失败");
            fileInfo.setUploadedMsg(uploadedMsg);
            return 0;
        }
    }

    private String uploadInputStreamWithProgress(InputStream inputStream, FileInfo fileInfo, String extension, BdstInFileConfig cfg) throws Exception {
        if (inputStream == null) {
            throw new IOException("文件输入流不能为空");
        }

        fileInfo.setStatusName("文件采集中");
        return fastdfsUtil.uploadFile(inputStream, extension, cfg, fileInfo);
    }

    private void deleteFile(Map oldIndex, BdstInFileConfig cfg) {
        if (oldIndex == null) {
            return;
        }
        String file_path = (String) oldIndex.get("file_path");
        if (file_path == null || file_path.isEmpty()) {
            return;
        }
        try {
            fastdfsUtil.deleteFile(file_path, cfg);
        } catch (Exception e) {
            logger.error("FastDFS 删除文件失败,file_path:{}", file_path, e);
        }
    }
}
