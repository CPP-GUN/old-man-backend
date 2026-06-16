package com.wolf.ai_talk_with_children.pojo.dto.remindertask;

import com.wolf.ai_talk_with_children.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 提醒任务查询请求。
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ReminderTaskQueryRequest extends PageRequest implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 任务类型：1=一次性 2=每天
     */
    private Integer taskType;

    /**
     * 状态：1=启用 2=暂停
     */
    private Integer status;

    private String title;

    private static final long serialVersionUID = 1L;
}
