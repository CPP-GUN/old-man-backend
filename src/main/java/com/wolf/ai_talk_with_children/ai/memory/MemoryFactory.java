package com.wolf.ai_talk_with_children.ai.memory;

import com.wolf.ai_talk_with_children.service.ChatHistoryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Slf4j
public class MemoryFactory {
    @Autowired
    private RedisChatMemoryStore redisChatMemoryStore;


    @Autowired
    @Lazy
    private ChatHistoryService chatHistoryService;

    /**
     * 默认初始化：每次生成一个全新的 ChatMemory ID，避免复用 Redis 里的旧上下文
     */
    public MessageWindowChatMemory initMemory() {
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory
                .builder()
                .id(UUID.randomUUID().toString())
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(50)
                .build();

        // 从数据库加载历史对话到记忆中（目前只加载纯文本消息，不含工具调用）
        int loadedCount = chatHistoryService.loadMessageToMemory(1L, chatMemory, 50);
        log.info("从数据库加载历史对话数量: {}", loadedCount);
        return chatMemory;
    }

    /**
     * 预留给后续：按家庭 / 用户维度初始化记忆
     */
    public MessageWindowChatMemory initMemory(Long familyId, Long userId) {
        MessageWindowChatMemory chatMemory = MessageWindowChatMemory
                .builder()
                .id("family-" + familyId + "-user-" + userId + "-" + UUID.randomUUID())
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(50)
                .build();

        // 从数据库加载历史对话到记忆中（目前只加载纯文本消息，不含工具调用）
        int loadedCount = chatHistoryService.loadMessageToMemory(1L, chatMemory, 50);
        log.info("从数据库加载历史对话数量: {}", loadedCount);
        return chatMemory;
    }
}

