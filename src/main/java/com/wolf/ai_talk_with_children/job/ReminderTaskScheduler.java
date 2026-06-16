package com.wolf.ai_talk_with_children.job;

import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.ai.notify.ReminderAiNotifier;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import com.wolf.ai_talk_with_children.service.ReminderTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 简单的提醒任务扫描 Job：
 * 每分钟扫描一次，即将/已经到期的任务，并在日志中打印出来。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderTaskScheduler {

    private final ReminderTaskService reminderTaskService;

    private final ReminderAiNotifier reminderAiNotifier;

    /**
     * 每分钟执行一次扫描。
     *
     * cron 表达式说明：
     *   0 1 * * * ?  -> 每分钟第 0 秒执行
     */
    @Scheduled(cron = "0 */1 * * * ?")
    public void scanDueReminderTasks() {
        LocalDateTime now = LocalDateTime.now();
        // 查询条件：
        // 1. 状态 = 1（启用）
        // 2. 未删除（isDeleted = 0）
        // 3. nextExecuteTime 不为空且 <= 当前时间
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq(ReminderTask::getStatus, 1)
                .eq(ReminderTask::getIsDeleted, 0)
                .le(ReminderTask::getNextExecuteTime, now);

        List<ReminderTask> dueTaskList = reminderTaskService.list(queryWrapper);

        if (dueTaskList.isEmpty()) {
            log.info("[ReminderTaskScheduler] 当前时间 {} 暂无到期的提醒任务", now);
            return;
        }

        log.info("[ReminderTaskScheduler] 当前时间 {} 共查询到 {} 条到期提醒任务：", now, dueTaskList.size());
        for (ReminderTask task : dueTaskList) {
            if (task.getTaskType() == 1) {
                reminderTaskService.removeById(task.getId());
            }else {
                task.setNextExecuteTime(task.getNextExecuteTime().plusDays(1));
                if (task.getNextExecuteTime().isAfter(task.getEndTime())){
                    reminderTaskService.removeById(task.getId());
                }
                reminderTaskService.updateById(task);
            }


            // 2) 调用大模型 + TTS，通过 WebSocket 播报提醒
            reminderAiNotifier.notifyByAi(task, now);
            log.info("[ReminderTaskScheduler] 任务ID={}, 用户ID={}, 标题='{}', nextExecuteTime={}",
                    task.getId(), task.getUserId(), task.getTitle(), task.getNextExecuteTime());
        }
    }
}
