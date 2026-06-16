package com.wolf.ai_talk_with_children.service.impl;

import com.mybatisflex.core.service.IService;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.MedicalHistoryMapper;
import com.wolf.ai_talk_with_children.pojo.entity.MedicalHistory;
import com.wolf.ai_talk_with_children.service.MedicalHistoryService;
import org.springframework.stereotype.Service;


/**
 * 用户病史记录 业务层实现类
 */
@Service // 标识为 Spring 业务组件
public class MedicalHistoryServiceImpl extends ServiceImpl<MedicalHistoryMapper, MedicalHistory> implements MedicalHistoryService {
}