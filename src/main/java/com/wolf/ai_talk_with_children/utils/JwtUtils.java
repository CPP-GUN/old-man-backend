package com.wolf.ai_talk_with_children.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.Map;

public class JwtUtils {

    private static final String SECRET_KEY = "aXR6aG9uZw==";
    private static final long EXPIRATION_TIME = 6 * 60 * 60 * 1000; // 6小时的毫秒数

    /**
     * 根据提供的声明生成JWT令牌。
     *
     * @param claims 要添加到令牌中的声明
     * @return 生成的JWT令牌
     */
    public static String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }



    /**
     * 解析JWT令牌并返回其中的声明。
     *
     * @param token 要解析的JWT令牌
     * @return 令牌中包含的声明
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody();
    }
}
