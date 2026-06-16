package com.wolf.ai_talk_with_children.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;


@Component
@Slf4j
@RequiredArgsConstructor
public class ClientWebSocketHandler extends TextWebSocketHandler {

    // 存储连接的客户端（key: sessionId, value: WebSocketSession），用于心跳和广播
    private static final ConcurrentHashMap<String, WebSocketSession> clients = new ConcurrentHashMap<>();

    // 按 userId 存储用户当前活跃的 WebSocket 会话，用于按用户发送和离线消息判断
    private static final ConcurrentHashMap<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    // 记录每个客户端最后一次收到消息/心跳的时间戳
    private static final ConcurrentHashMap<String, Long> lastSeenAt = new ConcurrentHashMap<>();

    private final OfflineMessageService offlineMessageService;
    private final ObjectMapper objectMapper;

    // 心跳相关配置，可在配置文件中覆盖
    @Value("${ws.client.heartbeat.ping-interval-ms:15000}")
    private long pingIntervalMs;

    @Value("${ws.client.heartbeat.timeout-ms:45000}")
    private long heartbeatTimeoutMs;


    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String clientId = session.getId();
        clients.put(clientId, session);
        lastSeenAt.put(clientId, System.currentTimeMillis());

        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            userSessions.put(userId, session);
            log.info("客户端接入并绑定 userId: clientId={}, userId={}", clientId, userId);

            // 连接建立时尝试推送该用户所有离线消息（一次性 JSON 数组）
            List<ClientWebSocketInfo> offlineMessages = offlineMessageService.pollOfflineMessages(userId);
            if (!offlineMessages.isEmpty() && session.isOpen()) {
                OfflineMessagesPayload payload = OfflineMessagesPayload.builder()
                        .messages(offlineMessages)
                        .build();
                String json = objectMapper.writeValueAsString(payload);
                session.sendMessage(new TextMessage(json));
                log.info("向用户 {} 推送离线消息 {} 条", userId, offlineMessages.size());
            }
        } else {
            String remoteAddr = session.getRemoteAddress() != null ? session.getRemoteAddress().toString() : "unknown";
            log.warn("客户端接入但未绑定 userId: clientId={}, remoteAddr={}", clientId, remoteAddr);
        }
    }



    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String clientId = session.getId();
        String payload = message.getPayload();
        log.debug("收到客户端文本消息, sessionId={}, payload={}", clientId, payload);

        // 任何消息（包括心跳）都更新最近活跃时间
        lastSeenAt.put(clientId, System.currentTimeMillis());

        // 处理应用层心跳：客户端发 ping，服务端回 pong
        if ("ping".equalsIgnoreCase(payload)) {
            log.debug("收到客户端心跳 ping, sessionId={}", clientId);
            if (session.isOpen()) {
                session.sendMessage(new TextMessage("pong"));
            }
            return;
        }

        // 客户端主动回的 pong，仅用于刷新心跳
        if ("pong".equalsIgnoreCase(payload)) {
            log.debug("收到客户端心跳 pong, sessionId={}", clientId);
            return;
        }

        // 下面是你的业务消息处理逻辑，现在先简单回一条确认信息
        if (session.isOpen()) {
            session.sendMessage(new TextMessage("服务端已收到: " + payload));
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String clientId = session.getId();
        log.error("客户端 WebSocket 传输错误: {}", exception.getMessage(), exception);
        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
        clients.remove(clientId);
        lastSeenAt.remove(clientId);

        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            userSessions.remove(userId);
        }
    }


    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String clientId = session.getId();
        clients.remove(clientId);
        lastSeenAt.remove(clientId);

        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            userSessions.remove(userId);
            log.info("客户端断开连接: clientId={}, userId={}, status={}", clientId, userId, status);
        } else {
            log.info("客户端断开连接: {} ({})", clientId, status);
        }
    }


    /**
     * 工具方法：向所有已连接的客户端广播文本消息
     */
    public static void broadcastToClients(String text) {
        clients.values().forEach(session -> {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(text));
                }
            } catch (IOException e) {
                log.error("向客户端广播消息失败: {}", e.getMessage(), e);
            }
        });
    }

    /**
     * 工具方法：按 userId 发送文本消息（如果用户在线）。
     */
    public static void sendToUser(Long userId, String text) {
        if (userId == null) {
            log.warn("发送 WebSocket 消息失败：userId 为空");
            return;
        }
        WebSocketSession session = userSessions.get(userId);
        if (session == null || !session.isOpen()) {
            log.info("用户 {} 当前不在线，消息仅会作为离线消息存储", userId);
            return;
        }
        try {
            session.sendMessage(new TextMessage(text));
        } catch (IOException e) {
            log.error("向用户 {} 发送 WebSocket 消息失败: {}", userId, e.getMessage(), e);
        }
    }

    /**
     * 判断指定用户当前是否有在线 WebSocket 会话
     */
    public static boolean isUserOnline(Long userId) {
        if (userId == null) {
            return false;
        }
        WebSocketSession session = userSessions.get(userId);
        return session != null && session.isOpen();
    }


    /**
     * 定时心跳检测：
     * - 定期给长时间未互动的客户端发 ping
     * - 超时时间内仍无任何消息，则主动断开
     */
    @Scheduled(fixedDelayString = "${ws.client.heartbeat.scheduler-delay-ms:5000}")
    public void heartbeatTick() {
        long now = System.currentTimeMillis();
        clients.forEach((clientId, session) -> {
            Long last = lastSeenAt.get(clientId);

            if (!session.isOpen()) {
                clients.remove(clientId);
                lastSeenAt.remove(clientId);
                log.info("移除已关闭的客户端: {}", clientId);
                return;
            }

            // 从未记录过心跳/消息，或距离上次活跃时间超过超时时间 -> 关闭连接
            if (last == null || now - last > heartbeatTimeoutMs) {
                log.warn("客户端心跳超时, 关闭连接: {}, lastSeenAt={}", clientId, last);
                try {
                    session.close(CloseStatus.SESSION_NOT_RELIABLE);
                } catch (IOException e) {
                    log.error("关闭超时客户端连接异常: {}", e.getMessage(), e);
                }
                clients.remove(clientId);
                lastSeenAt.remove(clientId);
                return;
            }

            // 超过 ping 间隔但尚未超时 -> 主动发一个 ping
            if (now - last >= pingIntervalMs) {
                try {
                    log.debug("向客户端发送心跳 ping, sessionId={}", clientId);
                    session.sendMessage(new TextMessage("ping"));
                } catch (IOException e) {
                    log.error("向客户端发送心跳 ping 失败: {}", e.getMessage(), e);
                }
            }
        });
    }
}

