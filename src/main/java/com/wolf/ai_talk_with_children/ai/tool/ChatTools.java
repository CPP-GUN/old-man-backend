package com.wolf.ai_talk_with_children.ai.tool;

import com.alibaba.fastjson.JSON;
import com.wolf.ai_talk_with_children.pojo.entity.ChatDialogue;
import com.wolf.ai_talk_with_children.service.ChatService;
import com.wolf.ai_talk_with_children.websocket.ClientWebSocketHandler;
import com.wolf.ai_talk_with_children.websocket.ClientWebSocketInfo;
import com.wolf.ai_talk_with_children.websocket.OfflineMessageService;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatTools {

    private final ChatService chatService;
    private final OfflineMessageService offlineMessageService;


    @Tool("解析老人想给子女的留言，发给子女")
    public Long chatToChildren(
            @P("留言信息") String messageContent
    ) {
        Long userId = 1L;

        ChatDialogue chatDialogue = ChatDialogue.builder()
            .userId(userId)
            .senderType(ChatDialogue.SenderType.ELDERLY)
            .messageType(ChatDialogue.MessageType.TEXT)
            .messageContent(messageContent)
            .build();
        chatService.save(chatDialogue);

        ClientWebSocketInfo wsInfo = new ClientWebSocketInfo(chatDialogue.getId(), 2, messageContent);

        // 如果用户当前不在线，则先写入离线消息
        if (!ClientWebSocketHandler.isUserOnline(userId)) {
            offlineMessageService.addOfflineMessage(userId, wsInfo);
        }

        // 如果在线，则通过 WebSocket 直接发送一条实时消息
        ClientWebSocketHandler.sendToUser(userId, JSON.toJSONString(wsInfo));

        return chatDialogue.getId();

    }
}
