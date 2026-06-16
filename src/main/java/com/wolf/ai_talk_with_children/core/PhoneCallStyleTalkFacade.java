package com.wolf.ai_talk_with_children.core;

import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioStreamMessage;
import com.wolf.ai_talk_with_children.core.handler.AudioToStrHandler;
import com.wolf.ai_talk_with_children.core.handler.StrToAudioHandler;
import com.wolf.ai_talk_with_children.core.util.StreamingTextBatcher;
import com.wolf.ai_talk_with_children.pojo.enums.ChatHistoryMessageTypeEnum;
import com.wolf.ai_talk_with_children.service.ChatHistoryService;
import com.wolf.ai_talk_with_children.utils.ThreadLocalUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 电话式全双工对话门面（支持用户随时打断 AI）
 * 
 * 特性：
 * 1. 检测到用户说话 → 立即停止 AI 音频播放
 * 2. 保持连接不断开，持续监听用户输入
 * 3. AI 回复可被打断，打断后清空队列
 */
@Slf4j
@Service
public class PhoneCallStyleTalkFacade {
    
    @Resource
    private TalkWithChildFacade talkWithChildFacade;
    
    @Resource
    private AudioToStrHandler audioToStrHandler;
    
    @Resource
    private StrToAudioHandler strToAudioHandler;

    @Resource
    private ChatHistoryService chatHistoryService;
    
    /**
     * 全双工对话入口
     * 
     * @param inputAudioFlux（用户可随时说话）
     * @return 输出流（USER_TEXT / AI_AUDIO / CONTROL）
     */
    public Flux<AudioStreamMessage> chatWithInterruption(Flux<AudioChunk> inputAudioFlux) {

        // 创建输出流的 Sink（支持动态推送）
        Sinks.Many<AudioStreamMessage> outputSink = Sinks.many().multicast().onBackpressureBuffer();
        
        // AI 是否正在说话的标志
        AtomicBoolean aiIsSpeaking = new AtomicBoolean(false);
        
        // 当前 AI 回复流的取消器
        AtomicBoolean shouldCancelAiReply = new AtomicBoolean(false);
        
        // 1. 监听用户音频输入 → 转文本
        Flux<String> userTextFlux = audioToStrHandler.handle2Flux(inputAudioFlux);
        
        // 2. 处理用户每一句话
        userTextFlux
            .publishOn(Schedulers.boundedElastic())
            .subscribe(
                userText -> {
                    log.info("👤 用户说: {}", userText);
                    
                    /*// ✅ 关键：检测到用户说话，立即打断 AI
                    if (aiIsSpeaking.get()) {
                        log.warn("⚠️ 用户打断 AI，停止当前回复");
                        shouldCancelAiReply.set(true);
                        aiIsSpeaking.set(false);
                    }*/
                    
                    // 发送用户文本消息
                    outputSink.tryEmitNext(AudioStreamMessage.builder()
                            .type(AudioStreamMessage.Type.USER_TEXT)
                            .text(userText)
                            .build());
                    
                    // 重置打断标志
                    shouldCancelAiReply.set(false);
                    aiIsSpeaking.set(true);

                    // 5. todo在调用 AI 前，先保存用户消息到数据库中
                    Long familyId = 1L;
                    Long loginUser = 1L;
                    chatHistoryService.addChatHistory(familyId, userText, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser);


                    // 3. 调用 AI 回复（流式）
                    StringBuilder chatHistoryStringBuilder = new StringBuilder();
                    Flux<String> aiTextFlux = talkWithChildFacade.chatWithChildByStr(userText);
                    aiTextFlux
//                            .filter(StrUtil::isNotEmpty) // 过滤空字串
                            .doOnComplete(() -> {
                        // 流式响应完成后，添加 AI 消息到对话历史
                        String aiResponse = chatHistoryStringBuilder.toString();
                        chatHistoryService.addChatHistory(familyId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser);
                    });
//                     4. 按字数分批：首批10字，后续25字（✅ 新增）
                    Flux<String> batchedTextFlux = StreamingTextBatcher.batchByCharCount(aiTextFlux);
                    
                    // 5. 将分批后的文本转为音频流（带打断检测）
                    batchedTextFlux
                        .takeWhile(text -> !shouldCancelAiReply.get()) // ✅ 支持打断
                        .concatMap(textBatch -> {
                            // 先发送 AI_TEXT 消息（可选，用于调试/字幕显示）
                            Flux<AudioStreamMessage> textMessage = Flux.just(
                                AudioStreamMessage.builder()
                                    .type(AudioStreamMessage.Type.AI_TEXT)
                                    .text(textBatch)
                                    .build()
                            );
                            
                            // 转 TTS
                            Flux<byte[]> audioFlux = strToAudioHandler.handle2Flux(Flux.just(textBatch));
                            
                            // 转为 AI_AUDIO 消息
                            Flux<AudioStreamMessage> audioMessages = audioFlux
                                .takeWhile(chunk -> !shouldCancelAiReply.get()) // ✅ 每个音频块都检查
                                .map(chunk -> AudioStreamMessage.builder()
                                        .type(AudioStreamMessage.Type.AI_AUDIO)
                                        .audioData(chunk)
                                        .text(textBatch)
                                        .build());
                            
                            // 合并文本消息和音频消息
                            return textMessage.concatWith(audioMessages);
                        })
                        .doOnComplete(() -> {
                            aiIsSpeaking.set(false);
//                            log.info("🤖 AI 回复完成");
                            
                            // 发送句子结束标记
                            outputSink.tryEmitNext(AudioStreamMessage.builder()
                                    .type(AudioStreamMessage.Type.CONTROL)
                                    .controlCode("AI_FINISHED")
                                    .build());
                        })
                        .doOnError(error -> {
                            aiIsSpeaking.set(false);
                            log.error("AI 回复异常", error);
                        })
                        .subscribe(
                            msg -> outputSink.tryEmitNext(msg),
                            error -> outputSink.tryEmitError(error)
                        );
                },
                error -> {
                    log.error("用户音频流异常", error);
                    outputSink.tryEmitNext(AudioStreamMessage.builder()
                            .type(AudioStreamMessage.Type.CONTROL)
                            .controlCode("USER_AUDIO_STREAM_ERROR")
                            .build());
                },
                () -> {
                    log.info("用户音频流结束");
                    outputSink.tryEmitComplete();
                }
            );
        
        return outputSink.asFlux();
    }
}
