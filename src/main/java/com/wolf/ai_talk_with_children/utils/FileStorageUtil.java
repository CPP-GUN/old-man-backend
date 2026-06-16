package com.wolf.ai_talk_with_children.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.File;
import java.util.UUID;

@Component
public class FileStorageUtil {

    @Value("${file.upload.path}")
    private String uploadRootPath;

    @Value("${file.upload.access-path}")
    private String accessPath;

    //上传音乐
    public String saveSongFile(String originalFilename, byte[] fileBytes) throws Exception {
        // 1. 自动创建服务器目录（如果不存在）
        String songPath = uploadRootPath + accessPath + "song/";
        File uploadDir = new File(songPath);
        if (!uploadDir.exists()) {
            boolean mkdirSuccess = uploadDir.mkdirs();
            if (!mkdirSuccess) {
                throw new RuntimeException("创建文件存储目录失败：" + songPath);
            }
        }

        // 2. 生成唯一文件名（避免重复覆盖）
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String uniqueFileName = UUID.randomUUID().toString() + suffix;

        // 3. 写入文件到服务器绝对路径
        File targetFile = new File(songPath + uniqueFileName);
        java.nio.file.Files.write(targetFile.toPath(), fileBytes);

        // 4. 返回前端可访问的URL路径
        return  accessPath + "song/" + uniqueFileName;
    }

    //上传聊天音频
    public String saveChatFile(String originalFilename, byte[] fileBytes) throws Exception {
        // 1. 自动创建服务器目录（如果不存在）
        String chatPath = uploadRootPath + accessPath + "chat/";
        File uploadDir = new File(chatPath);
        if (!uploadDir.exists()) {
            boolean mkdirSuccess = uploadDir.mkdirs();
            if (!mkdirSuccess) {
                throw new RuntimeException("创建文件存储目录失败：" + chatPath);
            }
        }

        // 2. 生成唯一文件名（避免重复覆盖）
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String uniqueFileName = UUID.randomUUID().toString() + suffix;

        // 3. 写入文件到服务器绝对路径
        File targetFile = new File(chatPath + uniqueFileName);
        java.nio.file.Files.write(targetFile.toPath(), fileBytes);

        // 4. 返回前端可访问的URL路径
        return accessPath + "chat/" + uniqueFileName;
    }

    //上传图片
    public String saveImageFile(String originalFilename, byte[] fileBytes) throws Exception {
        // 1. 自动创建服务器目录（如果不存在）
        String chatPath = uploadRootPath + accessPath + "image/";
        File uploadDir = new File(chatPath);
        if (!uploadDir.exists()) {
            boolean mkdirSuccess = uploadDir.mkdirs();
            if (!mkdirSuccess) {
                throw new RuntimeException("创建文件存储目录失败：" + chatPath);
            }
        }

        // 2. 生成唯一文件名（避免重复覆盖）
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String uniqueFileName = UUID.randomUUID().toString() + suffix;

        // 3. 写入文件到服务器绝对路径
        File targetFile = new File(chatPath + uniqueFileName);
        java.nio.file.Files.write(targetFile.toPath(), fileBytes);

        // 4. 返回前端可访问的URL路径
        return accessPath + "image/" + uniqueFileName;
    }
}