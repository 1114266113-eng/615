package com.sunsheen.hearken.hkbdst.filein;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


import org.springframework.stereotype.Service;


import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.hearken.dev.api.bean.SysUser;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferProgress;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferInfo;
import com.sunsheen.hearken.hkbdst.gather.component.process.DataTransferProgress;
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
        // 免登调用与定时调度没有登录态，getCurrentUser() 会返回 null；
        // 进度按用户维度存放且 ConcurrentHashMap 不支持 null key，此时无进度可查，直接返回空列表
        SysUser currentUser = ServiceContexts.getSystemAdapter().getCurrentUser();
        String currentUserId = currentUser == null ? null : currentUser.getAccount();
        if (currentUserId == null || currentUserId.trim().isEmpty()) {
            return new ArrayList<>();
        }
        if(param.containsKey("clearFinished")){
            FileTransferProgress.clearFinished(currentUserId);
            DataTransferProgress.clearFinished(currentUserId);
            return true;
        }
        return buildProgressData(currentUserId);
    }

    public static List<Map<String, Object>> buildProgressData(String currentUserId) {
        List<Map<String, Object>> resultList = new ArrayList<>();
        List<FileTransferInfo> fileTransferInfoList = FileTransferProgress.getFileInfoList(currentUserId);
        if (fileTransferInfoList != null && !fileTransferInfoList.isEmpty()) {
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
        }
        
        // 数据传输进度
        List<DataTransferInfo> dataTransferInfoList = DataTransferProgress.getDataInfoList(currentUserId);
        if (dataTransferInfoList == null || dataTransferInfoList.isEmpty()) {
            return resultList;
        }
        for (DataTransferInfo dataTransferInfo : dataTransferInfoList) {
            Map<String, Object> configMap = new HashMap<>();
            configMap.put("in_file_config_id", dataTransferInfo.getIn_db_config_id());
            configMap.put("in_file_config_name", dataTransferInfo.getIn_db_config_name());

            List<Map<String, Object>> fileInfoMapList = new ArrayList<>();
            Map<String, Object> fileInfoMap = new HashMap<>();
            fileInfoMap.put("progress", dataTransferInfo.getProgress());
            fileInfoMap.put("statusName", dataTransferInfo.getStatusName());
            fileInfoMap.put("speed", dataTransferInfo.getSpeed());
            fileInfoMap.put("name", dataTransferInfo.getName());
            fileInfoMap.put("size", "共"+dataTransferInfo.getSize() + "条");
            fileInfoMapList.add(fileInfoMap);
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
