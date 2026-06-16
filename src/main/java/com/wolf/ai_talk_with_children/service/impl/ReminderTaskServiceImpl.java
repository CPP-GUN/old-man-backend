package com.wolf.ai_talk_with_children.service.impl;

import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.mapper.ReminderTaskMapper;
import com.wolf.ai_talk_with_children.pojo.dto.remindertask.ReminderTaskQueryRequest;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import com.wolf.ai_talk_with_children.service.ReminderTaskService;
import com.wolf.ai_talk_with_children.utils.ThreadLocalUtil;
import org.springframework.stereotype.Service;

/**
 * 提醒任务 服务层实现。
 */
@Service
public class ReminderTaskServiceImpl extends ServiceImpl<ReminderTaskMapper, ReminderTask>
        implements ReminderTaskService {

    @Override
    public QueryWrapper getQueryWrapper(ReminderTaskQueryRequest request) {
        QueryWrapper queryWrapper = QueryWrapper.create();
        if (request == null) {
            return queryWrapper;
        }
        Long id = request.getId();
        Long userId = 1L;
        Integer taskType = request.getTaskType();
        Integer status = request.getStatus();

        queryWrapper.eq(ReminderTask::getId, id);
        queryWrapper.eq(ReminderTask::getUserId, userId);
        queryWrapper.eq(ReminderTask::getTaskType, taskType);
        queryWrapper.eq(ReminderTask::getStatus, status);
        //跟据标题模糊查询
        queryWrapper.like(ReminderTask::getTitle, request.getTitle());

        String sortField = request.getSortField();
        String sortOrder = request.getSortOrder();
        if (StrUtil.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, StrUtil.equals(sortOrder, "ascend"));
        } else {
            queryWrapper.orderBy(ReminderTask::getNextExecuteTime);
        }
        return queryWrapper;
    }

    @Override
    public Page<ReminderTask> listReminderTaskByPage(ReminderTaskQueryRequest request) {
        int pageNum = request.getPageNum();
        int pageSize = request.getPageSize();
        QueryWrapper queryWrapper = getQueryWrapper(request);
        return this.page(Page.of(pageNum, pageSize), queryWrapper);
    }
}
