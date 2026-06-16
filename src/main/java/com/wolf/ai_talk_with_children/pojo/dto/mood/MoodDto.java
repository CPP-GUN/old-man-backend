package com.wolf.ai_talk_with_children.pojo.dto.mood;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MoodDto {

    /**
     * 时间维度（1-小时级，2-天级）
     * 注：MyBatis Flex会自动将枚举的code值（int）映射到数据库的tinyint字段
     */
    private Integer timeDimension;

    /**
     * 记录开始时间
     */
    private LocalDateTime startTime;

    /**
     * 记录结束时间
     */
    private LocalDateTime endTime;
}
