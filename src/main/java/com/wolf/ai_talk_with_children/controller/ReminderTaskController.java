package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.mybatisflex.core.paginate.Page;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.DeleteRequest;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.exception.ErrorCode;
import com.wolf.ai_talk_with_children.exception.ThrowUtils;
import com.wolf.ai_talk_with_children.pojo.dto.remindertask.ReminderTaskAddRequest;
import com.wolf.ai_talk_with_children.pojo.dto.remindertask.ReminderTaskQueryRequest;
import com.wolf.ai_talk_with_children.pojo.dto.remindertask.ReminderTaskUpdateRequest;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import com.wolf.ai_talk_with_children.pojo.vo.ReminderTaskVo;
import com.wolf.ai_talk_with_children.service.ReminderTaskService;
import com.wolf.ai_talk_with_children.utils.ThreadLocalUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 提醒任务接口，提供增删改查。
 */
@RestController
@RequestMapping("/reminderTask")
@Slf4j
@RequiredArgsConstructor
public class ReminderTaskController {

    private final ReminderTaskService reminderTaskService;

    /**
     * 新增提醒任务
     */
    @PostMapping("/add")
    public BaseResponse<Long> addReminderTask(@RequestBody ReminderTaskAddRequest addRequest) {
        ThrowUtils.throwIf(addRequest == null, ErrorCode.PARAMS_ERROR);
        ReminderTask task = new ReminderTask();
        task.setUserId(1L);
        task.setTitle(addRequest.getTitle());
        task.setContent(addRequest.getContent());
        task.setTaskType(addRequest.getTaskType());
        task.setTriggerTime(addRequest.getTriggerTime());
        task.setNextExecuteTime(addRequest.getNextExecuteTime());
        task.setEndTime(addRequest.getEndTime());
        task.setStatus(1);
        task.setIsDeleted(0);
        boolean result = reminderTaskService.save(task);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(task.getId());
    }

    /**
     * 删除提醒任务（逻辑删除）
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteReminderTask(@RequestBody DeleteRequest deleteRequest) {
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        boolean result = reminderTaskService.removeById(deleteRequest.getId());
        return ResultUtils.success(result);
    }

    /**
     * 更新提醒任务
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateReminderTask(@RequestBody ReminderTaskUpdateRequest updateRequest) {
        ThrowUtils.throwIf(updateRequest == null || updateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        ReminderTask task = reminderTaskService.getById(updateRequest.getId());
        ThrowUtils.throwIf(task == null, ErrorCode.NOT_FOUND_ERROR);
        if (updateRequest.getTitle() != null) {
            task.setTitle(updateRequest.getTitle());
        }
        if (updateRequest.getContent() != null) {
            task.setContent(updateRequest.getContent());
        }
        if (updateRequest.getTaskType() != null) {
            task.setTaskType(updateRequest.getTaskType());
        }
        if (updateRequest.getTriggerTime() != null) {
            task.setTriggerTime(updateRequest.getTriggerTime());
        }
        if (updateRequest.getNextExecuteTime() != null) {
            task.setNextExecuteTime(updateRequest.getNextExecuteTime());
        }
        if (updateRequest.getEndTime() != null) {
            task.setEndTime(updateRequest.getEndTime());
        }
        if (updateRequest.getStatus() != null) {
            task.setStatus(updateRequest.getStatus());
        }
        boolean result = reminderTaskService.updateById(task);
        return ResultUtils.success(result);
    }

    /**
     * 获取单个提醒任务
     */
    @GetMapping("/get")
    public BaseResponse<ReminderTaskVo> getReminderTask(@RequestParam("id") Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR);
        ReminderTask task = reminderTaskService.getById(id);
        ReminderTaskVo taskVo = new ReminderTaskVo();
        BeanUtil.copyProperties(task, taskVo);
        return ResultUtils.success(taskVo);
    }

    /**
     * 分页查询提醒任务
     */
    @PostMapping("/list/page")
    public BaseResponse<List<ReminderTaskVo>> listReminderTaskByPage(@RequestBody ReminderTaskQueryRequest queryRequest) {
        Page<ReminderTask> page = reminderTaskService.listReminderTaskByPage(queryRequest);
        List<ReminderTask> records = page.getRecords();
        List<ReminderTaskVo> taskVoList = records.stream()
                .map(task -> {
                    ReminderTaskVo taskVo = new ReminderTaskVo();
                    BeanUtil.copyProperties(task, taskVo);
                    return taskVo;
                })
                .toList();
        return ResultUtils.success(taskVoList);
    }

    /**
     * 列表查询（不分页）
     */
    @PostMapping("/list")
    public BaseResponse<List<ReminderTaskVo>> listReminderTask(@RequestBody ReminderTaskQueryRequest queryRequest) {
        List<ReminderTask> list = reminderTaskService.list(reminderTaskService.getQueryWrapper(queryRequest));
        List<ReminderTaskVo> taskVoList = list.stream()
                .map(task -> {
                    ReminderTaskVo taskVo = new ReminderTaskVo();
                    BeanUtil.copyProperties(task, taskVo);
                    return taskVo;
                })
                .toList();
        return ResultUtils.success(taskVoList);
    }
}
