// src/test/java/com/wolf/ai_talk_with_children/TalkWithChildMicrophoneTest.java
package com.wolf.ai_talk_with_children;

import com.wolf.ai_talk_with_children.core.PhoneCallStyleTalkFacade;
import com.wolf.ai_talk_with_children.core.TalkWithChildFacade;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioStreamMessage;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sound.sampled.*;
import reactor.core.publisher.Flux;

import java.io.IOException;

@Slf4j
@SpringBootTest
public class TalkWithChildMicrophoneTest {

    private static final int SAMPLE_RATE = 16000;   // 16kHz
    private static final int SAMPLE_SIZE = 16;      // 16bit
    private static final int CHANNELS = 1;          // mono
    private static final int BUFFER_SIZE = 3200;    // ≈100ms

    private static final AudioFormat AUDIO_FORMAT = new AudioFormat(
            SAMPLE_RATE, SAMPLE_SIZE, CHANNELS, true, false
    );

    @Autowired
    private TalkWithChildFacade talkWithChildFacade;
    
    @Autowired
    private PhoneCallStyleTalkFacade phoneCallStyleTalkFacade; // ✅ 新增全双工门面

    @Test
    public void testChatWithChildByMicrophone() throws Exception {
        // 1. 打开麦克风
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, AUDIO_FORMAT);
        if (!AudioSystem.isLineSupported(info)) {
            throw new IllegalStateException("系统不支持所需音频格式: " + AUDIO_FORMAT);
        }

        TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
        microphone.open(AUDIO_FORMAT);
        microphone.start();

        // 打开扬声器，用于播放 AI 返回的音频
        DataLine.Info speakerInfo = new DataLine.Info(SourceDataLine.class, AUDIO_FORMAT);
        if (!AudioSystem.isLineSupported(speakerInfo)) {
            throw new IllegalStateException("系统不支持扬声器输出格式: " + AUDIO_FORMAT);
        }
        SourceDataLine speaker = (SourceDataLine) AudioSystem.getLine(speakerInfo);
        speaker.open(AUDIO_FORMAT);
        speaker.start();

        log.info("🎤 麦克风已启动，请开始说话...");

        // 2. 构建 Flux<AudioChunk>（实时从麦克风读取）
        Flux<AudioChunk> audioChunkFlux = Flux.create(sink -> {
            Thread readerThread = new Thread(() -> {
                byte[] buffer = new byte[BUFFER_SIZE];
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        int bytesRead = microphone.read(buffer, 0, buffer.length);
                        if (bytesRead > 0) {
                            byte[] data = new byte[bytesRead];
                            System.arraycopy(buffer, 0, data, 0, bytesRead);

                            // 注意：这里 endOfUtterance = false（流式识别）
                            // 实际设备应在用户停顿后设为 true，此处简化
                            AudioChunk chunk = AudioChunk.builder()
                                    .data(data)
                                    .timestamp(System.currentTimeMillis())
                                    .endOfUtterance(false)
                                    .build();

                            sink.next(chunk);
                        }
                    }
                } catch (Exception e) {
                    if (!Thread.currentThread().isInterrupted()) {
                        sink.error(e);
                    }
                }
            });
            readerThread.setDaemon(true);
            readerThread.start();

            // 取消时中断线程
            sink.onCancel(readerThread::interrupt);
        });

        // 3. 调用端到端语音对话服务（✅ 使用支持打断的版本）
        Flux<AudioStreamMessage> responseFlux = phoneCallStyleTalkFacade.chatWithInterruption(audioChunkFlux);

        // 4. 订阅并打印结果
        var subscription = responseFlux.subscribe(
                msg -> {
                    switch (msg.getType()) {
                        case USER_TEXT:
                            log.info("✅ ASR 识别结果: {}", msg.getText());
                            break;
                        case AI_TEXT:
                            log.info("🤖 AI 文本回复: {}", msg.getText());
                            break;
                        case AI_AUDIO:
                            byte[] audio = msg.getAudioData();
                            if (audio != null && audio.length > 0) {
                                speaker.write(audio, 0, audio.length);
                            }
                            break;
                        case CONTROL:
                            log.info("ControlItem: {}", msg.getControlCode());
                            break;
                    }
                },
                error -> log.error("❌ 对话发生错误", error),
                () -> log.info("🔚 对话流结束")
        );

        // 5. 等待用户手动结束（按回车）
        System.out.println("\n🎙️ 正在录音和对话中... 说完后请按 [Enter] 键停止");
        System.in.read(); // 阻塞主线程

        // 6. 清理资源
        subscription.dispose();
        microphone.stop();
        microphone.close();
        speaker.stop();
        speaker.close();
        log.info("🛑 测试已结束");
    }
}