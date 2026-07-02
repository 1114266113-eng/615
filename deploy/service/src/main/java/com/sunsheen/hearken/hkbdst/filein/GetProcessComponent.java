package com.sunsheen.hearken.hkbdst.filein;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import org.springframework.stereotype.Service;


import com.sunsheen.jfids.system.bizass.core.ABaseComponent;


import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferProgress;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化资料集处理构件
 */
@Service("GetProcessComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class GetProcessComponent extends ABaseComponent {

    @Override
    @WebRemote
    @Component(name = "GetProcessComponent", memo = "获取处理组件", type = "data")
    @Params({
        
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "")
    })
    public Object run(Map param) {
        
        //去掉输入流再返回
        List<Map> resultList = new ArrayList<>();
        List<FileTransferInfo> fileTransferInfoList = FileTransferProgress.getCurrentUserFileInfoList();
        if(fileTransferInfoList == null || fileTransferInfoList.isEmpty()){
            return resultList;
        }
        for (FileTransferInfo fileTransferInfo : fileTransferInfoList) {

            Map configMap = new HashMap<>();
            configMap.put("in_file_config_id", fileTransferInfo.getIn_file_config_id());
            configMap.put("in_file_config_name", fileTransferInfo.getIn_file_config_name());
            
            List<FileInfo> fileInfoList = fileTransferInfo.getFileInfoList();

            List<Map> fileInfoMapList = new ArrayList<>();
            for (FileInfo fileInfo : fileInfoList) {
                Map<String, Object> map = new HashMap<>();
                map.put("progress",fileInfo.getProgress());
                map.put("statusName",fileInfo.getStatusName());
                map.put("speed",fileInfo.getSpeed() + "kb/s");
                map.put("name",fileInfo.getName());
                double dou = Double.valueOf(fileInfo.getSize()) / 1024.0;
                if(dou>1024){
                    map.put("size",String.format("%.2f", dou/1024) + "MB");
                }else{
                    map.put("size",String.format("%.2f", dou) + "KB");
                }
                fileInfoMapList.add(map);
            }
            configMap.put("fileInfoList", fileInfoMapList);
            resultList.add(configMap);
        }
        return resultList;
    }
}
