package com.wolf.ai_talk_with_children.pojo.dto.MedicalHistory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalHistoryUpdateDto {

    private Long id;

    private String content;
}
