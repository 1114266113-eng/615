package com.sunsheen.hearken.hkbdst.filein.componnet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.sunsheen.hearken.dev.api.context.ServiceContexts;

/**
 * 文件传输进度静态工具类。
 *
 * 该类按照登录用户分组保存 FileInfo 列表，提供当前用户读取和追加操作。
 */
public final class FileTransferProgress {

    private static final ConcurrentHashMap<String, List<FileTransferInfo>> USER_FILE_INFO_MAP = new ConcurrentHashMap<>();

    private static volatile Consumer<String> dataChangeListener;

    private FileTransferProgress() {
        // 工具类禁止实例化
    }

    /**
     * 注册数据变化监听器，当指定用户的文件进度数据发生变化时回调。
     */
    public static void setDataChangeListener(Consumer<String> listener) {
        dataChangeListener = listener;
    }

    private static void fireDataChange(String userId) {
        Consumer<String> listener = dataChangeListener;
        if (listener != null && userId != null && !userId.isEmpty()) {
            listener.accept(userId);
        }
    }

    public static List<FileTransferInfo> getFileInfoList(String currentUserId) {
        
        return USER_FILE_INFO_MAP.get(currentUserId);
    }

    public static void addFileInfoListForCurrentUser(List<FileTransferInfo> fileInfoList) {
        String currentUserId = ServiceContexts.getSystemAdapter().getCurrentUser().getAccount();
        if (currentUserId == null || currentUserId.trim().isEmpty() || fileInfoList == null || fileInfoList.isEmpty()) {
            return;
        }
        List<FileTransferInfo> targetList = USER_FILE_INFO_MAP.computeIfAbsent(currentUserId, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (targetList) {
            targetList.addAll(fileInfoList);
        }
        fireDataChange(currentUserId);
    }


    public static void removeFileInfoListForUser(String in_file_config_id, FileInfo fileInfo, String currentUserId) {
        if (currentUserId == null || currentUserId.trim().isEmpty() || fileInfo == null) {
            return;
        }
        List<FileTransferInfo> list = USER_FILE_INFO_MAP.get(currentUserId);
        if (list == null) {
            return;
        }

        boolean changed = false;
        synchronized (list) {
            for (FileTransferInfo item : list) {
                if (item.getIn_file_config_id().equals(in_file_config_id)) {
                    if (item.getFileInfoList().remove(fileInfo)) {
                        changed = true;
                    }
                    if (item.getFileInfoList().isEmpty()) {
                        list.remove(item);
                        if (list.isEmpty()) {
                            USER_FILE_INFO_MAP.remove(currentUserId, list);
                        }
                    }
                    break;
                }
            }
        }
        if (changed) {
            fireDataChange(currentUserId);
        }
    }
}
