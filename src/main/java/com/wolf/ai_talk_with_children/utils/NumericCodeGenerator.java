package com.wolf.ai_talk_with_children.utils;

import java.util.UUID;

/**
 * 基于 UUID 生成指定长度的纯数字验证码
 */
public class NumericCodeGenerator {

    private NumericCodeGenerator() {}

    /**
     * 生成指定长度的纯数字验证码
     * @param length 验证码位数（建议 4~8）
     * @return 指定长度的数字字符串
     */
    public static String generate(int length) {
        if (length <= 0) {
            throw new IllegalArgumentException("验证码长度必须大于0");
        }

        StringBuilder sb = new StringBuilder();
        String uuidDigits = UUID.randomUUID().toString().replaceAll("-", ""); // 去除连字符

        // 遍历 UUID 字符，提取数字
        for (int i = 0; i < uuidDigits.length(); i++) {
            char c = uuidDigits.charAt(i);
            if (Character.isDigit(c)) {
                sb.append(c);
                if (sb.length() >= length) {
                    break; // 达到所需长度就停止
                }
            }
        }

        // 如果 UUID 中的数字不够，补随机数
        while (sb.length() < length) {
            sb.append((int) (Math.random() * 10));
        }

        return sb.substring(0, length); // 确保长度准确
    }
}