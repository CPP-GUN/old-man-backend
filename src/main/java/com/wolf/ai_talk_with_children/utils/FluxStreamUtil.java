package com.wolf.ai_talk_with_children.utils;

import cn.hutool.json.JSONUtil;

import com.wolf.ai_talk_with_children.ai.message.AiResponseMessage;
import com.wolf.ai_talk_with_children.ai.message.ToolExecutedMessage;
import com.wolf.ai_talk_with_children.ai.message.ToolRequestMessage;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Flux 流式输出工具类
 * 统一管理所有的 Flux 流式输出方法
 */
@Slf4j
public class FluxStreamUtil {

    /**
     * 格式化 SSE 事件
     *
     * @param eventType 事件类型
     * @param data      数据对象
     * @return 格式化后的 SSE 事件字符串
     */
    public static String formatSseEvent(String eventType, Object data) {
        try {
            String jsonData = JSONUtil.toJsonStr(data);
            return "event: " + eventType + "\ndata: " + jsonData + "\n\n";
        } catch (Exception e) {
            log.error("格式化SSE事件失败：{}", e.getMessage(), e);
            return "event: error\ndata: {\"error\":\"格式化失败\"}\n\n";
        }
    }

    /**
     * 使用虚拟线程创建 Flux 流
     *
     * @param task 要执行的任务
     * @return Flux<String> 流式响应
     */
    public static Flux<String> createFluxWithVirtualThread(Consumer<FluxSink<String>> task) {
        return Flux.create(sink -> {
            Thread.startVirtualThread(() -> {
                try {
                    task.accept(sink);
                    if (!sink.isCancelled()) {
                        sink.complete();
                    }
                } catch (Exception e) {
                    log.error("虚拟线程执行失败：{}", e.getMessage(), e);
                    if (!sink.isCancelled()) {
                        sink.error(e);
                    }
                }
            });
        });
    }

    /**
     * 发送工作流开始事件
     *
     * @param sink           Flux Sink
     * @param originalPrompt 原始提示词
     */
    public static void sendWorkflowStartEvent(FluxSink<String> sink, String originalPrompt) {
        sink.next(formatSseEvent("workflow_start", Map.of(
                "message", "开始执行代码生成工作流",
                "originalPrompt", originalPrompt
        )));
    }

    /**
     * 发送步骤完成事件
     *
     * @param sink        Flux Sink
     * @param stepNumber  步骤编号
     * @param currentStep 当前步骤名称
     */
    public static void sendStepCompletedEvent(FluxSink<String> sink, int stepNumber, String currentStep) {
        sink.next(formatSseEvent("step_completed", Map.of(
                "stepNumber", stepNumber,
                "currentStep", currentStep
        )));
    }

    /**
     * 发送工作流完成事件
     *
     * @param sink Flux Sink
     */
    public static void sendWorkflowCompletedEvent(FluxSink<String> sink) {
        sink.next(formatSseEvent("workflow_completed", Map.of(
                "message", "代码生成工作流执行完成！"
        )));
    }

    /**
     * 发送工作流错误事件
     *
     * @param sink  Flux Sink
     * @param error 错误对象
     */
    public static void sendWorkflowErrorEvent(FluxSink<String> sink, Throwable error) {
        sink.next(formatSseEvent("workflow_error", Map.of(
                "error", error.getMessage(),
                "message", "代码生成工作流执行失败"
        )));
    }

    /**
     * 发送自定义事件
     *
     * @param sink      Flux Sink
     * @param eventType 事件类型
     * @param data      事件数据
     */
    public static void sendCustomEvent(FluxSink<String> sink, String eventType, Object data) {
        sink.next(formatSseEvent(eventType, data));
    }


    /**
     * 将字符串按指定分隔符分割并转换为 Flux 流
     *
     * @param str       输入字符串
     * @param delimiter 分隔符
     * @return Flux<String> 字符串流
     */
    public static Flux<String> stringToFluxByDelimiter(String str, String delimiter) {
        if (str == null || str.isEmpty()) {
            return Flux.empty();
        }
        if (delimiter == null || delimiter.isEmpty()) {
            return Flux.just(str);
        }
        return Flux.fromArray(str.split(delimiter));
    }

    /**
     * 将字符串按单词分割转换为 Flux 流
     *
     * @param str 输入字符串
     * @return Flux<String> 单词流
     */
    public static Flux<String> stringToWordFlux(String str) {
        if (str == null || str.isEmpty()) {
            return Flux.empty();
        }
        return Flux.fromArray(str.trim().split("\\s+"));
    }

    /**
     * 将字符串作为单个元素转换为 Flux 流
     *
     * @param str 输入字符串
     * @return Flux<String> 包含单个字符串的流
     */
    public static Flux<String> stringToSingleFlux(String str) {
        if (str == null) {
            return Flux.empty();
        }
        return Flux.just(str);
    }

    /**
     * 将字符串列表转换为 Flux 流
     *
     * @param strings 字符串列表
     * @return Flux<String> 字符串流
     */
    public static Flux<String> listToFlux(List<String> strings) {
        if (strings == null || strings.isEmpty()) {
            return Flux.empty();
        }
        return Flux.fromIterable(strings);
    }
    /**
     * 将字符串按字符转换为 Flux 流
     *
     * @param str 输入字符串
     * @return Flux<Character> 字符流
     */
    public static Flux<Character> stringToCharFlux(String str) {
        if (str == null || str.isEmpty()) {
            return Flux.empty();
        }
        return Flux.fromStream(str.chars().mapToObj(c -> (char) c));
    }
    /**
     * 将字符串按字符转换为 String Flux 流
     *
     * @param str 输入字符串
     * @return Flux<Character> 字符流
     */
    public static Flux<String> stringToStringFlux(String str) {
        if (str == null || str.isEmpty()) {
            return Flux.empty();
        }
        return Flux.fromStream(str.chars().mapToObj(c -> String.valueOf((char) c)));
    }
    /**
     * 将 Flux<String> 转换为 ServerSentEvent 格式的 Flux 流
     *
     * @param stringFlux 原始字符串 Flux 流
     * @return 包装成 ServerSentEvent 格式的 Flux 流
     */
    public static <T>Flux<ServerSentEvent<String>> convertToSseFlux(Flux<String> stringFlux, T data) {
        return stringFlux
                .map(chunk -> {
                    // 将内容包装成JSON对象
                    Map<String, String> wrapper = Map.of("d", chunk);
                    String jsonData = JSONUtil.toJsonStr(wrapper);
                    return ServerSentEvent.<String>builder()
                            .data(jsonData)
                            .build();
                }).concatWith(Mono.just(
                        // 发送结束事件
                        ServerSentEvent.<String>builder()
                                .event("done")
                                .data(data.toString())
                                .build()
                ));
    }
    public static Flux<ServerSentEvent<String>> convertFluxToSseFlux(Flux<String> stringFlux) {
        return convertToSseFlux(stringFlux,"");
    }


    public static Flux<ServerSentEvent<String>> convertStrToSseFlux(String str){
        return convertToSseFlux(stringToStringFlux(str),"");
    }
    @SneakyThrows
    public static <T>Flux<ServerSentEvent<String>> convertStrToSseFluxWithData(String str, T data){
//        Thread.sleep(10);
        return convertToSseFlux(stringToStringFlux(str),data);
    }
    /**
     * 将 TokenStream 转换为 Flux<String>，并传递工具调用信息
     *
     * @param tokenStream TokenStream 对象
     * @return Flux<String> 流式响应
     */
    public static Flux<String> processTokenStream(TokenStream tokenStream) {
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

