package com.wolf.ai_talk_with_children.core.handler;

import com.wolf.ai_talk_with_children.core.factory.StrToAudioFactory;
import com.wolf.ai_talk_with_children.core.factory.StrToAudioSynthesizer;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 文本转语音处理器：将 Flux<String> 文本流转换为 Flux<byte[]> 音频流
 */
@Component
public class StrToAudioHandler {
    @Resource
    private StrToAudioFactory strToAudioFactory;


    /**
     * 将 AI 文本流转换为音频字节流（每收到一段文本，就陆续输出音频数据包）
     */
    public Flux<byte[]> handle2Flux(Flux<String> textFlux) {
        return Flux.create(sink -> {
            StrToAudioSynthesizer synthesizer = strToAudioFactory.getSynthesizer(sink);

            try {
                synthesizer.start();
            } catch (Exception e) {
                sink.error(e);
                synthesizer.shutdown();
                return;
            }

            textFlux.subscribe(
                    text -> {
                        try {
                            synthesizer.sendText(text);
                        } catch (Exception e) {
                            sink.error(e);
                        }
                    },
                    error -> {
                        sink.error(error);
                        synthesizer.shutdown();
                    },
                    () -> {
                        try {
                            synthesizer.stop();
                        } catch (Exception e) {
                            sink.error(e);
                        } finally {
                            synthesizer.shutdown();
                        }
                    }
            );

            sink.onDispose(synthesizer::shutdown);
        });
    }
}
