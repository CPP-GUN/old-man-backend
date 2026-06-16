package com.wolf.ai_talk_with_children.websocket;

import com.alibaba.fastjson.JSON;
import com.wolf.ai_talk_with_children.ai.tool.SongTools;
import com.wolf.ai_talk_with_children.core.PhoneCallStyleTalkFacade;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioStreamMessage;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.io.EOFException;
import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentHashMap;


@Component
@Slf4j
public class EmbeddedDeviceHandler extends TextWebSocketHandler {
    @Resource
    private PhoneCallStyleTalkFacade facade;

    @Resource
    private SongTools songTools;

    // 存储连接的设备（key: sessionId, value: WebSocketSession）
    private static final ConcurrentHashMap<String, WebSocketSession> clients = new ConcurrentHashMap<>();

    // 记录每个设备最近一次收到消息/心跳的时间戳（用于 NAT 保活、半开连接探测）
    private static final ConcurrentHashMap<String, Long> lastSeenAt = new ConcurrentHashMap<>();

    // 每个设备会话一个发送锁：保证同一 WebSocketSession 上的 sendMessage 串行化，避免 BINARY_PARTIAL_WRITING
    private static final ConcurrentHashMap<String, Object> sessionSendLocks = new ConcurrentHashMap<>();

    // 每个连接对应一个音频流 Sink，模拟本地麦克风的 Flux<AudioChunk>
    private static final ConcurrentHashMap<String, Sinks.Many<AudioChunk>> audioSinks = new ConcurrentHashMap<>();

    // 记录每个设备最后一次收到 PONG 的时间戳（如果设备协议栈支持自动 pong）
    private static final ConcurrentHashMap<String, Long> lastPongAt = new ConcurrentHashMap<>();

    // 存储每个会话最近一次收到二进制音频帧的时间（用于“空闲自动断句”，避免 ASR IDLE_TIMEOUT）
    private static final ConcurrentHashMap<String, Long> lastAudioFrameAt = new ConcurrentHashMap<>();


    // 标记当前会话是否处于“正在说话/本句进行中”（收到音频帧即视为进行中，遇到 endOfUtterance 结束）
    private static final ConcurrentHashMap<String, Boolean> utteranceInProgress = new ConcurrentHashMap<>();

    // 休眠信号是否已下发（避免空闲期间重复发）
    private static final ConcurrentHashMap<String, Boolean> sleepSignalSent = new ConcurrentHashMap<>();

    // 存储每个会话的下一个音频块的 endOfUtterance 标志（用于 test.py 协议）
    private static final ConcurrentHashMap<String, Boolean> nextChunkEndOfUtterance = new ConcurrentHashMap<>();

    /**
     * 设备端“空闲自动断句”阈值：超过该毫秒数未收到音频帧，则自动补发一个 endOfUtterance=true 的空 chunk，
     * 触发 ASR stop，避免阿里云 NLS 的 Gateway:IDLE_TIMEOUT (40000004)。
     */
    @Value("${ws.device.audio.idle-end-ms:3000}")
    private long deviceAudioIdleEndMs;

    /**
     * 设备端休眠阈值：连续这么久未收到任何“二进制音频帧”，则下发一条休眠信号（JSON）。
     */
    @Value("${ws.device.audio.sleep-idle-ms:60000}")
    private long deviceSleepIdleMs;

    /**
     * 设备 WebSocket 心跳：服务端主动发送 Ping 的间隔。
     */
    @Value("${ws.device.heartbeat.ping-interval-ms:20000}")
    private long devicePingIntervalMs;

