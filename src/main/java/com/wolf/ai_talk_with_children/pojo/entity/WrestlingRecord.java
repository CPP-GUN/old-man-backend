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
 * 摔跤记录表实体类
 * 对应数据库表：wrestling_record
 */
@Data
@Table("wrestling_record") // 指定关联的数据库表名
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WrestlingRecord {

    /**
     * 主键ID
     */
    @Id(keyType = KeyType.Auto) // 标识主键字段，MyBatisFlex会自动处理自增逻辑
    private Long id;

    /**
     * 用户ID，关联用户表的主键
     */
    @Column("user_id") // 映射数据库字段名（若字段名与属性名驼峰匹配，可省略）
    private Long userId;

    /**
     * 记录创建时间
     * MyBatisFlex会在插入数据时自动填充当前时间
     */
    @Column(value = "create_time", onInsertValue = "now()")
    private LocalDateTime createTime;

    /**
     * 记录更新时间
     * MyBatisFlex会在插入/更新数据时自动填充当前时间
     */
    @Column(value = "update_time", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updateTime;

    /**
     * 是否删除：0-未删除，1-已删除
     * MyBatisFlex会自动过滤已删除数据（查询时默认不查is_deleted=1的记录）
     */
    @Column(isLogicDelete = true)
    private Integer isDeleted;
}