package com.wolf.ai_talk_with_children.core.handler;

import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.factory.AudioToStrFactory;
import com.wolf.ai_talk_with_children.core.factory.AudioToStrTranscriber;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;

@Slf4j
@Component
public class AudioToStrHandler {

    @Resource
    private AudioToStrFactory audioToStrFactory;

    /**
     * 将一段音频流转换为“多句文本”的流（每次 onSentenceEnd 输出一条）
     */
    public Flux<String> handle2Flux(Flux<AudioChunk> inputAudioFlux) {
        return inputAudioFlux
                .windowUntil(AudioChunk::isEndOfUtterance, true)
                .concatMap(windowFlux -> {
                    AudioToStrTranscriber audioToStrTranscriber = audioToStrFactory.getTranscriber();
                    return audioToStrTranscriber.transcribe(windowFlux)
                            .onErrorResume(e -> {
                                log.error("ASR 本次分段识别失败，已跳过该段", e);
                                return Flux.empty();
                            });
                });
    }

    /**
     * 将一段音频流转换为“多句文本”String
     */
    public String handle2Str(Flux<AudioChunk> inputAudioFlux) {
        Flux<String> resultFlux = handle2Flux(inputAudioFlux);
        // 阻塞等待所有结果，收集为 List，再拼接
        List<String> sentences = resultFlux.collectList().block(); // ⚠️ 阻塞！

        if (sentences == null || sentences.isEmpty()) {
            return "";
        }

        // 拼接所有句子（可根据需求加标点、换行等）
        return String.join(" ", sentences);
    }
}

