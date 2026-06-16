package com.wolf.ai_talk_with_children.core;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.wolf.ai_talk_with_children.ai.TalkWithChildAiFactory;
import com.wolf.ai_talk_with_children.ai.TalkWithChildAiService;
import com.wolf.ai_talk_with_children.ai.message.AiResponseMessage;
import com.wolf.ai_talk_with_children.ai.message.ToolExecutedMessage;
import com.wolf.ai_talk_with_children.ai.message.ToolRequestMessage;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioStreamMessage;
import com.wolf.ai_talk_with_children.core.handler.AudioToStrHandler;
import com.wolf.ai_talk_with_children.core.handler.StrToAudioHandler;
import com.wolf.ai_talk_with_children.exception.BusinessException;
import com.wolf.ai_talk_with_children.exception.ErrorCode;
import com.wolf.ai_talk_with_children.utils.ThreadLocalUtil;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 和小孩聊天的直接接口
 */
@Service
public class TalkWithChildFacade {
    @Resource
    private TalkWithChildAiFactory talkWithChildAiFactory;
    @Resource
    private AudioToStrHandler audioToStrHandler;
    @Resource
    private StrToAudioHandler strToAudioHandler;
    /**
     * 统一门面类流式方法（文本交流）
     */
    public Flux<String> chatWithChildByStr(String childPrompt) {
        if (StrUtil.isBlank(childPrompt)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请说话试试");
        }
        //todo获得用户
        Long userId = 1L;
        TalkWithChildAiService talkWithChildAiService = talkWithChildAiFactory.getAiCodeGeneratorService(userId);
        // 识别小孩情绪可以在这里异步扩展
        //ai聊天
        Flux<String> fluxStr = talkWithChildAiService.chatWithChildFlux(childPrompt);
        return fluxStr;
    }

    /**
     * 统一门面类流式方法（流式输入音频，流式输出音频）
     *
//     * @param childId         小孩ID，用于做记忆/画像等
     * @param inputAudioFlux  来自嵌入式设备的音频流（不断推送 AudioChunk）
     * @return Flux<AudioStreamMessage> 服务器返回的流事件（识别文字、AI 文本、TTS 音频帧等）
     */
//    public Flux<AudioStreamMessage> chatWithChildByAudio(
//            Flux<AudioChunk> inputAudioFlux
//    ) {
//        // 伪代码，大致结构：
//        // 1. inputAudioFlux -> 调 ASR -> Flux<String> 用户文本
//        Flux<String> userText =audioToStrHandler.handle2Flux(inputAudioFlux);
//        // 2. 用户文本 -> 调用现有 chatWithChildByStr(...) -> Flux<String> AI 文本（或者先合并成完整一句）
//        Flux<String> stringFlux = chatWithChildByStr(userText);
//        // 3. AI 文本 -> 调 TTS -> Flux<byte[]> AI_AUDIO
//        Flux<byte[]> flux = strToAudioHandler.handle2Flux(stringFlux);
//        // 4. 把上述不同阶段组合成 Flux<AudioStreamMessage> 返回
//
//        return null;
//    }
    public Flux<AudioStreamMessage> chatWithChildByAudio(Flux<AudioChunk> inputAudioFlux) {
        // 1. ASR: 音频流 → 用户文本流（每句一个 String）
        Flux<String> userTextFlux = audioToStrHandler.handle2Flux(inputAudioFlux);

        // 2. 对每句用户输入，进行一轮完整对话（ASR → LLM → TTS）
        return userTextFlux.concatMap(userText -> {
            // 2.1 发送用户文本（可选：回显给设备）
            Mono<AudioStreamMessage> userTextMsg = Mono.just(
                    AudioStreamMessage.builder()
                            .type(AudioStreamMessage.Type.USER_TEXT)
                            .text(userText)
                            .build()
            );

            // 2.2 调用 AI 对话（返回 AI 的文本流）
            Flux<String> aiTextFlux = chatWithChildByStr(userText); // 注意：这个方法应返回 Flux<String>

            // 2.3 将 AI 文本流转为音频消息流
            Flux<AudioStreamMessage> aiAudioMsgFlux = aiTextFlux.concatMap(aiSentence -> {
                Mono<AudioStreamMessage> aiTextMsg = Mono.just(
                        AudioStreamMessage.builder()
                                .type(AudioStreamMessage.Type.AI_TEXT)
                                .text(aiSentence)
                                .build()
                    );
                // 每个 AI 句子转 TTS 音频流
                Flux<byte[]> audioChunkFlux = strToAudioHandler.handle2Flux(Flux.just(aiSentence));

                // 包装为 AI_AUDIO 消息
                Flux<AudioStreamMessage> audioMessages = audioChunkFlux.map(chunk ->
                        AudioStreamMessage.builder()
                                .type(AudioStreamMessage.Type.AI_AUDIO)
                                .audioData(chunk)
                                .text(aiSentence) // 可选：用于调试
                                .build()
                );

                // 【可选】在每句 AI 音频结束后加控制消息
                Mono<AudioStreamMessage> endMarker = Mono.just(
                        AudioStreamMessage.builder()
                                .type(AudioStreamMessage.Type.CONTROL)
                                .controlCode("END_OF_AI_SENTENCE")
                                .text(aiSentence)
                                .build()
                );
                endMarker.concatWith(aiTextMsg);

                return audioMessages.concatWith(endMarker);
            });

            // 2.4 合并：先发 USER_TEXT，再发 AI 音频流
            return userTextMsg.concatWith(aiAudioMsgFlux);
        });
    }



    /**
     * 将 TokenStream 转换为 Flux<String>，并传递工具调用信息
     *
     * @param tokenStream TokenStream 对象
     * @return Flux<String> 流式响应
     */
    public Flux<String> processTokenStream(TokenStream tokenStream) {
        return Flux.create(sink -> {
            tokenStream.onPartialResponse((String partialResponse) -> {
                        AiResponseMessage aiResponseMessage = new AiResponseMessage(partialResponse);
                        sink.next(JSONUtil.toJsonStr(aiResponseMessage));
                    })
                    .onPartialToolExecutionRequest((index, toolExecutionRequest) -> {
                        ToolRequestMessage toolRequestMessage = new ToolRequestMessage(toolExecutionRequest);
                        sink.next(JSONUtil.toJsonStr(toolRequestMessage));
                    })
                    .onToolExecuted((ToolExecution toolExecution) -> {
                        ToolExecutedMessage toolExecutedMessage = new ToolExecutedMessage(toolExecution);
                        sink.next(JSONUtil.toJsonStr(toolExecutedMessage));
                    })
                    .onCompleteResponse((ChatResponse response) -> {
//                        String vueProjectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
//                        vueProjectBuilder.buildProject(vueProjectPath);
                        sink.complete();
                    })
                    .onError((Throwable error) -> {
                        error.printStackTrace();
                        sink.error(error);
                    })
                    .start();

        });
    }
}
