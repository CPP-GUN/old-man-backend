package com.wolf.ai_talk_with_children.core.factory;

import com.alibaba.nls.client.AccessToken;
import com.alibaba.nls.client.protocol.NlsClient;
import com.alibaba.nls.client.protocol.OutputFormatEnum;
import com.alibaba.nls.client.protocol.SampleRateEnum;
import com.alibaba.nls.client.protocol.tts.FlowingSpeechSynthesizer;
import com.alibaba.nls.client.protocol.tts.FlowingSpeechSynthesizerListener;
import com.alibaba.nls.client.protocol.tts.FlowingSpeechSynthesizerResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * 流式文本转语音（TTS）合成器（生产级封装）
 *
 * 特性：
 * - 自动管理阿里云 NLS Token（带缓存与提前刷新）
 * - 支持音频数据回调（Consumer<byte[]>），不绑定文件输出
 * - 单次会话模型（start → send → stop → shutdown）
 * - 线程安全，资源自动释放
 */
public class StrToAudioSynthesizer {

    private static final Logger logger = LoggerFactory.getLogger(StrToAudioSynthesizer.class);

    private final String appKey;
    private final String accessKeyId;
    private final String accessKeySecret;
    private final String url = "wss://nls-gateway-cn-shenzhen.aliyuncs.com/ws/v1";

    // Token 管理
    private volatile String currentToken = null;
    private volatile long tokenExpireTime = 0L;
    private final Object tokenLock = new Object();

    // 运行状态
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    // 回调
    private final Consumer<byte[]> audioDataConsumer;
    private final Runnable onCompleteCallback;
    private final Consumer<String> onErrorCallback;

    // 运行时组件
    private FlowingSpeechSynthesizer synthesizer;
    private long startTime; // 实例变量，非 static

    /**
     * 构造函数
     *
     * @param appKey              阿里云 NLS AppKey
     * @param accessKeyId         阿里云 AccessKey ID
     * @param accessKeySecret     阿里云 AccessKey Secret
     * @param audioDataConsumer   接收音频数据的回调（byte[] PCM/WAV 数据）
     * @param onCompleteCallback  合成完成回调
     * @param onErrorCallback     错误回调（传入错误信息）
     */
    public StrToAudioSynthesizer(
            String appKey,
            String accessKeyId,
            String accessKeySecret,
            Consumer<byte[]> audioDataConsumer,
            Runnable onCompleteCallback,
            Consumer<String> onErrorCallback) {
        this.appKey = appKey;
        this.accessKeyId = accessKeyId;
        this.accessKeySecret = accessKeySecret;
        this.audioDataConsumer = audioDataConsumer;
        this.onCompleteCallback = onCompleteCallback;
        this.onErrorCallback = onErrorCallback;
    }

    private String getValidToken() throws IOException {
        long now = System.currentTimeMillis();
        if (currentToken != null && tokenExpireTime > now + 60_000) {
            return currentToken;
        }

        synchronized (tokenLock) {
            if (currentToken != null && tokenExpireTime > now + 60_000) {
                return currentToken;
            }

            AccessToken token = new AccessToken(accessKeyId, accessKeySecret);
            token.apply();
            currentToken = token.getToken();
            tokenExpireTime = token.getExpireTime(); // ✅ 修正为 long
//            logger.info("✅ 获取新 TTS Token，有效期至: {}", new Date(tokenExpireTime));
            return currentToken;
        }
    }

