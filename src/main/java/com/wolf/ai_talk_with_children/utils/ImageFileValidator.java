package com.wolf.ai_talk_with_children.utils;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * 图片文件校验工具类（适配MultipartFile上传场景）
 */
public class ImageFileValidator {

    // 允许的图片扩展名（小写）
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>();
    // 常见图片格式的魔数（十六进制，文件二进制开头的唯一标识）
    private static final Set<String> ALLOWED_MAGIC_NUMBERS = new HashSet<>();

    // 静态初始化：加载合法的扩展名和魔数
    static {
        // 1. 初始化允许的图片扩展名
        ALLOWED_EXTENSIONS.add("jpg");
        ALLOWED_EXTENSIONS.add("jpeg");
        ALLOWED_EXTENSIONS.add("png");
        ALLOWED_EXTENSIONS.add("gif");
        ALLOWED_EXTENSIONS.add("webp");
        ALLOWED_EXTENSIONS.add("bmp");

        // 2. 初始化图片魔数（核心：不同图片的二进制开头固定）
        ALLOWED_MAGIC_NUMBERS.add("ffd8ff"); // JPG/JPEG
        ALLOWED_MAGIC_NUMBERS.add("89504e47"); // PNG
        ALLOWED_MAGIC_NUMBERS.add("47494638"); // GIF
        ALLOWED_MAGIC_NUMBERS.add("52494646"); // WEBP
        ALLOWED_MAGIC_NUMBERS.add("424d"); // BMP
    }

    /**
     * 核心方法：校验是否为合法图片（组合扩展名+魔数）
     * @param file 上传的MultipartFile文件
     * @return true=合法图片，false=非法
     */
    public static boolean isValidImage(MultipartFile file) {
        // 1. 先判断文件是否为空
        if (file.isEmpty() || file.getOriginalFilename() == null) {
            return false;
        }

        // 2. 扩展名初步校验
        String extension = getFileExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            return false;
        }

        // 3. 魔数精准校验（核心）
        try (InputStream inputStream = file.getInputStream()) {
            return checkMagicNumber(inputStream);
        } catch (IOException e) {
            // 读取文件流失败，判定为非法
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 提取文件扩展名（不带点，转小写）
     */
    private static String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * 读取文件头魔数，判断是否为图片
     */
    private static boolean checkMagicNumber(InputStream inputStream) throws IOException {
        // 读取文件前8个字节（足够覆盖所有常见图片的魔数长度）
        byte[] headerBytes = new byte[8];
        int readLen = inputStream.read(headerBytes);
        
        // 读取字节数不足，直接判定为非法
        if (readLen < 2) {
            return false;
        }

        // 将字节转为十六进制字符串，匹配魔数
        String magicNumber = bytesToHex(headerBytes).toLowerCase();
        for (String allowed : ALLOWED_MAGIC_NUMBERS) {
            if (magicNumber.startsWith(allowed)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 字节数组转十六进制字符串（工具方法）
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xFF & b);
            if (hex.length() == 1) {
                sb.append('0'); // 补零，保证两位十六进制
            }
            sb.append(hex);
        }
        return sb.toString();
    }
}