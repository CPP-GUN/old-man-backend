package com.wolf.ai_talk_with_children.mapper;

import com.mybatisflex.core.BaseMapper;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 提醒任务 映射层。
 */
@Mapper
public interface ReminderTaskMapper extends BaseMapper<ReminderTask> {
}
