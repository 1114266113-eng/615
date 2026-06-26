package com.sunsheen.hearken.hkbdst.filein.componnet.fastdfs;

import java.io.File;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.UploadMsg;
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
        @ParamItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.UploadMsg", name = "uploadMsg", comment = "文件上传消息")
    })
    @Returns({
        @ReturnItem(type = "com.sunsheen.hearken.hkbdst.filein.componnet.UploadedMsg", name = "result", comment = "上传文件结果")
    })
    public Object run(Map param) {
        //fastdfs上传文件的配置,storage_server_ip,storage_server_port,storage_username,storage_password
        BdstInFileConfig cfg = (BdstInFileConfig) param.get("cfg");
        UploadMsg uploadMsg = (UploadMsg) param.get("uploadMsg");
        UploadedMsg uploadedMsg = new UploadedMsg();
        try {
            // 传入 cfg，使用 cfg 中的 FastDFS 配置
            String fileId = fastdfsUtil.uploadFile(uploadMsg.getIn(), uploadMsg.getExt(), cfg);
            File file = new File(fileId);
            uploadedMsg.setFile_name(file.getName());
            uploadedMsg.setFile_path("/" + fileId);
            // 使用 cfg 配置获取下载 URL
            uploadedMsg.setFile_download_url(fastdfsUtil.getFullUrl(fileId, cfg));
            uploadedMsg.setCode(1);
            return uploadedMsg;
        } catch (Exception e) {
            logger.error("FastDFS 上传失败", e);
            uploadedMsg.setFile_name(uploadMsg.getPath());
            uploadedMsg.setCode(0);
            return uploadedMsg;
        }
    }
}
