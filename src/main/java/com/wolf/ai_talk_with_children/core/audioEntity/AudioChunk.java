// com/wolf/ai_talk_with_children/core/model/AudioChunk.java
package com.wolf.ai_talk_with_children.core.audioEntity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@AllArgsConstructor
@RequiredArgsConstructor
@Builder
public class AudioChunk {
    private byte[] data;           // 原始音频字节（16kHz, 16bit, mono, PCM）
    private long timestamp;        // 客户端时间戳（毫秒，可选）
    private boolean endOfUtterance; // 是否为一句话结尾（由前端 VAD 或用户点击“说完”触发）
}