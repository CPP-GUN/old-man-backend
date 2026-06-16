package com.wolf.ai_talk_with_children.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简单的离线消息服务：按 userId 维护待推送的 WebSocket 消息列表。
 * 目前以内存实现，后续可以替换为 Redis / 数据库。
 */
@Service
@Slf4j
public class OfflineMessageService {

    // key: userId, value: 该用户的离线消息列表
    private final Map<Long, List<ClientWebSocketInfo>> store = new ConcurrentHashMap<>();

    /**
     * 保存一条离线消息
     */
    public void addOfflineMessage(Long userId, ClientWebSocketInfo message) {
        if (userId == null || message == null) {
            log.warn("忽略空的离线消息，userId={}, message={}", userId, message);
            return;
        }
        store.computeIfAbsent(userId, id -> Collections.synchronizedList(new ArrayList<>()))
                .add(message);
        log.debug("添加离线消息, userId={}, message={}", userId, message);
    }

    /**
     * 拉取并清空指定用户的所有离线消息
     */
    public List<ClientWebSocketInfo> pollOfflineMessages(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<ClientWebSocketInfo> messages = store.remove(userId);
        if (messages == null || messages.isEmpty()) {
            return Collections.emptyList();
        }
        return new ArrayList<>(messages);
    }
}
