package com.wolf.ai_talk_with_children.core.util;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 流式文本分批器 - 按字数累积后发送
 * 
 * 策略：
 * - 第一批：累积到 10 字立即发送（降低首包延迟）
 * - 后续批次：每 25 字发送一次
 * - 流结束时：不足 25 字也立即发送
 * 
 * 示例：
 * 输入流: "好", "的", "，", "我", "给", "你", "讲", "个", "故", "事", "：", "从", "前", ...
 * 输出流: "好的，我给你讲个故", "事：从前有座山，山上有..." (每批25字)
 */
@Slf4j
public class StreamingTextBatcher {
    
    private static final int FIRST_BATCH_SIZE = 20;  // 首批字数
    private static final int NORMAL_BATCH_SIZE = 80; // 常规批次字数
    
    /**
     * 将流式文本按规则分批（支持 JSON 格式）
     * 
     * @param textFlux 输入的流式文本（可能是 JSON 或纯文本）
     * @return 分批后的纯文本流（已过滤无效内容）
     */
    public static Flux<String> batchByCharCount(Flux<String> textFlux) {
        return Flux.defer(() -> {
            AtomicReference<StringBuilder> buffer = new AtomicReference<>(new StringBuilder());
            AtomicInteger totalCharsSent = new AtomicInteger(0);
            AtomicBoolean isFirstBatch = new AtomicBoolean(true);
            
            return textFlux
                .concatMap(jsonOrText -> {
                    // ✅ 第1步：从 JSON 中提取纯文本，或验证纯文本有效性
                    String validText = extractTextFromJson(jsonOrText);

                    if (validText == null || validText.isEmpty()) {
                        log.debug("跳过无效文本: {}", truncate(jsonOrText, 50));
                        return Flux.empty();
                    }

                    // ✅ 第2步：追加到缓冲区
                    buffer.get().append(validText);
                    int currentLength = getCharCount(buffer.get().toString());

                    // ✅ 第3步：判断是否需要发送
                    int threshold = isFirstBatch.get() ? FIRST_BATCH_SIZE : NORMAL_BATCH_SIZE;

                    if (currentLength >= threshold) {
                        String batch = buffer.get().toString();
                        buffer.set(new StringBuilder()); // 清空缓冲区

                        totalCharsSent.addAndGet(currentLength);

                        if (isFirstBatch.get()) {
                            isFirstBatch.set(false);
                        }

                        return Flux.just(batch);
                    }

                    return Flux.empty(); // 还未达到阈值，不发送
                })
                .concatWith(Flux.defer(() -> {
                    // 流结束时，发送剩余内容（即使不足 25 字）
                    String remaining = buffer.get().toString();
                    if (!remaining.isEmpty() && isValidTtsText(remaining)) {
                        int remainingCount = getCharCount(remaining);
                        return Flux.just(remaining);
                    }
                    return Flux.empty();
                }));
        });
    }
    
    /**
     * 从 JSON 消息中提取纯文本内容
     * 如果是 AiResponseMessage，提取 data 字段
     * 如果是其他消息类型（ToolRequest等），返回 null
     */
    private static String extractTextFromJson(String jsonOrText) {
        if (jsonOrText == null || jsonOrText.trim().isEmpty()) {
            return null;
        }
        
        // 尝试解析 JSON
        try {
            if (jsonOrText.trim().startsWith("{")) {
                JSONObject json = JSONUtil.parseObj(jsonOrText);
                
                // 检查消息类型
                String type = json.getStr("type");
                if ("AI_RESPONSE".equals(type)) {
                    // ✅ 提取 data 字段（AiResponseMessage 的字段名）
                    String data = json.getStr("data");
                    return isValidTtsText(data) ? data : null;
                } else {
                    // ToolRequest、ToolExecuted 等消息，不发送 TTS
                    log.debug("跳过非文本消息: type={}", type);
                    return null;
                }
            } else {
                // 纯文本（兼容旧格式）
                return isValidTtsText(jsonOrText) ? jsonOrText : null;
            }
        } catch (Exception e) {
            // JSON 解析失败，当作纯文本处理
            return isValidTtsText(jsonOrText) ? jsonOrText : null;
        }
    }
    
    /**
     * 验证文本是否适合 TTS
     * - 非空
     * - 非纯标点
     * - 非纯空格/换行
     */
    private static boolean isValidTtsText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        
        // 移除所有空白字符和常见标点
        String cleaned = text.replaceAll("[\\s\\p{Punct}]+", "");
        
        // 至少要有1个有效字符（汉字、字母、数字）
        return !cleaned.isEmpty();
    }
    
    /**
     * 计算字符数（中文算1个字，英文单词算1个字）
     */
    private static int getCharCount(String text) {
        if (text == null) return 0;
        
        // 简单策略：中文字符算1个，英文字母连续算1个单词
        int count = 0;
        boolean inEnglishWord = false;
        
        for (char c : text.toCharArray()) {
            if (isChinese(c)) {
                count++;
                inEnglishWord = false;
            } else if (Character.isLetterOrDigit(c)) {
                if (!inEnglishWord) {
                    count++;
                    inEnglishWord = true;
                }
            } else {
                inEnglishWord = false;
                // 标点符号不单独计数
            }
        }
        
        return count;
    }
    
    /**
     * 判断是否为中文字符
     */
    private static boolean isChinese(char c) {
        return c >= 0x4E00 && c <= 0x9FFF;
    }
    
    /**
     * 截断字符串用于日志
     */
    private static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }
}
