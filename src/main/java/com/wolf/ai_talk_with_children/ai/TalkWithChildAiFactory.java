package com.wolf.ai_talk_with_children.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.wolf.ai_talk_with_children.ai.memory.MemoryFactory;
import com.wolf.ai_talk_with_children.ai.tool.ChatTools;
import com.wolf.ai_talk_with_children.ai.tool.ReminderTaskTools;
import com.wolf.ai_talk_with_children.ai.tool.SongTools;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;

@Slf4j
@Configuration
public class TalkWithChildAiFactory {
    @Resource
    private MemoryFactory memoryFactory;

    @Resource(name = "openAiChatModel")
    private  ChatModel chatModel;
    @Resource
    private StreamingChatModel streamingChatModel;
    @Resource
    private ReminderTaskTools reminderTaskTools;
    @Resource
    private ChatTools chatTools;
    @Resource
    private SongTools songTools;




    /**
     * AI 服务实例缓存
     * 缓存策略：
     * - 最大缓存 1000 个实例
     * - 写入后 30 分钟过期
     * - 访问后 10 分钟过期
     */
    private final Cache<String, TalkWithChildAiService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(Duration.ofMinutes(30))
            .expireAfterAccess(Duration.ofMinutes(10))
            .removalListener((key, value, cause) -> {
                log.info("Removed service with key: {}, cause: {}", key, cause);
            })
            .build();

//    public ExecuteUserTaskService createExecuteUserTaskService() {
//        //动态获得多例的路由ChatModel，支持并发
////        ChatModel chatModel = SpringContextUtil.getBean("routingChatModelPrototype", ChatModel.class);
//                .streamingChatModel(streamingChatModel)
//                .tools(toolManager.getAllTools())
//                .build();
//    }



    /**
     * 创建新的 AI 服务实例
     */
    private TalkWithChildAiService createTalkWithChildAiService(long userId) {
// 根据 appId 构建独立的对话记忆

        MessageWindowChatMemory chatMemory = memoryFactory.initMemory();
        log.info("ChatMemory 创建完成: {}", chatMemory != null ? "成功" : "失败");

        TalkWithChildAiService aiService = AiServices.builder(TalkWithChildAiService.class)
                .streamingChatModel(streamingChatModel)
                /*.chatMemoryProvider(memoryId -> {
                    return chatMemory;
                })*/
                .tools(reminderTaskTools, chatTools,songTools)
//                .tools(toolManager.getAllTools())
//                        .maxSequentialToolsInvocations(20)//最多调用20次工具
//                        .outputGuardrails(new RetryOutputGuardrail())
//                        .inputGuardrails(new PromptSafetyInputGuardrail())//语言模型输入的提示语安全检测，护轨，
                // 只给某个方法护轨：
                .hallucinatedToolNameStrategy(toolExecutionRequest -> ToolExecutionResultMessage.from(
                        toolExecutionRequest, "Error: there is no tool called " + toolExecutionRequest.name()
                ))
                .build();
        return aiService;
    }

    /**
     * 根据 appId 和代码生成类型获取服务（带缓存）
     */
    public TalkWithChildAiService getAiCodeGeneratorService(long appId) {
        String cacheKey = buildCacheKey(appId);
        return serviceCache.get(cacheKey, key -> createTalkWithChildAiService(appId));
    }

    /**
     * 构建缓存键
     */
    private String buildCacheKey(long appId) {
        return appId + "";
    }
}
