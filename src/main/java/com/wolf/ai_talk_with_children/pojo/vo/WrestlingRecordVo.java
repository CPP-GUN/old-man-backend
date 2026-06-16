package com.wolf.ai_talk_with_children.pojo.vo;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WrestlingRecordVo {
    /**
     * 主键ID
     */
    private Long id;


    /**
     * 记录创建时间
     * MyBatisFlex会在插入数据时自动填充当前时间
     */
    private LocalDateTime createTime;

    /**
     * 记录更新时间
     * MyBatisFlex会在插入/更新数据时自动填充当前时间
     */
    private LocalDateTime updateTime;

}
