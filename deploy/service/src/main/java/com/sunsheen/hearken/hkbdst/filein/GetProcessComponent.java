package com.sunsheen.hearken.hkbdst.filein;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import org.springframework.stereotype.Service;


import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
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
        String currentUserId = ServiceContexts.getSystemAdapter().getCurrentUser().getAccount();
        if(param.containsKey("clearFinished")){
            return FileTransferProgress.clearFinished(currentUserId);
        }
        return buildProgressData(currentUserId);
    }

    public static List<Map<String, Object>> buildProgressData(String currentUserId) {
        List<Map<String, Object>> resultList = new ArrayList<>();
        List<FileTransferInfo> fileTransferInfoList = FileTransferProgress.getFileInfoList(currentUserId);
        if (fileTransferInfoList == null || fileTransferInfoList.isEmpty()) {
            return resultList;
        }
        for (FileTransferInfo fileTransferInfo : fileTransferInfoList) {
            Map<String, Object> configMap = new HashMap<>();
            configMap.put("in_file_config_id", fileTransferInfo.getIn_file_config_id());
            configMap.put("in_file_config_name", fileTransferInfo.getIn_file_config_name());

            List<Map<String, Object>> fileInfoMapList = new ArrayList<>();
            if (fileTransferInfo.getFileInfoList() != null) {
                for (com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo fileInfo : fileTransferInfo.getFileInfoList()) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("progress", fileInfo.getProgress());
                    map.put("statusName", fileInfo.getStatusName());
                    map.put("speed", fileInfo.getSpeed() + "kb/s");
                    map.put("name", fileInfo.getName());
                    double sizeKb = parseFileSize(fileInfo.getSize()) / 1024.0;
                    if (sizeKb > 1024) {
                        map.put("size", String.format("%.2f", sizeKb / 1024) + "MB");
                    } else {
                        map.put("size", String.format("%.2f", sizeKb) + "KB");
                    }
                    fileInfoMapList.add(map);
                }
            }
            configMap.put("fileInfoList", fileInfoMapList);
            resultList.add(configMap);
        }
        return resultList;
    }

    private static long parseFileSize(String size) {
        if (size == null || size.trim().isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(size.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
