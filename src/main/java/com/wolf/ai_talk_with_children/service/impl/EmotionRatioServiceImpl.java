package com.wolf.ai_talk_with_children.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.EmotionRatioMapper;
import com.wolf.ai_talk_with_children.pojo.entity.EmotionRatio;
import com.wolf.ai_talk_with_children.service.EmotionRatioService;
import org.springframework.stereotype.Service;

@Service
public class EmotionRatioServiceImpl extends ServiceImpl<EmotionRatioMapper, EmotionRatio> implements EmotionRatioService {
}
