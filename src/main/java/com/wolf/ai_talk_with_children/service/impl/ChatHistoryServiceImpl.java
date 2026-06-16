package com.wolf.ai_talk_with_children.service.impl;

import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.exception.BusinessException;
import com.wolf.ai_talk_with_children.exception.ErrorCode;
import com.wolf.ai_talk_with_children.exception.ThrowUtils;
import com.wolf.ai_talk_with_children.mapper.ChatHistoryMapper;
import com.wolf.ai_talk_with_children.pojo.dto.chathistory.ChatHistoryQueryRequest;
import com.wolf.ai_talk_with_children.pojo.entity.ChatHistory;
import com.wolf.ai_talk_with_children.pojo.enums.ChatHistoryMessageTypeEnum;
import com.wolf.ai_talk_with_children.pojo.enums.UserRoleEnum;
import com.wolf.ai_talk_with_children.service.ChatHistoryService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 对话历史 服务层实现。
 *
 * @author WOLF
 */
@Slf4j
@Service
public class ChatHistoryServiceImpl extends ServiceImpl<ChatHistoryMapper, ChatHistory> implements ChatHistoryService {
//    @Autowired
//    private UserTaskService taskService;

    /**
     * 保存会话记录方法
     */
    public boolean addChatHistory(Long taskId, String message, String messageType, Long userId) {
        userId = 1L;

        ThrowUtils.throwIf(taskId == null, ErrorCode.PARAMS_ERROR, "taskId不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "message不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(messageType), ErrorCode.PARAMS_ERROR, "messageType不能为空");
        ThrowUtils.throwIf(userId == null, ErrorCode.PARAMS_ERROR, "userId不能为空");

//        UserTask task = taskService.getById(taskId);
        Long id = 1L;

//        if (task == null) {
//            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "task不存在");
//        }
        if (!Objects.equals(id, userId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限保存该应用的会话记录");
        }
        ChatHistory chatHistory = ChatHistory.builder()
                .taskId(taskId)
                .message(message)
                .messageType(messageType)
                .userId(userId)
                .build();

        return this.save(chatHistory);
    }


    @Override
    public boolean deleteByTaskId(Long taskId) {
        ThrowUtils.throwIf(taskId == null || taskId <= 0, ErrorCode.PARAMS_ERROR, "任务ID不能为空");
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq(ChatHistory::getTaskId, taskId);
        return this.remove(queryWrapper);
    }

    /***
     * 获取查询包装类
     * @param
     * @return
     */
    @Override
    public QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (chatHistoryQueryRequest == null) {
            return queryWrapper;
        }
        Long id = chatHistoryQueryRequest.getId();
        String message = chatHistoryQueryRequest.getMessage();
        String messageType = chatHistoryQueryRequest.getMessageType();
        Long taskId = chatHistoryQueryRequest.getTaskId();
        Long userId = chatHistoryQueryRequest.getUserId();
        LocalDateTime lastCreateTime = chatHistoryQueryRequest.getLastCreateTime();
        String sortField = chatHistoryQueryRequest.getSortField();
        String sortOrder = chatHistoryQueryRequest.getSortOrder();

        queryWrapper.eq(ChatHistory::getId, id);
        queryWrapper.like(ChatHistory::getMessage, message);
        queryWrapper.eq(ChatHistory::getMessageType, messageType);
        queryWrapper.eq(ChatHistory::getTaskId, taskId);
        queryWrapper.eq(ChatHistory::getUserId, userId);
        //游标查询逻辑-只使用createTime作为游标
        if (lastCreateTime != null) {
            queryWrapper.lt(ChatHistory::getCreateTime, lastCreateTime);
        }
        //排序
        if (StrUtil.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, StrUtil.equals(sortOrder, "ascend"));
        } else {
            queryWrapper.orderBy(ChatHistory::getCreateTime);
        }
        return queryWrapper;
    }

//    @Override
//    public Page<ChatHistory> listAppChatHistoryByPage(Long taskId, int pageSize,
//                                                      LocalDateTime lastCreateTime,
//                                                      User loginUser) {
//        ThrowUtils.throwIf(taskId == null || taskId <= 0, ErrorCode.PARAMS_ERROR, "任务ID不能为空");
//        ThrowUtils.throwIf(pageSize <= 0 || pageSize > 50, ErrorCode.PARAMS_ERROR, "页面大小必须在1-50之间");
//        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
//        // 验证权限：只有应用创建者和管理员可以查看
//        UserTask task = taskService.getById(taskId);
//        Long userId = task.getUserId();
//        if (!(userId.equals(loginUser.getId()) || loginUser.getUserRole().equals(UserRoleEnum.ADMIN.getValue()))) {
//            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无访问权限");
//        }
//        // 构建查询条件
//        ChatHistoryQueryRequest request = new ChatHistoryQueryRequest();
//        request.setTaskId(taskId);
//        request.setLastCreateTime(lastCreateTime);
//        QueryWrapper queryWrapper = this.getQueryWrapper(request);
//
//        Page<ChatHistory> page = this.page(Page.of(1, pageSize), queryWrapper);
//        List<ChatHistory> reversed = page.getRecords().reversed();
//        page.setRecords(reversed);
//
//        // 查询数据
//        return page;
//    }

    /**
     * 会话记忆读取方法
     */
    @Override
    public int loadMessageToMemory(Long taskId, MessageWindowChatMemory chatMemory, int maxCount) {
        try {
            //准备query,这个软件，最新的
            QueryWrapper queryWrapper = QueryWrapper.create()
                    .eq(ChatHistory::getTaskId, taskId)
                    .orderBy(ChatHistory::getCreateTime, false)
                    .limit(1, maxCount);
            //读取message数据
            List<ChatHistory> chatHistoryList = list(queryWrapper);
            if (chatHistoryList.isEmpty()) {
                return 0;
            }
            //反转
            chatHistoryList.reversed();//要反转，当前数列：最新，新，旧，最旧，但是直接读到记忆的话最新的数据就编程第一条的记忆数据了，就会出现问题
            //读取到记忆
            int count = 0;
            for (ChatHistory chatHistory : chatHistoryList) {
                if (chatHistory.getMessageType().equals(ChatHistoryMessageTypeEnum.AI.getValue())) {
                    chatMemory.add(AiMessage.from(chatHistory.getMessage()));
                } else if (chatHistory.getMessageType().equals(ChatHistoryMessageTypeEnum.USER.getValue())) {
                    chatMemory.add(UserMessage.from(chatHistory.getMessage()));
                }
                count++;
            }
            log.info("taskId{}读取到{}条历史数据", taskId, count);
            //返回读取的条数
            return count;
        } catch (Exception e) {
            log.error("taskId{}读取会话历史数据失败:{}", taskId, e.getMessage());
            return 0;
        }
    }
}
