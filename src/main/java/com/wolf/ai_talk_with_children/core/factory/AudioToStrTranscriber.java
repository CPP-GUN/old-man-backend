package com.wolf.ai_talk_with_children.core.factory;

import com.alibaba.nls.client.AccessToken;
import com.alibaba.nls.client.protocol.InputFormatEnum;
import com.alibaba.nls.client.protocol.NlsClient;
import com.alibaba.nls.client.protocol.SampleRateEnum;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriber;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriberListener;
import com.alibaba.nls.client.protocol.asr.SpeechTranscriberResponse;
import com.wolf.ai_talk_with_children.core.audioEntity.AudioChunk;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 流式语音识别处理器（接收外部 AudioChunk 流）
 *
 * 使用方式：
 * 1. 构造实例（传入阿里云凭证）
 * 2. 调用 start() 启动识别会话
 * 3. 多次调用 sendAudioChunk(chunk) 发送音频帧
 * 4. 当收到 endOfUtterance=true 时，可选择自动 stop() 或继续下一句
 * 5. 调用 shutdown() 释放资源
 */
@AllArgsConstructor
public class AudioToStrTranscriber {
    private String appKey;
    private String accessKeyId;
    private String accessKeySecret;
    private final String url = "wss://nls-gateway-cn-shenzhen.aliyuncs.com/ws/v1";
    // 注意：NlsClient 可复用，但必须用有效 Token
//    private NlsClient sharedClient; // 共享 client，但 Token 需要动态管理？→ 实际不行！

    // 所以更安全的做法：不缓存 NlsClient，而是每次用新 Token 创建（官方允许）
    // 或者：自己管理 Token 生命周期

    private SpeechTranscriber transcriber;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    // Token 缓存 + 刷新锁
    private volatile String currentToken = null;
    private volatile long tokenExpireTime = 0L; // 毫秒时间戳
    private final Object tokenLock = new Object();

    private static final Logger logger = LoggerFactory.getLogger(AudioToStrTranscriber.class);

    public AudioToStrTranscriber() {
        // NlsClient 不在这里初始化！
        // 我们将在 start() 中按需创建带有效 Token 的 client
    }
    public AudioToStrTranscriber(String appKey, String accessKeyId, String accessKeySecret) {
        this.appKey = appKey;
        this.accessKeyId = accessKeyId;
        this.accessKeySecret = accessKeySecret;
    }

    private String getValidToken() throws IOException {
        long now = System.currentTimeMillis();
        if (currentToken != null && tokenExpireTime > now + 60_000) { // 提前1分钟刷新
            return currentToken;
        }

        synchronized (tokenLock) {
            // 再次检查（double-check）
            if (currentToken != null && tokenExpireTime > now + 60_000) {
                return currentToken;
            }

            AccessToken token = new AccessToken(accessKeyId, accessKeySecret);
            token.apply();
            currentToken = token.getToken();
            tokenExpireTime = token.getExpireTime(); // 注意：getExpireTime() 返回 Date
            logger.info("✅ 获取新 NLS Token，有效期至: {}", token.getExpireTime());
            return currentToken;
        }
    }

    public synchronized void start() throws Exception {
        if (started.get()) {
            logger.warn("识别会话已启动，忽略重复 start()");
            return;
        }
        if (closed.get()) {
            throw new IllegalStateException("识别器已关闭");
        }

        // 每次 start() 获取有效 Token，并创建新的 NlsClient（轻量，官方允许）
        String token = getValidToken();
        NlsClient client = new NlsClient(url, token); // 每次新建，安全简单

        this.transcriber = new SpeechTranscriber(client, createListener(null));
        transcriber.setAppKey(appKey);
        transcriber.setFormat(InputFormatEnum.PCM);
        transcriber.setSampleRate(SampleRateEnum.SAMPLE_RATE_16K);
        transcriber.setEnableIntermediateResult(true);
        transcriber.setEnablePunctuation(true);
        transcriber.setEnableITN(true);
        
        // ✅ 启用 VAD 自动断句（检测静音）
        transcriber.addCustomedParam("enable_semantic_sentence_detection", true); // 语义断句
        transcriber.addCustomedParam("max_sentence_silence", 400);  // 句尾静音400ms触发断句

        transcriber.start();
        started.set(true);
        logger.info("✅ 语音识别会话已启动");
    }

    /**
     * 发送一个音频块
     *
     * @param chunk 音频数据块（必须是 16kHz, 16bit, 单声道, PCM）
     */
    public void sendAudioChunk(AudioChunk chunk) throws Exception {
        if (!started.get()) {
            throw new IllegalStateException("请先调用 start() 启动识别会话");
        }
        if (closed.get()) {
            throw new IllegalStateException("识别器已关闭");
        }

        if (chunk == null) {
            return;
        }

        byte[] data = chunk.getData();
        boolean hasAudio = data != null && data.length > 0;

        // 先发送音频（如果有）
        if (hasAudio) {
            transcriber.send(data, data.length);
        }

        // 再处理结束标记：确保“最后一帧语音”不会被丢掉
        if (chunk.isEndOfUtterance()) {
            logger.info("收到 endOfUtterance 标记，发送 stop 信号");
            transcriber.stop(); // 触发 onSentenceEnd 和 onTranscriptionComplete
        }
    }


