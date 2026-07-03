package com.sunsheen.hearken.hkbdst.filein.websocket;

import cn.dev33.satoken.stp.StpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private static final Logger log = LoggerFactory.getLogger(WebSocketHandshakeInterceptor.class);

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        try {
            String userId = extractUserId(request);
            if (userId == null || userId.isEmpty()) {
                log.warn("WebSocket 握手拒绝：未携带 userid 参数");
                return false;
            }
            attributes.put("userId", userId);
            log.info("WebSocket 握手通过：userId={}", userId);
            return true;
        } catch (Exception e) {
            log.warn("WebSocket 握手异常，无法解析 userid", e);
            return false;
        }
    }

    private String extractUserId(ServerHttpRequest request) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String userId = servletRequest.getServletRequest().getParameter("userid");
            if (userId != null && !userId.isEmpty()) {
                return userId;
            }
        }
        if (request.getURI() != null) {
            String query = request.getURI().getQuery();
            if (query != null && !query.isEmpty()) {
                for (String param : query.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2 && "userid".equalsIgnoreCase(pair[0])) {
                        return pair[1];
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
