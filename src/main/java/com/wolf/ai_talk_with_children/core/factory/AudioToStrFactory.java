package com.wolf.ai_talk_with_children.core.factory;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// 从 Spring 配置中获取值（比如在 Service 中）
@Service
@Data
public class AudioToStrFactory {

    @Value("${aliyun.appkey}")
    private String appKey;
    @Value("${aliyun.accessKeyId}")
    private String accessKeyId;
    @Value("${aliyun.accessKeySecret}")
    private String accessKeySecret;

    public AudioToStrTranscriber getTranscriber() {
        // ✅ 现在字段有值了！
        return new AudioToStrTranscriber(appKey, accessKeyId, accessKeySecret);
    }
}