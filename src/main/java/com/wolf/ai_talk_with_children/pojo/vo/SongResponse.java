package com.wolf.ai_talk_with_children.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SongResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String accessPath;

    private Long fileSize;

}
