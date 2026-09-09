package com.sunsheen.hearken.hkbdst.gather.component.process;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.sunsheen.hearken.dev.api.bean.SysUser;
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
        // 定时调度与免登调用没有登录态，getCurrentUser() 会返回 null；无用户时跳过（进度面板按用户分组，此时无人可展示）
        SysUser currentUser = ServiceContexts.getSystemAdapter().getCurrentUser();
        String currentUserId = currentUser == null ? null : currentUser.getAccount();
        if (currentUserId == null || currentUserId.trim().isEmpty() || dataInfoList == null || dataInfoList.isEmpty()) {
            return;
        }
        List<DataTransferInfo> targetList = USER_DATA_INFO_MAP.computeIfAbsent(currentUserId, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (targetList) {
            // 记录所属用户：任务结束发生在异步线程，届时可能拿不到用户上下文，依赖它定位所属列表
            for (DataTransferInfo newInfo : dataInfoList) {
                if (newInfo != null) {
                    newInfo.setOwnerUserId(currentUserId);
                }
            }
            // 同一采集配置只保留最新一次运行的进度行，避免接口中累积出多条同 in_db_config_id 的历史记录
            // （历史已完成的行会让前端把仍在传输的新一次采集误判为已结束）
            for (DataTransferInfo newInfo : dataInfoList) {
                if (newInfo == null || newInfo.getIn_db_config_id() == null) {
                    continue;
                }
                for (int i = targetList.size() - 1; i >= 0; i--) {
                    DataTransferInfo oldInfo = targetList.get(i);
                    if (oldInfo != null && newInfo.getIn_db_config_id().equals(oldInfo.getIn_db_config_id())) {
                        targetList.remove(i);
                    }
                }
            }
            targetList.addAll(dataInfoList);
        }
    }

    /**
     * 采集成功（status==1）后从注册表移除对应进度行（幂等，重复调用无副作用）。
     * 失败（status==-1）的记录保留在列表中，供用户查看失败原因，由 clearFinished 统一清理。
     * 该方法可能在异步采集线程中被调用，因此通过记录自身记录的 ownerUserId 定位所属用户列表。
     */
    public static void removeDataTransferInfoIfFinished(DataTransferInfo dataTransferInfo) {
        if (dataTransferInfo == null) {
            return;
        }
        String ownerUserId = dataTransferInfo.getOwnerUserId();
        if (ownerUserId == null || ownerUserId.trim().isEmpty()) {
            return;
        }
        List<DataTransferInfo> list = USER_DATA_INFO_MAP.get(ownerUserId);
        if (list == null || list.isEmpty()) {
            return;
        }
        synchronized (list) {
            list.remove(dataTransferInfo);
            // 若该用户已无任何进行中/历史记录，则移除用户键
            if (list.isEmpty()) {
                USER_DATA_INFO_MAP.remove(ownerUserId, list);
            }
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