    /**
     * 手动结束当前识别会话（即使未收到 endOfUtterance）
     */
    public void stop() throws Exception {
        if (transcriber != null && started.get()) {
            transcriber.stop();
        }
    }

    /**
     * 关闭并释放所有资源（不可重用）
     */
    public synchronized void shutdown() {
        if (closed.compareAndSet(false, true)) {
            if (transcriber != null) {
                try {
                    transcriber.close();
                } catch (Exception e) {
                    logger.error("关闭 transcriber 失败", e);
                }
            }
            logger.info("语音识别器已关闭");
        }
    }

    /**
     * 把一个 Flux<AudioChunk> 转成 Flux<String>（每句最终识别结果）
     */
    public Flux<String> transcribe(Flux<AudioChunk> inputAudioFlux) {
        return Flux.create(sink -> {
            final AtomicBoolean localStarted = new AtomicBoolean(false);
            final AtomicBoolean terminated = new AtomicBoolean(false);

            reactor.core.Disposable upstream = inputAudioFlux.subscribe(

                    chunk -> {
                        if (terminated.get()) {
                            return;
                        }
                        if (chunk == null) {
                            return;
                        }

                        byte[] data = chunk.getData();
                        boolean hasAudio = data != null && data.length > 0;

                        // 关键：直到收到第一帧真实音频才启动 ASR，避免 StartTranscription 后长时间无音频导致网关 IDLE_TIMEOUT
                        if (!localStarted.get()) {
                            if (!hasAudio) {
                                return;
                            }
                            try {
                                String token = getValidToken();
                                NlsClient client = new NlsClient(url, token);

                                SpeechTranscriber localTranscriber = new SpeechTranscriber(client, createListener(sink));
                                localTranscriber.setAppKey(appKey);
                                localTranscriber.setFormat(InputFormatEnum.PCM);
                                localTranscriber.setSampleRate(SampleRateEnum.SAMPLE_RATE_16K);
                                localTranscriber.setEnableIntermediateResult(true);
                                localTranscriber.setEnablePunctuation(true);
                                localTranscriber.setEnableITN(true);

                                // ✅ 启用 VAD 自动断句
                                localTranscriber.addCustomedParam("enable_semantic_sentence_detection", true);
                                localTranscriber.addCustomedParam("max_sentence_silence", 400);

                                localTranscriber.start();
                                this.transcriber = localTranscriber;
                                started.set(true);
                                localStarted.set(true);
                            } catch (Exception e) {
                                terminated.set(true);
                                sink.error(e);
                                shutdown();
                                return;
                            }
                        }

                        try {
                            sendAudioChunk(chunk);
                        } catch (Exception e) {
                            terminated.set(true);
                            sink.error(e);
                            shutdown();
                        }
                    },
                    error -> {
                        if (terminated.compareAndSet(false, true)) {
                            sink.error(error);
                        }
                        shutdown();
                    },
                    () -> {
                        try {
                            if (localStarted.get()) {
                                stop();
                            }
                        } catch (Exception e) {
                            if (terminated.compareAndSet(false, true)) {
                                sink.error(e);
                            }
                        } finally {
                            shutdown();
                        }
                    }
            );

            sink.onDispose(() -> {
                try {
                    upstream.dispose();
                } catch (Exception ignored) {
                }
                shutdown();
            });
        });
    }


    private SpeechTranscriberListener createListener(FluxSink<String> sink) {
        return new SpeechTranscriberListener() {
            @Override
            public void onTranscriptionResultChange(SpeechTranscriberResponse response) {
//                logger.info("[中间结果] {}", response.getTransSentenceText());
            }

            @Override
            public void onSentenceEnd(SpeechTranscriberResponse response) {
                String text = response.getTransSentenceText();
                Double confidence = response.getConfidence();
//                logger.info("[最终结果] 句子{}: {} | 置信度: {}", response.getTransSentenceIndex(), text, confidence);
                if (sink != null && text != null && !text.isEmpty()) {
                    sink.next(text);
                }
            }

            @Override
            public void onFail(SpeechTranscriberResponse response) {
                logger.error("识别失败! taskId={}, 错误码={}, 信息={}",
                        response.getTaskId(), response.getStatus(), response.getStatusText());
                if (sink != null) {
                    sink.error(new RuntimeException(
                            "ASR失败: " + response.getStatus() + " - " + response.getStatusText()));
                }
            }

            @Override
            public void onTranscriberStart(SpeechTranscriberResponse response) {
                logger.info("识别会话启动，taskId={}", response.getTaskId());
            }

            @Override
            public void onTranscriptionComplete(SpeechTranscriberResponse response) {
                logger.info("识别会话完成");
                if (sink != null) {
                    sink.complete();
                }
            }

            @Override
            public void onSentenceBegin(SpeechTranscriberResponse response) {
                logger.debug("检测到语音开始");
            }
        };
    }
}
