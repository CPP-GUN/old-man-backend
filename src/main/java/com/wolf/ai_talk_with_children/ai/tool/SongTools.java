package com.wolf.ai_talk_with_children.ai.tool;

import cn.hutool.core.bean.BeanUtil;
import com.wolf.ai_talk_with_children.pojo.entity.SongInfo;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.pojo.vo.SongVO;
import com.wolf.ai_talk_with_children.service.ISongInfoService;
import com.wolf.ai_talk_with_children.utils.FileStorageUtil;
import com.wolf.ai_talk_with_children.websocket.DeviceAiChunkMeta;
import com.wolf.ai_talk_with_children.websocket.EmbeddedDeviceHandler;
import dev.langchain4j.agent.tool.Tool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
@Slf4j
public class SongTools {

    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    // 标记当前是否请求停止播放歌曲
    private final AtomicBoolean stopSongRequested = new AtomicBoolean(false);

    private final FileStorageUtil fileStorageUtil;
    /**
     * 供外部调用：请求停止当前正在播放的歌曲
     */
    public void requestStopCurrentSong() {
        stopSongRequested.set(true);
    }

    private final ISongInfoService songInfoService;

    @Value("${file.upload.path}")
    private String uploadRootPath;

    @Tool("查询所有歌曲的信息，以便查询确认播放")
    public List<SongVO> getSongs() {
        List<SongInfo> list = songInfoService.list();
        ArrayList<SongVO> songVOS = new ArrayList<>();
        for (SongInfo songInfo : list) {
            SongVO songVO = BeanUtil.copyProperties(songInfo, SongVO.class);
            songVOS.add(songVO);
        }
        return songVOS;
    }

    @Tool("根据歌曲名称和歌手名称准确放歌")
    public boolean playSong(String songName, String singerName) {
        SongInfo one = songInfoService.getOne(new QueryWrapper()
                .eq(SongInfo::getName, songName)
                .eq(SongInfo::getSingerName, singerName));
        if (one == null){
            return false;
        }
        String accessUrl = one.getAccessUrl();

        String realPath = uploadRootPath + accessUrl;

        File file = new File(realPath);

        boolean success = streamSongAsPcm(file, songName + " - " + singerName);
        if (success) {
            log.info("播放歌曲：{}", realPath);
        }
        return success;
    }

    /**
     * 使用 ffmpeg 将歌曲解码为 16kHz/16bit/单声道 PCM，并按小块推送给设备。
     * 要求运行环境已安装 ffmpeg 并在 PATH 中。
     */
    private boolean streamSongAsPcm(File file, String label) {
        if (!file.exists() || !file.isFile()) {
            log.warn("歌曲文件不存在: {}", file.getAbsolutePath());
            return false;
        }

        // 开始播放前清除停止标志
        stopSongRequested.set(false);

        ProcessBuilder pb = new ProcessBuilder(
                ffmpegPath,
                "-hide_banner",          // 不打印版权等头信息
                "-loglevel", "error",    // 只输出错误，减少日志
                "-i", file.getAbsolutePath(),
                "-f", "s16le",
                "-acodec", "pcm_s16le",
                "-ac", "1",
                "-ar", "16000",
                "-"                      // 输出到 stdout
        );
        // 关键：不要再合并 stderr 到 stdout
        pb.redirectErrorStream(false);

        Process process = null;
        try {
            process = pb.start();

            // 可选：单独起一个线程把 stderr 打印出来，防止缓冲区阻塞
            Process finalProcess = process;
            new Thread(() -> {
                try (java.io.InputStream es = finalProcess.getErrorStream()) {
                    byte[] buf = new byte[1024];
                    int n;
                    while ((n = es.read(buf)) != -1) {
                        String msg = new String(buf, 0, n);
                        log.warn("ffmpeg stderr: {}", msg.trim());
                    }
                } catch (IOException ignored) {
                }
            }, "ffmpeg-stderr-reader").start();

            try (java.io.InputStream is = process.getInputStream()) {
                // 3200 字节 ≈ 100ms（16kHz * 2 字节 * 1 声道）
                byte[] buffer = new byte[3200];
                int read;
                while ((read = is.read(buffer)) != -1) {

                    // 如果外部请求停止当前歌曲，提前结束循环
                    if (stopSongRequested.get()) {
                        log.info("收到停止放歌指令，提前结束歌曲: {}", label);
                        break;
                    }

                    if (read <= 0) {
                        continue;
                    }
                    byte[] chunk = new byte[read];
                    System.arraycopy(buffer, 0, chunk, 0, read);

                    DeviceAiChunkMeta meta = DeviceAiChunkMeta.builder()
                            .type(3)
                            .text(label)
                            .audioLength(chunk.length)
                            .build();

                    EmbeddedDeviceHandler.broadcastTextMessage(meta);
                    EmbeddedDeviceHandler.broadcastAudio(chunk);
                }
            }

            // 如果是外部请求停止歌曲，主动销毁 ffmpeg 进程
            if (stopSongRequested.get()) {
                if (process.isAlive()) {
                    process.destroy();
                }
                return true;
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error("ffmpeg 转码返回非零退出码: {}, file={}", exitCode, file.getAbsolutePath());
                return false;
            }
            return true;
        } catch (IOException e) {
            log.error("使用 ffmpeg 转码歌曲失败: " + file.getAbsolutePath(), e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("ffmpeg 转码被中断: " + file.getAbsolutePath(), e);
            return false;
        }
    }


}
