package com.wolf.ai_talk_with_children.core.factory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.FluxSink;

@Component
public class StrToAudioFactory {
    @Value("${aliyun.appKey}")
    private String appKey;

    @Value("${aliyun.accessKeyId}")
    private String accessKeyId;

    @Value("${aliyun.accessKeySecret}")
    private String accessKeySecret;
    public StrToAudioSynthesizer getSynthesizer(FluxSink<byte[]> sink) {
        StrToAudioSynthesizer synthesizer = new StrToAudioSynthesizer(
                appKey,
                accessKeyId,
                accessKeySecret,
                sink::next,
                sink::complete,
                errorMsg -> sink.error(new RuntimeException(errorMsg))
        );
        return synthesizer;
    }

}