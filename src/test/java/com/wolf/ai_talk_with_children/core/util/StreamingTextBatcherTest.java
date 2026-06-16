package com.wolf.ai_talk_with_children.core.util;

import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;

/**
 * StreamingTextBatcher 测试
 */
class StreamingTextBatcherTest {

    @Test
    void batchByCharCount_shouldSendFirstBatchAt10Chars() {
        // 模拟 AI 流式输出（每次1个字）
        Flux<String> input = Flux.just(
            "好", "的", "，", "我", "给", "你", "讲", "个", "故", "事"  // 10个字
        ).delayElements(Duration.ofMillis(10));
        
        Flux<String> result = StreamingTextBatcher.batchByCharCount(input);
        
        StepVerifier.create(result)
            .expectNext("好的，我给你讲个故事") // 首批10字
            .verifyComplete();
    }

    @Test
    void batchByCharCount_shouldSendSubsequentBatchesAt25Chars() {
        // 模拟长文本输出
        Flux<String> input = Flux.just(
            // 第一批：10字
            "好", "的", "，", "我", "给", "你", "讲", "个", "故", "事",
            // 第二批：25字（15字补足）
            "：", "从", "前", "有", "座", "山", "，", "山", "上", "有",
            "座", "庙", "，", "庙", "里", "有", "个", "老", "和", "尚",
            "在", "给", "小", "和", "尚",
            // 第三批：不足25字也发送
            "讲", "故", "事"
        );
        
        Flux<String> result = StreamingTextBatcher.batchByCharCount(input);
        
        StepVerifier.create(result)
            .expectNext("好的，我给你讲个故事") // 首批10字
            .assertNext(batch -> {
                // 第二批应该是25字左右
                System.out.println("第二批: " + batch);
                assert batch.length() >= 20; // 大约25字
            })
            .assertNext(batch -> {
                // 最后一批（不足25字）
                System.out.println("最后一批: " + batch);
                assert batch.contains("讲故事");
            })
            .verifyComplete();
    }

    @Test
    void batchByCharCount_shouldHandleEnglishAndChinese() {
        Flux<String> input = Flux.just(
            "Hello", " ", "世", "界", "!", " ", "I", " ", "am", " ", "一", "个", "AI"
        );
        
        Flux<String> result = StreamingTextBatcher.batchByCharCount(input);
        
        StepVerifier.create(result)
            .expectNextCount(1) // 应该合并为1批（不足10字的英文单词）
            .verifyComplete();
    }
    
    @Test
    void batchByCharCount_shouldHandleEmptyStrings() {
        Flux<String> input = Flux.just("", "你", "", "好", null, "啊");
        
        Flux<String> result = StreamingTextBatcher.batchByCharCount(input);
        
        StepVerifier.create(result)
            .expectNext("你好啊") // 空字符串应该被忽略
            .verifyComplete();
    }
}
