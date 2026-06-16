package com.wolf.ai_talk_with_children.ai.notify;

import com.wolf.ai_talk_with_children.core.TalkWithChildFacade;
import com.wolf.ai_talk_with_children.core.handler.StrToAudioHandler;
import com.wolf.ai_talk_with_children.pojo.entity.ReminderTask;
import com.wolf.ai_talk_with_children.websocket.DeviceAiChunkMeta;
import com.wolf.ai_talk_with_children.websocket.EmbeddedDeviceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderAiNotifier {

    private final TalkWithChildFacade talkWithChildFacade;
    private final StrToAudioHandler strToAudioHandler;

    /**
     * 使用大模型 + TTS，通过 WebSocket 向设备广播一条提醒语音
     */
    public void notifyByAi(ReminderTask task, LocalDateTime now) {
        String prompt = buildPrompt(task, now);

        // 1) 调用大模型，得到流式提醒文案
        Flux<String> aiTextFlux = talkWithChildFacade.chatWithChildByStr(prompt);

        // 2) 文本流 → 语音流
        Flux<byte[]> audioFlux = strToAudioHandler.handle2Flux(aiTextFlux);

        // 3) 订阅语音流并通过 WebSocket 广播给所有设备
        audioFlux.subscribe(
                chunk -> {
                    if (chunk == null || chunk.length == 0) {
                        return;
                    }
                    DeviceAiChunkMeta meta = DeviceAiChunkMeta.builder()
                            .type(1)                         // 1 = 大模型生成的 TTS 音频块
                            .text(task.getTitle())          // 这里用任务标题，也可以换成更详细的文案
                            .audioLength(chunk.length)
                            .build();

                    EmbeddedDeviceHandler.broadcastTextMessage(meta);
                    EmbeddedDeviceHandler.broadcastAudio(chunk);
                },
                error -> {
                    log.error("[ReminderAiNotifier] 任务ID={} 推送 AI 语音失败", task.getId(), error);
                },
                () -> {
                    log.info("[ReminderAiNotifier] 任务ID={} AI 语音推送完成", task.getId());
                }
        );
    }

    /**
     * 构造给大模型的提醒 prompt
     */
    private String buildPrompt(ReminderTask task, LocalDateTime now) {
        String timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        if (task ==  null){
            return "";
        }
        String content = (task.getContent() != null && !task.getContent().isBlank())
                ? task.getContent()
                : task.getTitle();

        return "你是一位老人的陪伴者，现在时间是 " + timeStr + "。"
                + "请用 1 句简短、适合老人听的中文口吻提醒他/她："
                + task.getTitle()
                + "。不要展开对话，不要输出多句话，只说提醒他/她。";
    }
}
