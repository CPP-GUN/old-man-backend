package com.wolf.ai_talk_with_children.pojo.dto.MedicalHistory;

import com.mybatisflex.annotation.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalHistoryDto {

    /**
     * 疾病类型（1-慢性病，2-传染病，3-肿瘤病，4-重大手术，5-过敏）
     */
    private String diseaseType;

    /**
     * 病史详情内容（症状、诊疗过程、用药情况等）
     */
    private String content;
}
