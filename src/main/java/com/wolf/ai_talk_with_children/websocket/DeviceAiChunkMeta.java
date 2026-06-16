package com.wolf.ai_talk_with_children.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下行给嵌入式设备的 AI 音频块元数据。
 * 协议：一条 JSON（本类）后，紧跟着一条 Binary 帧，Binary 长度为 audioLength。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceAiChunkMeta {

    /**
     * 消息类型：1 = 大模型生成的 TTS 音频块，2 = 留言，3 = 放歌，4 = 休眠，5 = 提醒
     */
    private int type;

    /**
     * 本音频块对应的文本内容（可选，设备可用于显示字幕）
     */
    private String text;

    /**
     * 紧随其后的 Binary 帧的字节长度（单位：byte）
     */
    private int audioLength;
}
