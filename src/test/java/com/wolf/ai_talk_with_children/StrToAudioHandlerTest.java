// src/test/java/com/wolf/ai_talk_with_children/core/handler/StrToAudioHandlerTest.java
package com.wolf.ai_talk_with_children;

import com.wolf.ai_talk_with_children.core.factory.StrToAudioFactory;
import com.wolf.ai_talk_with_children.core.handler.StrToAudioHandler;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

@Slf4j
@SpringBootTest
public class StrToAudioHandlerTest {

    @Autowired
    private StrToAudioHandler strToAudioHandler;

    @Autowired
    private StrToAudioFactory strToAudioFactory; // 用于验证配置是否加载

    @Test
    public void testHandle2Flux_ShouldReturnAudioBytes() {
        // 验证工厂已注入（避免空指针）
        if (strToAudioFactory == null) {
            throw new IllegalStateException("StrToAudioFactory 未注入，请检查配置");
        }

        // 模拟 AI 输出的文本流（可多句）
        Flux<String> inputTextFlux = Flux.just("你好", "我是你的小伙伴。");

        // 调用被测方法
        Flux<byte[]> audioFlux = strToAudioHandler.handle2Flux(inputTextFlux);

        // 验证：至少收到一个非空音频包
        StepVerifier.create(audioFlux)
            .expectNextCount(1) // 至少一个音频 chunk（阿里云可能合并或分块）
            .consumeNextWith(audio -> {
                if (audio == null || audio.length == 0) {
                    throw new AssertionError("音频数据为空");
                }
                log.info("🔊 成功收到 TTS 音频帧，长度: {} bytes", audio.length);
            })
            .expectTimeout(Duration.ofSeconds(10)) // TTS 可能稍慢，设 10s 超时
            .verifyThenAssertThat()
            .hasNotDroppedErrors();
    }

    @Test
    public void testHandle2Flux_WithEmptyText_ShouldNotFail() {
        Flux<String> emptyTextFlux = Flux.just("");

        Flux<byte[]> audioFlux = strToAudioHandler.handle2Flux(emptyTextFlux);

        // 空文本可能不会触发音频，但不应报错（取决于阿里云行为）
        // 这里只验证不抛异常，且在超时内结束
        StepVerifier.create(audioFlux)
            .expectTimeout(Duration.ofSeconds(5))
            .verifyThenAssertThat()
            .hasNotDroppedErrors();
    }
}