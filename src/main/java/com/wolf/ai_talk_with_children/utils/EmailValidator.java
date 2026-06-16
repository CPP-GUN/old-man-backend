package com.wolf.ai_talk_with_children.utils;

import java.util.regex.Pattern;

public class EmailValidator {
    // 邮箱校验的正则表达式
    // 这个正则是比较常用和通用的，能覆盖大部分常见邮箱格式
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_REGEX);

    /**
     * 校验邮箱格式
     * @param email 待校验的邮箱字符串
     * @return 格式正确返回 true，否则返回 false
     */
    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email).matches();
    }

}