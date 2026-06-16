package com.wolf.ai_talk_with_children.utils;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

/**
 * MultipartFile 转换工具类
 */
public class MultipartFileConvertUtil {

    /**
     * 小文件转换为 byte[]（直接调用 getBytes()）
     * @param multipartFile 上传的文件
     * @return 字节数组
     * @throws IOException IO异常（文件读取失败）
     * @throws IllegalArgumentException 空文件异常
     */
    public static byte[] toBytes(MultipartFile multipartFile) throws IOException {
        // 1. 检查文件是否为空（避免转换空文件）
        if (multipartFile.isEmpty()) {
            throw new IllegalArgumentException("上传的文件为空，无法转换");
        }
        // 2. 核心转换：直接调用 getBytes()
        return multipartFile.getBytes();
    }
}