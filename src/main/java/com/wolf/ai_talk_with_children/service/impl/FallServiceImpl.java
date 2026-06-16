package com.wolf.ai_talk_with_children.service.impl;

import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.FallMapper;
import com.wolf.ai_talk_with_children.pojo.entity.WrestlingRecord;
import com.wolf.ai_talk_with_children.service.FallService;
import org.springframework.stereotype.Service;

@Service
public class FallServiceImpl extends ServiceImpl<FallMapper, WrestlingRecord> implements FallService {

}
