package com.wolf.ai_talk_with_children.websocket;

import com.wolf.ai_talk_with_children.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

import static com.wolf.ai_talk_with_children.constant.JwtClaimsConstant.USER_ID;


/**
 * 从 WebSocket 握手请求中解析 userId，放入 WebSocketSession 的 attributes。
 * 约定前端以 /clientWs?userId=xxx 的形式携带用户 ID。
 */
@Component
@Slf4j
public class ClientWebSocketHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        if (request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            String token = servletRequest.getHeader("authorization");
            if (token != null && !token.isEmpty()) {
                try {
                    Map<String, Object> claims = JwtUtils.parseToken(token);
                    Object userIdObj = claims.get(USER_ID);
                    if (userIdObj != null) {
                        Long userId = null;
                        if (userIdObj instanceof Number) {
                            userId = ((Number) userIdObj).longValue();
                        } else if (userIdObj instanceof String) {
                            userId = Long.valueOf((String) userIdObj);
                        }
                        if (userId != null) {
                            attributes.put("userId", userId);
                            log.info("WebSocket 握手通过 token 绑定 userId={}, uri={}", userId, servletRequest.getRequestURI());
                        }
                    } else {
                        log.warn("WebSocket 握手 token 中未包含 userId, uri={}", servletRequest.getRequestURI());
                    }
                } catch (Exception e) {
                    log.warn("WebSocket 握手解析 token 失败: {}", e.getMessage(), e);
                }
            } else {
                log.warn("WebSocket 握手未携带 authorization 头, uri={}", servletRequest.getRequestURI());
            }
        }
        // 允许握手通过，未解析出 userId 时只是不做绑定和离线消息推送
        return true;
    }


    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }
}
