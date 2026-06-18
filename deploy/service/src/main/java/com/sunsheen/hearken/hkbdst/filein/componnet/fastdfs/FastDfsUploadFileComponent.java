package com.sunsheen.hearken.hkbdst.filein.componnet.fastdfs;

import java.io.File;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${fdfs.web-server-url}")
    private String webServerUrl;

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
        BdstInFileConfig cfg = (BdstInFileConfig) param.get("cfg");
        UploadMsg uploadMsg = (UploadMsg) param.get("uploadMsg");
        UploadedMsg uploadedMsg = new UploadedMsg();
        try {
            String fileId = fastdfsUtil.uploadFile(uploadMsg.getIn(), uploadMsg.getExt());
            File file = new File(fileId);
            uploadedMsg.setFile_name(file.getName());
            uploadedMsg.setFile_path("/"+fileId);
            uploadedMsg.setFile_download_url(webServerUrl + fileId);
            uploadedMsg.setCode(1);
            System.out.println("+++++1++++"+uploadMsg.getPath());
            return uploadedMsg;
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
            System.out.println("+++++0++++"+uploadMsg.getPath());
            uploadedMsg.setFile_name(uploadMsg.getPath());
            uploadedMsg.setCode(0);
            return uploadedMsg;
        }
    }
}
