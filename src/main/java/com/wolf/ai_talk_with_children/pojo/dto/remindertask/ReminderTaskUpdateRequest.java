package com.wolf.ai_talk_with_children.pojo.dto.remindertask;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 更新提醒任务请求。
 */
@Data
public class ReminderTaskUpdateRequest implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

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
     * 下次执行时间
     */
    private LocalDateTime nextExecuteTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;


    /**
     * 状态：1=启用 2=暂停 3=已完成 4=已取消
     */
    private Integer status;

    private static final long serialVersionUID = 1L;
}
