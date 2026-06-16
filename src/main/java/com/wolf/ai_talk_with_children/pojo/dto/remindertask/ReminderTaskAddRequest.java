package com.wolf.ai_talk_with_children.pojo.dto.remindertask;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 创建提醒任务请求。
 */
@Data
public class ReminderTaskAddRequest implements Serializable {



    /**
     * 提醒标题
     */
    private String title;

    /**
     * 提醒内容
     */
    private String content;

    /**
     * 任务类型：1=一次性 2=每天
     */
    private Integer taskType;

    /**
     * 一次性任务执行时间
     */
    private LocalDateTime triggerTime;

    /**
     * 下一次执行时间（如每天任务首次执行时间）
     */
    private LocalDateTime nextExecuteTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;


    private static final long serialVersionUID = 1L;
}
