package com.sunsheen.hearken.hkbdst.gather.component.process;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;

/**
 * 数据传输进度静态工具类。
 *
 * 该类按照登录用户分组保存 DataTransferInfo 列表，提供当前用户读取和追加操作。
 */
public final class DataTransferProgress {

    private static final ConcurrentHashMap<String, List<DataTransferInfo>> USER_DATA_INFO_MAP = new ConcurrentHashMap<>();

    private DataTransferProgress() {
        // 工具类禁止实例化
    }
    
    public static List<DataTransferInfo> getDataInfoList(String currentUserId) {
        
        return USER_DATA_INFO_MAP.get(currentUserId);
    }

    public static void addDataInfoListForCurrentUser(List<DataTransferInfo> dataInfoList) {
        String currentUserId = ServiceContexts.getSystemAdapter().getCurrentUser().getAccount();
        if (currentUserId == null || currentUserId.trim().isEmpty() || dataInfoList == null || dataInfoList.isEmpty()) {
            return;
        }
        List<DataTransferInfo> targetList = USER_DATA_INFO_MAP.computeIfAbsent(currentUserId, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (targetList) {
            targetList.addAll(dataInfoList);
        }
    }



    public static boolean clearFinished(String currentUserId) {
        if (currentUserId == null || currentUserId.trim().isEmpty()) {
            return false;
        }
        List<DataTransferInfo> list = USER_DATA_INFO_MAP.get(currentUserId);
        if (list == null || list.isEmpty()) {
            return false;
        }

        synchronized (list) {
            // 遍历每个配置下的 fileInfoList，移除 status != 0 的项
            for (int i = list.size() - 1; i >= 0; i--) {
                DataTransferInfo info = list.get(i);
                if (info == null) continue;
                if(info.getStatus() != 0){
                    list.remove(i);
                }
            }

            // 如果主列表为空，则从 map 中移除该用户键
            if (list.isEmpty()) {
                USER_DATA_INFO_MAP.remove(currentUserId, list);
            }
        }
        return true;
    }
}
