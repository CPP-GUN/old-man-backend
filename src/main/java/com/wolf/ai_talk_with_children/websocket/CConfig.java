package com.wolf.ai_talk_with_children.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CConfig {
    private String type;
    private String format;
    private int channels;
    private int rate;
    private int chunkSize;
    private boolean endOfUtterance;
}
