package com.wolf.ai_talk_with_children.pojo.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 单聊对话信息表（仅文本/音频）实体类
 *
 * @author 开发者名称
 * @since 2025-12-24
 */
@Data
@Table("chat_dialogue") // 指定数据库表名
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatDialogue {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto) // 标记主键
    // 标识自增列（对应 AUTO_INCREMENT）
    private Long id;

    /**
     * 用户id
     */
    @Column("user_id") // 显式指定列名（可省略，MyBatis Flex 默认下划线转驼峰）
    private Long userId;

    /**
     * 发送者类型：0是子女，1是老人
     */
    @Column("sender_type")
    private Integer senderType;

    /**
     * 消息类型：0-文本 1-音频（默认0）
     */
    @Column("message_type")
    private Integer messageType;

    /**
     * 消息内容（文本/音频URL）
     */
    @Column("message_content")
    private String messageContent;

    /**
     * 软删除标识：0-未删除 1-已删除（默认0）
     */
    @Column(isLogicDelete = true)
    private Integer isDeleted;

    /**
     * 记录创建时间（默认当前时间）
     */
    @Column(value = "create_time", onInsertValue = "now()")
    private LocalDateTime createTime;

    /**
     * 记录更新时间（默认当前时间，更新时自动刷新）
     */
    @Column(value = "update_time", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updateTime;


    // 可选：添加常用的常量定义（便于业务代码使用）
    public static class SenderType {
        /**
         * 子女
         */
        public static final Integer CHILD = 0;
        /**
         * 老人
         */
        public static final Integer ELDERLY = 1;
    }

    public static class MessageType {
        /**
         * 文本
         */
        public static final Integer TEXT = 0;
        /**
         * 音频
         */
        public static final Integer AUDIO = 1;
    }

    public static class IsDeleted {
        /**
         * 未删除
         */
        public static final Integer NO = 0;
        /**
         * 已删除
         */
        public static final Integer YES = 1;
    }
}