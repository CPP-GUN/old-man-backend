// src/test/java/com/wolf/ai_talk_with_children/MicrophoneStreamingTest.java
package com.wolf.ai_talk_with_children;

import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.factory.AudioToStrTranscriber;
import com.wolf.ai_talk_with_children.core.factory.AudioToStrFactory;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sound.sampled.*;

@SpringBootTest
public class MicrophoneStreamingTest {

    private static final Logger logger = LoggerFactory.getLogger(MicrophoneStreamingTest.class);

    @Autowired
    private AudioToStrFactory audioToStrFactory;

    // 录音参数：必须与阿里云要求一致
    private static final int SAMPLE_RATE = 16000;     // 16kHz
    private static final int SAMPLE_SIZE = 16;        // 16bit
    private static final int CHANNELS = 1;            // 单声道
    private static final AudioFormat FORMAT = new AudioFormat(
            SAMPLE_RATE, SAMPLE_SIZE, CHANNELS, true, false
    );

    // 每次读取的缓冲区大小（3200 字节 ≈ 100ms 音频）
    private static final int BUFFER_SIZE = 3200;


    @Test
    public void testMicrophoneStreaming() throws Exception {
        // 1. 获取阿里云配置
        String appKey = audioToStrFactory.getAppKey();
        String accessKeyId = audioToStrFactory.getAccessKeyId();
        String accessKeySecret = audioToStrFactory.getAccessKeySecret();

        // 2. 创建识别器
        AudioToStrTranscriber transcriber = new AudioToStrTranscriber(
                appKey, accessKeyId, accessKeySecret
        );
        transcriber.start();

        // 3. 打开麦克风
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
        if (!AudioSystem.isLineSupported(info)) {
            throw new IllegalStateException("当前系统不支持所需的音频格式: " + FORMAT);
        }

        TargetDataLine microphone = (TargetDataLine) AudioSystem.getLine(info);
        microphone.open(FORMAT);
        microphone.start();
        logger.info("🎤 麦克风已开启，请开始说话（按 Enter 键结束）");

        // 4. 启动音频采集线程
        Thread audioThread = new Thread(() -> {
            byte[] buffer = new byte[BUFFER_SIZE];
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    int bytesRead = microphone.read(buffer, 0, buffer.length);
                    if (bytesRead > 0) {
                        // 构造 AudioChunk（注意：不要设 endOfUtterance=true）
                        var chunk = AudioChunk.builder()
                                .data(buffer)
                                .timestamp(System.currentTimeMillis())
                                .endOfUtterance(false) // 实时流，不主动结束
                                .build();
                        transcriber.sendAudioChunk(chunk);
                    }
                }
            } catch (Exception e) {
                logger.error("音频采集异常", e);
            }
        });
        audioThread.setDaemon(true);
        audioThread.start();

        // 5. 等待用户输入（按回车结束）
        System.out.println("🎙️ 正在录音... 说完后按 [Enter] 键停止");
        System.in.read(); // 阻塞直到用户按回车

        // 6. 停止录音并结束识别
        logger.info("🛑 停止录音...");
        audioThread.interrupt();
        microphone.stop();
        microphone.close();

        // 关键：通知服务端“语音结束”
        transcriber.stop(); // 会触发 onSentenceEnd 和 onTranscriptionComplete

        // 等待最终结果返回（最多 5 秒）
        Thread.sleep(5000);

        // 7. 关闭资源
        transcriber.shutdown();
        logger.info("✅ 识别完成，程序结束");
    }
}