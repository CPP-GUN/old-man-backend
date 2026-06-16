package com.wolf.ai_talk_with_children.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;

import com.wolf.ai_talk_with_children.pojo.dto.chathistory.ChatHistoryQueryRequest;
import com.wolf.ai_talk_with_children.pojo.entity.ChatHistory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 */
public interface ChatHistoryService extends IService<ChatHistory> {
    boolean addChatHistory(Long appId , String message ,String messageType ,Long userId );

    boolean deleteByTaskId(Long appId);

    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

//    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize,
//                                               LocalDateTime lastCreateTime,
//                                               User loginUser);

    int loadMessageToMemory(Long taskId, MessageWindowChatMemory chatMemory, int maxCount);
}