    /**
     * 启动 TTS 会话
     */
    public synchronized void start() throws Exception {
        if (started.get()) {
            logger.warn("TTS 会话已启动，忽略重复 start()");
            return;
        }
        if (closed.get()) {
//            throw new IllegalStateException("TTS 合成器已关闭");
        }

        String token = getValidToken();
        NlsClient client = new NlsClient(url, token); // 每次新建，简单安全

        this.synthesizer = new FlowingSpeechSynthesizer(client, createListener());
        synthesizer.setAppKey(appKey);
        synthesizer.setFormat(OutputFormatEnum.WAV); // 或 PCM
        synthesizer.setSampleRate(SampleRateEnum.SAMPLE_RATE_16K);
        synthesizer.setVoice("sijia"); // 可参数化
        synthesizer.setVolume(50);
        synthesizer.setPitchRate(0);
        synthesizer.setSpeechRate(0);
        synthesizer.setMinSendIntervalMS(50); // 降低间隔，更流畅

        long start = System.currentTimeMillis();
        synthesizer.start();
//        logger.info("TTS 会话启动延迟: {} ms", System.currentTimeMillis() - start);
        this.startTime = System.currentTimeMillis();
        started.set(true);
    }

    /**
     * 发送一段文本进行合成
     */
    public void sendText(String text) throws Exception {
        if (!started.get()) {
            throw new IllegalStateException("请先调用 start() 启动 TTS 会话");
        }
        if (closed.get()) {
            throw new IllegalStateException("TTS 合成器已关闭");
        }
        if (text == null || text.trim().isEmpty()) {
            logger.warn("忽略空文本");
            return;
        }
        synthesizer.send(text);
    }

    /**
     * 结束当前合成会话（通知服务端不再发送文本）
     */
    public void stop() throws Exception {
        if (synthesizer != null && started.get()) {
            synthesizer.stop();
        }
    }

    /**
     * 关闭并释放资源（不可重用）
     */
    public synchronized void shutdown() {
        if (closed.compareAndSet(false, true)) {
            if (synthesizer != null) {
                try {
                    synthesizer.close();
                } catch (Exception e) {
                    logger.error("关闭 TTS synthesizer 失败", e);
                }
            }
//            logger.info("TTS 合成器已关闭");
        }
    }

    private FlowingSpeechSynthesizerListener createListener() {
        return new FlowingSpeechSynthesizerListener() {
            private boolean firstRecvBinary = true;

            @Override
            public void onSynthesisStart(FlowingSpeechSynthesizerResponse response) {
                logger.debug("TTS 合成开始: name={}, status={}", response.getName(), response.getStatus());
            }

            @Override
            public void onSentenceBegin(FlowingSpeechSynthesizerResponse response) {
                logger.debug("句子开始");
            }

            @Override
            public void onSentenceEnd(FlowingSpeechSynthesizerResponse response) {
                logger.debug("句子结束: subtitles={}", response.getObject("subtitles"));
            }

            @Override
            public void onSynthesisComplete(FlowingSpeechSynthesizerResponse response) {
//                logger.info("TTS 合成完成");
                if (onCompleteCallback != null) {
                    onCompleteCallback.run();
                }
            }

            @Override
            public void onAudioData(ByteBuffer message) {
                try {
                    if (firstRecvBinary) {
                        firstRecvBinary = false;
                        long now = System.currentTimeMillis();
//                        logger.info("TTS 首包延迟: {} ms", now - startTime);
                    }

                    byte[] data = new byte[message.remaining()];
                    message.get(data);
                    if (audioDataConsumer != null) {
                        audioDataConsumer.accept(data);
                    }
                } catch (Exception e) {
                    logger.error("处理音频数据失败", e);
                    if (onErrorCallback != null) {
                        onErrorCallback.accept("音频数据处理异常: " + e.getMessage());
                    }
                }
            }

            @Override
            public void onSentenceSynthesis(FlowingSpeechSynthesizerResponse response) {
                // 增量字幕（可选）
            }

            @Override
            public void onFail(FlowingSpeechSynthesizerResponse response) {
                String errorMsg = String.format(
                    "TTS 失败 | taskId=%s, status=%d, message=%s",
                    response.getTaskId(), response.getStatus(), response.getStatusText()
                );
                logger.error(errorMsg);
                if (onErrorCallback != null) {
                    onErrorCallback.accept(errorMsg);
                }
            }
        };
    }
}