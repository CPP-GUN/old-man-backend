package com.wolf.ai_talk_with_children.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalHistoryVo {

    /**
     * 主键ID
     */
    private Long id;


    /**
     * 疾病类型（1-慢性病，2-传染病，3-肿瘤病，4-重大手术，5-过敏）
     */
    private String diseaseType;

    /**
     * 病史详情内容（症状、诊疗过程、用药情况等）
     */
    private String content;

    /**
     * 记录创建时间
     */
    private LocalDateTime createTime;

    /**
     * 记录更新时间
     */
    private LocalDateTime updateTime;

}
