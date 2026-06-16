package com.wolf.ai_talk_with_children.pojo.dto.chat;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.time.LocalDateTime;


@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatDialogueDto {
    /**
     * 主键ID
     */
     // 标记主键
    // 标识自增列（对应 AUTO_INCREMENT）
    private Long id;

    /**
     * 发送者类型：0是子女，1是老人
     */
    private Integer senderType;

    /**
     * 消息类型：0-文本 1-音频（默认0）
     */
    private Integer messageType;

    /**
     * 消息内容（文本/音频URL）
     */
    private String messageContent;


    /**
     * 记录创建时间（默认当前时间）
     */
    private LocalDateTime createTime;

    /**
     * 记录更新时间（默认当前时间，更新时自动刷新）
     */
    private LocalDateTime updateTime;

}
