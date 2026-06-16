package com.wolf.ai_talk_with_children.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.ChatMapper;
import com.wolf.ai_talk_with_children.pojo.entity.ChatDialogue;
import com.wolf.ai_talk_with_children.service.ChatService;
import org.springframework.stereotype.Service;

@Service
public class ChatServiceImpl extends ServiceImpl<ChatMapper,ChatDialogue>
        implements ChatService {
}