    /**
     * 设备 WebSocket 心跳：超过该时间未收到任何消息/Pong，则踢线。
     */
    @Value("${ws.device.heartbeat.timeout-ms:65000}")
    private long deviceHeartbeatTimeoutMs;



    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {

        String clientId = session.getId();
        String remoteAddr = session.getRemoteAddress() != null ? session.getRemoteAddress().toString() : "unknown";
        long now = System.currentTimeMillis();

        log.info("🔌 设备接入: {} ({})", clientId, remoteAddr);
        clients.put(clientId, session);
        lastSeenAt.put(clientId, now);
        lastPongAt.put(clientId, now);
        sessionSendLocks.put(clientId, new Object());



        // ✅ 关键：在连接建立时创建一个持久的 Sink
        Sinks.Many<AudioChunk> sink = Sinks.many().unicast().onBackpressureBuffer();
        audioSinks.put(clientId, sink);

        // 初始化“空闲自动断句 / 休眠”状态
        lastAudioFrameAt.put(clientId, now);

        utteranceInProgress.put(clientId, false);
        sleepSignalSent.put(clientId, false);


        // ✅ 将该连接的音频流交给统一的对话门面处理（只调用一次！）
        Flux<AudioStreamMessage> responseFlux = facade.chatWithInterruption(sink.asFlux());

        // 把 AI 的音频回复通过 WebSocket 回给设备：先发 JSON 元数据，再发紧随其后的 16bit PCM 二进制音频
        responseFlux.subscribe(
                msg -> {
                    switch (msg.getType()) {
                        case AI_AUDIO:
                            byte[] audioBytes = msg.getAudioData();
                            if (audioBytes != null && audioBytes.length > 0) {
                                try {
                                    if (session.isOpen()) {
                                        // 1) 发送 JSON 元数据
                                        DeviceAiChunkMeta meta = DeviceAiChunkMeta.builder()
                                                .type(1) // 1 = 大模型生成的 TTS 音频
                                                .text(msg.getText())
                                                .audioLength(audioBytes.length)
                                                .build();

                                        // 重要：同一 session 上必须串行写，且 JSON + Binary 这两个帧也要保持原子顺序
                                        synchronized (getSendLock(session.getId())) {
                                            if (session.isOpen()) {
                                                session.sendMessage(new TextMessage(JSON.toJSONString(meta)));
                                                // 2) 紧接着发送二进制音频帧
                                                session.sendMessage(new BinaryMessage(audioBytes));
                                            }
                                        }
                                    }
                                } catch (IOException e) {
                                    if (isConnectionReset(e)) {
                                        log.info("📴 发送音频失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                                        cleanupSession(clientId);
                                    } else {
                                        log.error("发送音频 JSON+二进制数据失败: {}", e.getMessage(), e);
                                    }
                                }
                            }
                            break;
                        case USER_TEXT:
                            log.info("✅ ASR 识别结果: {}", msg.getText());
                            break;
                        case AI_TEXT:
                            log.info("🤖 AI 文本回复: {}", msg.getText());
                            break;
                        case CONTROL:
                            log.info("📡 控制消息: {}", msg.getControlCode());
                            break;
                    }
                },
                error -> log.error("❌ 处理音频流时发生错误", error),
                () -> log.info("✅ 音频流处理完成")
        );
    }

    /*@Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        int opcode = -1;
        String type = "UNKNOWN";

        if (message instanceof TextMessage) {
            opcode = 1; // TEXT
            type = "TEXT";
        } else if (message instanceof BinaryMessage) {
            opcode = 2; // BINARY
            type = "BINARY";
        } else if (message instanceof PingMessage) {
            opcode = 9; // PING
            type = "PING";
        } else if (message instanceof PongMessage) {
            opcode = 10; // PONG
            type = "PONG";
        }

        *//*log.info("📥 收到 WebSocket 帧, sessionId={}, opcode={}, type={}", session.getId(), opcode, type);*//*

        // 继续走父类逻辑，分发到 handleTextMessage / handleBinaryMessage 等
        super.handleMessage(session, message);
    }*/

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String clientId = session.getId();
        String payload = message.getPayload();

        // 任何消息都视为“活跃”（包括应用层心跳）
        lastSeenAt.put(clientId, System.currentTimeMillis());

        // 兼容应用层心跳：设备发 ping，服务端回 pong
        if ("ping".equalsIgnoreCase(payload)) {
            if (session.isOpen()) {
                synchronized (getSendLock(session.getId())) {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage("pong"));
                    }
                }
            }
            return;
        }

        // 设备主动回的 pong，仅用于刷新心跳
        if ("pong".equalsIgnoreCase(payload)) {
            return;
        }

        CConfig config;
        try {
            config = JSON.parseObject(payload, CConfig.class);
        } catch (Exception e) {
            // 弱网/中间层/设备实现可能发非 JSON 的控制帧，避免直接异常导致断连
            log.warn("收到非 JSON 文本帧，已忽略: sessionId={}, payload={}", clientId, payload);
            return;
        }

        if ("config".equals(config.getType())) {
            log.info("⚙️ 设备配置 - 采样率: {}Hz, 声道: {}", config.getRate(), config.getChannels());
        } else if ("audio_chunk".equals(config.getType())) {
            // test.py 协议：先发送元数据，紧接着会发送二进制音频
            nextChunkEndOfUtterance.put(clientId, config.isEndOfUtterance());
            if (config.isEndOfUtterance()) {
                log.info("🔚 下一个音频块将标记为 endOfUtterance=true");
            }
        } else if ("stop_song".equals(config.getType())) {
            log.info("⏹ 收到设备停止放歌指令, sessionId={}", clientId);
            if (songTools != null) {
                songTools.requestStopCurrentSong();
            } else {
                log.warn("SongTools 注入失败，无法处理停止放歌指令");
            }
        }
    }


    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        String clientId = session.getId();

        // 重要：不要直接用 ByteBuffer.array()，可能包含多余容量或无 backing array
        ByteBuffer buf = message.getPayload();
        byte[] audioData = new byte[buf.remaining()];
        buf.get(audioData);

        // ✅ 获取已存在的 Sink（而不是创建新的）
        Sinks.Many<AudioChunk> sink = audioSinks.get(clientId);
        if (sink == null) {
            log.warn("⚠️ 未找到音频 Sink，sessionId={}", clientId);
            return;
        }

        // 更新“最近收到消息/音频帧时间”，并标记本句进行中
        long now = System.currentTimeMillis();
        lastSeenAt.put(clientId, now);
        lastAudioFrameAt.put(clientId, now);

        utteranceInProgress.put(clientId, true);
        // 收到音频则认为设备处于唤醒状态，允许后续再次下发休眠信号
        sleepSignalSent.put(clientId, false);


        // 检查是否有预设的 endOfUtterance 标志（test.py 协议）
        Boolean endOfUtteranceFlag = nextChunkEndOfUtterance.remove(clientId);
        boolean isEnd = (endOfUtteranceFlag != null && endOfUtteranceFlag);

        // ✅ 只是向 Sink 发送数据（不创建新的 Flux）
        AudioChunk chunk = AudioChunk.builder()
                .data(audioData)
                .timestamp(now)
                .endOfUtterance(isEnd)
                .build();

        sink.tryEmitNext(chunk);

        if (isEnd) {
            utteranceInProgress.put(clientId, false);
            log.info("🔚 音频块已标记为 endOfUtterance=true, length={}", audioData.length);
        } else {
            log.debug("▶️ 音频块, endOfUtterance=false, length={}", audioData.length);
        }
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) throws Exception {
        String clientId = session.getId();
        long now = System.currentTimeMillis();
        lastSeenAt.put(clientId, now);
        lastPongAt.put(clientId, now);
        log.debug("收到设备 WebSocket Pong, sessionId={}", clientId);
    }


    // 注意：Spring WebSocket 默认不会把 PING 控制帧分发到应用层（不同版本行为不同）。
    // 这里保留该方法用于兼容/扩展：如确有分发，该逻辑会刷新心跳并显式回 Pong。
    protected void handlePingMessage(WebSocketSession session, PingMessage message) throws Exception {
        String clientId = session.getId();
        lastSeenAt.put(clientId, System.currentTimeMillis());

        // 兼容部分设备：如果底层未自动回 Pong，这里显式回一个
        try {
            ByteBuffer payload = message.getPayload() != null ? message.getPayload().asReadOnlyBuffer() : ByteBuffer.allocate(0);
            synchronized (getSendLock(session.getId())) {
                if (session.isOpen()) {
                    session.sendMessage(new PongMessage(payload));
                }
            }
        } catch (IllegalStateException | IOException e) {
            log.error("回复设备 WebSocket Pong 失败: {}, sessionId={}", e.getMessage(), clientId);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String clientId = session.getId();
        log.info("📴 设备断开连接: {} ({})", clientId, status);

        clients.remove(clientId);
        lastSeenAt.remove(clientId);
        lastPongAt.remove(clientId);
        nextChunkEndOfUtterance.remove(clientId);
        lastAudioFrameAt.remove(clientId);

        utteranceInProgress.remove(clientId);
        sleepSignalSent.remove(clientId);
        sessionSendLocks.remove(clientId);



        // 完成 Sink 并清理
        Sinks.Many<AudioChunk> sink = audioSinks.remove(clientId);
        if (sink != null) {
            sink.tryEmitComplete();
        }
    }

    /**
     * 定时心跳检测：
     * - 定期给长时间未互动的设备发 WebSocket Ping
     * - 超时时间内仍无任何消息/Pong，则主动断开（触发设备重连），解决 NAT/半开连接。
     */
    @Scheduled(fixedDelayString = "${ws.device.heartbeat.scheduler-delay-ms:5000}")
    public void deviceHeartbeatTick() {
        long now = System.currentTimeMillis();
        clients.forEach((clientId, session) -> {
            Long last = lastSeenAt.get(clientId);

            if (session == null || !session.isOpen()) {
                cleanupSession(clientId);
                return;
            }


            // 从未记录过活跃时间，保守处理为“刚活跃”
            if (last == null) {
                lastSeenAt.put(clientId, now);
                return;
            }

            // 超时踢线
            if (now - last > deviceHeartbeatTimeoutMs) {
                log.warn("设备心跳超时，关闭连接: sessionId={}, lastSeenAt={}", clientId, last);
                try {
                    synchronized (getSendLock(session.getId())) {
                        if (session.isOpen()) {
                            session.close(CloseStatus.SESSION_NOT_RELIABLE);
                        }
                    }
                } catch (IOException e) {
                    if (isConnectionReset(e)) {
                        log.info("📴 关闭超时连接失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                    } else {
                        log.error("关闭超时设备连接异常: {}, sessionId={}", e.getMessage(), clientId, e);
                    }
                } finally {
                    cleanupSession(clientId);
                }

                return;
            }

            // 超过 ping 间隔但尚未超时 -> 主动发一个 WebSocket Ping
            if (now - last >= devicePingIntervalMs) {
                try {
                    ByteBuffer payload = ByteBuffer.allocate(Long.BYTES);
                    payload.putLong(now);
                    payload.flip();

                    synchronized (getSendLock(session.getId())) {
                        if (session.isOpen()) {
                            session.sendMessage(new PingMessage(payload));
                        }
                    }
                    log.debug("向设备发送 WebSocket Ping, sessionId={}", clientId);
                } catch (IllegalStateException | IOException e) {
                    if (isConnectionReset(e)) {
                        log.info("📴 发送 WebSocket Ping 失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                        cleanupSession(clientId);
                    } else {
                        log.error("向设备发送 WebSocket Ping 失败: {}, sessionId={}", e.getMessage(), clientId, e);
                    }
                }
            }
        });
    }

    /**
     * 定时检查设备端音频是否“长时间无帧”：
     * - 如果本句进行中（utteranceInProgress=true）
     * - 且超过阈值未收到任何二进制音频帧
     * 则自动补发一个 endOfUtterance=true 的空 chunk，触发 ASR stop，避免 Gateway:IDLE_TIMEOUT。
     */
    @Scheduled(fixedDelayString = "${ws.device.audio.idle-check-delay-ms:200}")
    public void enforceIdleEndOfUtterance() {

        long now = System.currentTimeMillis();
        audioSinks.forEach((clientId, sink) -> {
            WebSocketSession session = clients.get(clientId);
            if (session == null || !session.isOpen()) {
                return;
            }

            Long last = lastAudioFrameAt.get(clientId);
            if (last == null) {
                return;
            }

            long idleMs = now - last;

            // 1) 连续未收到音频帧达到阈值：下发“休眠”信号（仅发一次，直到再次收到音频帧）
            if (idleMs >= deviceSleepIdleMs && !Boolean.TRUE.equals(sleepSignalSent.get(clientId))) {
                DeviceAiChunkMeta sleepMeta = DeviceAiChunkMeta.builder()
                        .type(4) // 4 = 休眠
                        .text(null)
                        .audioLength(0)
                        .build();
                try {
                    synchronized (getSendLock(session.getId())) {
                        if (session.isOpen()) {
                            session.sendMessage(new TextMessage(JSON.toJSONString(sleepMeta)));
                        }
                    }
                    sleepSignalSent.put(clientId, true);
                    log.info("😴 设备 {}ms 未发送音频，已下发休眠信号, sessionId={}", idleMs, clientId);
                } catch (IllegalStateException | IOException e) {
                    if (isConnectionReset(e)) {
                        log.info("📴 下发休眠信号失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                        cleanupSession(clientId);
                    } else {
                        log.error("下发休眠信号失败: {}", e.getMessage(), e);
                    }
                }
            }

            // 2) 本句进行中 + 音频帧空闲：自动断句，避免 ASR IDLE_TIMEOUT
            if (!Boolean.TRUE.equals(utteranceInProgress.get(clientId))) {
                return;
            }

            if (idleMs < deviceAudioIdleEndMs) {
                return;
            }

            // 防止重复补发
            utteranceInProgress.put(clientId, false);

            AudioChunk endChunk = AudioChunk.builder()
                    .data(new byte[0])
                    .timestamp(now)
                    .endOfUtterance(true)
                    .build();

            sink.tryEmitNext(endChunk);
            log.info("🕒 设备音频空闲 {}ms，自动补发 endOfUtterance 以避免 ASR IDLE_TIMEOUT, sessionId={}", idleMs, clientId);
        });
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String clientId = session != null ? session.getId() : "unknown";
        String remoteAddr = (session != null && session.getRemoteAddress() != null) ? session.getRemoteAddress().toString() : "unknown";

        // Connection reset / EOF 在弱网、设备休眠、NAT 回收时非常常见：属于“对端主动断开”，不应刷 ERROR。
        if (isConnectionReset(exception)) {
            log.info("📴 设备连接被对端重置: sessionId={}, remoteAddr={}, err={}", clientId, remoteAddr, exception.getMessage());
        } else {
            log.error("🚨 设备 WebSocket 传输错误: sessionId={}, remoteAddr={}, err={}", clientId, remoteAddr, exception.getMessage(), exception);
        }

        // 这里不要强行 session.close()：对端已经 RST/半开时，Tomcat 发 close 帧也会再次抛异常。
        cleanupSession(clientId);
    }

    private static boolean isConnectionReset(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            if (cur instanceof EOFException) {
                return true;
            }
            if (cur instanceof SocketTimeoutException) {
                return true;
            }
            if (cur instanceof SocketException msgEx) {
                String msg = msgEx.getMessage();
                if (msg != null) {
                    String m = msg.toLowerCase();
                    if (m.contains("connection reset") || m.contains("connection reset by peer") || m.contains("broken pipe")) {
                        return true;
                    }
                }
            }
            cur = cur.getCause();
        }
        return false;
    }

    private static void cleanupSession(String clientId) {
        clients.remove(clientId);
        lastSeenAt.remove(clientId);
        lastPongAt.remove(clientId);
        nextChunkEndOfUtterance.remove(clientId);

        lastAudioFrameAt.remove(clientId);
        utteranceInProgress.remove(clientId);
        sleepSignalSent.remove(clientId);
        sessionSendLocks.remove(clientId);

        Sinks.Many<AudioChunk> sink = audioSinks.remove(clientId);
        if (sink != null) {
            sink.tryEmitComplete();
        }
    }


    private static Object getSendLock(String sessionId) {
        return sessionSendLocks.computeIfAbsent(sessionId, k -> new Object());
    }

    // 工具方法：向指定设备发送消息
    public static void sendAudioResponse(WebSocketSession session, AudioStreamMessage msg) {
        try {
            if (!session.isOpen()) {
                return;
            }
            synchronized (getSendLock(session.getId())) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(JSON.toJSONString(msg)));
                }
            }
        } catch (IllegalStateException | IOException e) {
            String clientId = session != null ? session.getId() : "unknown";
            if (isConnectionReset(e)) {
                log.info("📴 发送消息失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                cleanupSession(clientId);
            } else {
                log.error("发送消息失败: {}", e.getMessage(), e);
            }
        }
    }

    // 工具方法：向所有设备广播
    public static void broadcastAudio(byte[] audioBytes) {
        clients.values().forEach(session -> {
            try {
                if (!session.isOpen()) {
                    return;
                }
                synchronized (getSendLock(session.getId())) {
                    if (session.isOpen()) {
                        session.sendMessage(new BinaryMessage(audioBytes));
                    }
                }
            } catch (IllegalStateException | IOException e) {
                String clientId = session != null ? session.getId() : "unknown";
                if (isConnectionReset(e)) {
                    log.info("📴 广播失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                    cleanupSession(clientId);
                } else {
                    log.error("广播失败: {}", e.getMessage(), e);
                }
            }
        });
    }

    public static void broadcastTextMessage(DeviceAiChunkMeta meta) {
        clients.values().forEach(session -> {
            try {
                if (!session.isOpen()) {
                    return;
                }
                synchronized (getSendLock(session.getId())) {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(JSON.toJSONString(meta)));
                    }
                }
            } catch (IllegalStateException | IOException e) {
                String clientId = session != null ? session.getId() : "unknown";
                if (isConnectionReset(e)) {
                    log.info("📴 广播失败（对端断开/超时）: sessionId={}, err={}", clientId, e.getMessage());
                    cleanupSession(clientId);
                } else {
                    log.error("广播失败: {}", e.getMessage(), e);
                }
            }
        });
    }
}
