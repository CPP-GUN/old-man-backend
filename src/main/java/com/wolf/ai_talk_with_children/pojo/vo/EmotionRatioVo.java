package com.wolf.ai_talk_with_children.pojo.vo;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmotionRatioVo {

    /**
     * 主键ID（自增）
     */
    private Long id;

    /**
     * 愤怒情绪占比（%）
     */
    private BigDecimal angryRatio = BigDecimal.ZERO;

    /**
     * 厌恶情绪占比（%）
     */
    private BigDecimal disgustRatio = BigDecimal.ZERO;

    /**
     * 恐惧情绪占比（%）
     */
    private BigDecimal fearRatio = BigDecimal.ZERO;

    /**
     * 开心情绪占比（%）
     */
    private BigDecimal happyRatio = BigDecimal.ZERO;

    /**
     * 中性情绪占比（%）
     */
    private BigDecimal neutralRatio = BigDecimal.ZERO;

    /**
     * 悲伤情绪占比（%）
     */
    private BigDecimal sadRatio = BigDecimal.ZERO;

    /**
     * 惊讶情绪占比（%）
     */
    private BigDecimal surpriseRatio = BigDecimal.ZERO;



}
