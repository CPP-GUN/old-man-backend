package com.wolf.ai_talk_with_children.ai.tool;

import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import com.wolf.ai_talk_with_children.service.ReminderTaskService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Langchain4j 工具：创建提醒任务
 */
@Component
@RequiredArgsConstructor
public class ReminderTaskTools {

    private final ReminderTaskService reminderTaskService;

    /**
     * 调度类型：一次性 / 每天
     */
    public enum ScheduleType {
        ONCE,
        DAILY
    }

    @Tool("创建一个提醒任务，例如：“明天早上九点整提醒我买票”。大模型应先把用户说的时间解析成本地时间，再调用本工具。返回值是创建成功后的任务 ID。")
    public Long createReminderTask(
            @P("提醒标题，如“买票提醒”“吃药提醒”。") String title,
            @P("提醒内容，可以使用用户原话或稍作润色。") String content,
            @P("任务类型：一次性=ONCE，每天=DAILY。") ScheduleType scheduleType,
            @P("首次触发时间，本地时间，ISO-8601 格式，例如 2025-01-01T09:00:00。可以调用工具获得当前时间") LocalDateTime triggerTime,
            @P("结束时间，本地时间，ISO-8601 格式，可为空。对于每天任务表示重复到什么时候结束。") LocalDateTime endTime
    ) {
        Long userId = 1L;

        ReminderTask task = new ReminderTask();
        task.setUserId(userId);
        task.setTitle(title);
        task.setContent(content);

        int taskType = (scheduleType == ScheduleType.ONCE) ? 1 : 2;
        task.setTaskType(taskType);
        task.setTriggerTime(triggerTime);
        task.setNextExecuteTime(triggerTime);
        task.setEndTime(endTime);
        task.setStatus(1);
        task.setIsDeleted(0);

        boolean saved = reminderTaskService.save(task);
        if (!saved) {
            throw new RuntimeException("创建提醒任务失败");
        }
        return task.getId();
    }

    @Tool("获取当前时间")
    public LocalDateTime getNow(){
        return LocalDateTime.now();
    }
}
