package com.wolf.ai_talk_with_children.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 用户重连时一次性下发的离线消息载体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfflineMessagesPayload implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息类型标识，前端可根据 type 做区分。
     */
    @Builder.Default
    private String type = "offline_messages";

    /**
     * 该用户的离线消息列表
     */
    private List<ClientWebSocketInfo> messages;
}
