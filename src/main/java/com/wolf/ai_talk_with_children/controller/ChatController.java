package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.exception.BusinessException;
import com.wolf.ai_talk_with_children.mapper.ChatMapper;
import com.wolf.ai_talk_with_children.pojo.dto.chat.ChatDialogueDto;
import com.wolf.ai_talk_with_children.pojo.entity.ChatDialogue;
import com.wolf.ai_talk_with_children.service.ChatService;
import com.wolf.ai_talk_with_children.utils.FileStorageUtil;
import com.wolf.ai_talk_with_children.websocket.DeviceAiChunkMeta;
import com.wolf.ai_talk_with_children.websocket.EmbeddedDeviceHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/chat")
@Slf4j
@RequiredArgsConstructor
public class ChatController {

    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    private final ChatService chatService;

    private final ChatMapper chatMapper;

    private final FileStorageUtil fileStorageUtil;

    // 1. 常见音频文件后缀名（小写）
    private static final Set<String> AUDIO_SUFFIXES = new HashSet<>(Arrays.asList(
            "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a", "amr"
    ));

    @Value("${file.upload.path}")
    private String uploadPath;

    @PostMapping("/add")
    public BaseResponse<Long> add(@RequestParam("file") MultipartFile file) throws IOException {
        // 1. 校验文件是否为空
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传的文件不能为空");
        }

        // 2. 校验文件格式
        if (!isAudioBySuffix(file)){
            throw new IllegalArgumentException("上传的文件格式不正确");
        }

        String url = "";
        try {
            url = fileStorageUtil.saveChatFile(file.getOriginalFilename(), file.getBytes());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        String path = uploadPath + url;

        ProcessBuilder pb = new ProcessBuilder(
                ffmpegPath,
                "-hide_banner",          // 不打印版权等头信息
                "-loglevel", "error",    // 只输出错误，减少日志
                "-i", path,
                "-f", "s16le",
                "-acodec", "pcm_s16le",
                "-ac", "1",
                "-ar", "16000",
                "-"                      // 输出到 stdout
        );
        pb.redirectErrorStream(false);

        Process process = null;
        try {
            process = pb.start();

            // 单独起一个线程把 stderr 打印出来，防止缓冲区阻塞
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
                    if (read <= 0) {
                        continue;
                    }
                    byte[] chunk = new byte[read];
                    System.arraycopy(buffer, 0, chunk, 0, read);

                    DeviceAiChunkMeta meta = DeviceAiChunkMeta.builder()
                            .type(2)
                            .text(null)
                            .audioLength(chunk.length)
                            .build();

                    EmbeddedDeviceHandler.broadcastTextMessage(meta);
                    EmbeddedDeviceHandler.broadcastAudio(chunk);
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error("ffmpeg 转码返回非零退出码: {}, file={}", exitCode, path);
                throw new BusinessException(505, "音频转码失败，ffmpeg 退出码: " + exitCode);
            }
        } catch (IOException e) {
            log.error("使用 ffmpeg 转码音频失败: " + path, e);
            throw new BusinessException(505, e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("ffmpeg 转码被中断: " + path, e);
            throw new BusinessException(505, "音频转码被中断");
        }

        ChatDialogue chatDialogue = new ChatDialogue();
        chatDialogue.setMessageContent(url);
        chatDialogue.setMessageType(1);
        chatDialogue.setSenderType(0);
        chatDialogue.setUserId(1L);

        int insert = chatMapper.insert(chatDialogue);
        return ResultUtils.success(chatDialogue.getId());
    }

    private boolean isAudioBySuffix(MultipartFile file) {
        String originalFilename = file.getOriginalFilename().toLowerCase();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf(".") + 1);
        return AUDIO_SUFFIXES.contains(suffix);
    }


    @GetMapping("/list")
    public BaseResponse<List<ChatDialogueDto>> list() {
        List<ChatDialogue> list = chatService.list(new QueryWrapper().eq(ChatDialogue::getUserId, 1L));
        ArrayList<ChatDialogueDto> chatDialogueDtos = new ArrayList<>();
        for (ChatDialogue chatDialogue : list) {
            ChatDialogueDto chatDialogueDto = BeanUtil.copyProperties(chatDialogue, ChatDialogueDto.class);
            chatDialogueDtos.add(chatDialogueDto);
        }
        return ResultUtils.success(chatDialogueDtos);
    }

    @DeleteMapping("/delete")
    public BaseResponse<Boolean> delete(@RequestParam Long id) {
        return ResultUtils.success(chatService.removeById(id));
    }
}
