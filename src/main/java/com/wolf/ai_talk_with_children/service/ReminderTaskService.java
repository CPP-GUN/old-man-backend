package com.wolf.ai_talk_with_children.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.wolf.ai_talk_with_children.pojo.dto.remindertask.ReminderTaskQueryRequest;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;

/**
 * 提醒任务 服务层。
 */
public interface ReminderTaskService extends IService<ReminderTask> {

    /**
     * 构建查询条件。
     */
    QueryWrapper getQueryWrapper(ReminderTaskQueryRequest request);

    /**
     * 分页查询提醒任务。
     */
    Page<ReminderTask> listReminderTaskByPage(ReminderTaskQueryRequest request);
}
