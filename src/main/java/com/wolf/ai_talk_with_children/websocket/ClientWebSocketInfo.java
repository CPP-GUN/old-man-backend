package com.wolf.ai_talk_with_children.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClientWebSocketInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    //消息的id
    private Long id;

    /**
     * 1是摔倒，2是留言
     * */
    private Integer msgType;

    private String msg;
}
