package com.wolf.ai_talk_with_children.pojo.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 情绪占比统计表实体类（对应emotion_ratio表）
 * MyBatis Flex 实体类规范
 */
@Data
@Table("emotion_ratio") // 指定关联的数据库表名
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmotionRatio {

    /**
     * 主键ID（自增）
     */
    @Id(keyType = KeyType.Auto) // 标记主键字段
    private Long id;

    /**
     * 用户ID
     */
    @Column("user_id")
    private Long userId;

    /**
     * 时间维度（1-小时级，2-天级）
     * 注：MyBatis Flex会自动将枚举的code值（int）映射到数据库的tinyint字段
     */
    @Column("time_dimension")
    private Integer timeDimension;

    /**
     * 愤怒情绪占比（%）
     */
    @Column("angry_ratio")
    private BigDecimal angryRatio = BigDecimal.ZERO;

    /**
     * 厌恶情绪占比（%）
     */
    @Column("disgust_ratio")
    private BigDecimal disgustRatio = BigDecimal.ZERO;

    /**
     * 恐惧情绪占比（%）
     */
    @Column("fear_ratio")
    private BigDecimal fearRatio = BigDecimal.ZERO;

    /**
     * 开心情绪占比（%）
     */
    @Column("happy_ratio")
    private BigDecimal happyRatio = BigDecimal.ZERO;

    /**
     * 中性情绪占比（%）
     */
    @Column("neutral_ratio")
    private BigDecimal neutralRatio = BigDecimal.ZERO;

    /**
     * 悲伤情绪占比（%）
     */
    @Column("sad_ratio")
    private BigDecimal sadRatio = BigDecimal.ZERO;

    /**
     * 惊讶情绪占比（%）
     */
    @Column("surprise_ratio")
    private BigDecimal surpriseRatio = BigDecimal.ZERO;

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
}