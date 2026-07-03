package com.sunsheen.hearken.hkbdst.filein.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunsheen.hearken.hkbdst.filein.GetProcessComponent;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferProgress;
import com.sunsheen.mom.common.pojo.Restful;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 文件传输进度 WebSocket 处理器。
 * 按登录用户维护会话，当该用户的文件进度数据变化时主动推送。
 */
@Component
public class FileTransferWebSocketHandler extends TextWebSocketHandler {

    private static final ConcurrentHashMap<String, WebSocketSession> USER_SESSION_MAP = new ConcurrentHashMap<>();

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String userId = getCurrentUserId(session);
        if (userId == null || userId.isEmpty()) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        USER_SESSION_MAP.put(userId, session);
        // 建立连接后立刻推送一次当前数据
        pushProgress(userId);
        // 注册数据变化监听器，后续 FileTransferProgress 数据变化时自动推送
        FileTransferProgress.setDataChangeListener(this::pushProgress);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String userId = getCurrentUserId(session);
        if (userId != null && !userId.isEmpty()) {
            USER_SESSION_MAP.remove(userId);
        }
    }

    /**
     * 向指定用户推送当前进度数据。
     * 可在 FileTransferProgress 数据变化时调用。
     */
    public void pushProgress(String userId) {
        if (userId == null || userId.isEmpty()) {
            return;
        }
        WebSocketSession session = USER_SESSION_MAP.get(userId);
        if (session == null || !session.isOpen()) {
            return;
        }
        List<Map<String, Object>> data = GetProcessComponent.buildProgressData(userId);
        try {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(Restful.success("成功", data))));
        } catch (Exception e) {
            // 忽略推送异常，避免影响主流程
        }
    }

    /**
     * 向所有在线用户推送当前进度数据。
     */
    public void pushProgressToAll() {
        for (String userId : USER_SESSION_MAP.keySet()) {
            pushProgress(userId);
        }
    }

    private String getCurrentUserId(WebSocketSession session) {
        try {
            Object userId = session.getAttributes().get("userId");
            if (userId instanceof String) {
                return (String) userId;
            }
            return userId != null ? userId.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
