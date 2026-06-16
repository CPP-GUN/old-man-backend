package com.wolf.ai_talk_with_children.pojo.entity;

import com.mybatisflex.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户病史记录表实体类
 * 对应数据库表：medical_history
 *
 * @author 开发者名称
 * @date 2025-12-30
 */
@Data
@Table(value = "medical_history", comment = "用户病史记录表")
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalHistory {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 关联的用户ID（外键关联用户表）
     */
    @Column(comment = "关联的用户ID（外键关联用户表）")
    private Long userId;

    /**
     * 疾病类型（1-慢性病，2-传染病，3-肿瘤病，4-重大手术，5-过敏）
     */
    @Column(comment = "疾病类型（1-慢性病，2-传染病，3-肿瘤病，4-重大手术，5-过敏）")
    private String diseaseType;

    /**
     * 病史详情内容（症状、诊疗过程、用药情况等）
     */
    @Column(comment = "病史详情内容（症状、诊疗过程、用药情况等）")
    private String content;

    /**
     * 记录创建时间
     */
    @Column(value = "create_time", onInsertValue = "now()")
    private LocalDateTime createTime;

    /**
     * 记录更新时间
     */
    @Column(value = "update_time", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标识：0-未删除，1-已删除
     */
    @Column(isLogicDelete = true)
    private Integer isDeleted;
}