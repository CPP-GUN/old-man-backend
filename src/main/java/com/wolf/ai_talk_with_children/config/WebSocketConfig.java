package com.wolf.ai_talk_with_children.config;

import com.wolf.ai_talk_with_children.websocket.ClientWebSocketHandler;
import com.wolf.ai_talk_with_children.websocket.ClientWebSocketHandshakeInterceptor;
import com.wolf.ai_talk_with_children.websocket.EmbeddedDeviceHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;



@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final EmbeddedDeviceHandler embeddedDeviceHandler;
    private final ClientWebSocketHandler clientWebSocketHandler;
    private final ClientWebSocketHandshakeInterceptor clientWebSocketHandshakeInterceptor;

    public WebSocketConfig(EmbeddedDeviceHandler embeddedDeviceHandler,
                           ClientWebSocketHandler clientWebSocketHandler,
                           ClientWebSocketHandshakeInterceptor clientWebSocketHandshakeInterceptor) {
        this.embeddedDeviceHandler = embeddedDeviceHandler;
        this.clientWebSocketHandler = clientWebSocketHandler;
        this.clientWebSocketHandshakeInterceptor = clientWebSocketHandshakeInterceptor;
    }


    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 允许所有来源（生产环境应限制 origin）
        registry.addHandler(embeddedDeviceHandler, "/ws")
                .setAllowedOrigins("*");

        // 客户端 WebSocket 通道
        registry.addHandler(clientWebSocketHandler, "/clientWs")
                .addInterceptors(clientWebSocketHandshakeInterceptor)
                .setAllowedOrigins("*");

    }

    /**
     * WebSocket 容器参数（影响底层分片/缓冲/超时）。
     *
     * 说明：心跳与超时踢线我们在 Handler 里做了业务侧控制；这里主要是避免云上默认 buffer/timeout 太小导致误断。
     */
    @Bean
    public ServletServerContainerFactoryBean webSocketContainer(
            @Value("${ws.server.max-text-message-bytes:65536}") int maxTextMessageBytes,
            @Value("${ws.server.max-binary-message-bytes:2097152}") int maxBinaryMessageBytes,
            @Value("${ws.server.max-session-idle-timeout-ms:0}") long maxSessionIdleTimeoutMs,
            @Value("${ws.server.async-send-timeout-ms:30000}") long asyncSendTimeoutMs
    ) {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(maxTextMessageBytes);
        container.setMaxBinaryMessageBufferSize(maxBinaryMessageBytes);
        container.setMaxSessionIdleTimeout(maxSessionIdleTimeoutMs);
        container.setAsyncSendTimeout(asyncSendTimeoutMs);
        return container;
    }
}

