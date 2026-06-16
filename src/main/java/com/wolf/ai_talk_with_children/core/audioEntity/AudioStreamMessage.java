package com.wolf.ai_talk_with_children.core.audioEntity;

import lombok.*;

// 输出：服务器返回给设备的流事件
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AudioStreamMessage {

    public enum Type {
        // 服务器已经识别出的用户语音文本（方便设备显示字幕）
        USER_TEXT,
        // AI 的文本回复（如果设备需要文字，可以用）
        AI_TEXT,
        // AI 的 TTS 音频帧（设备真正播放的内容）
        AI_AUDIO,
        // 一些控制类事件，例如一句话结束
        CONTROL
    }

    private Type type;

    // 对于 USER_TEXT/AI_TEXT，这里是文本内容
    private String text;

    // 对于 AI_AUDIO，这里是音频帧数据
    private byte[] audioData;

    // 控制信息，如 "END_OF_UTTERANCE"、"END_OF_CONVERSATION" 等（可选）
    private String controlCode;

    // ... getter/setter ...
}
