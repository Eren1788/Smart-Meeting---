package com.smartmeeting.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT工具类
 */
public class JwtUtil {

    private static final String SECRET = "SmartMeetingSecretKey2026!@#$%^&*()VeryLongKeyForHS256";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    private static final long EXPIRATION = 86400000L; // 24小时

    /**
     * 生成JWT Token
     */
    public static String generateToken(Long userId, Long tenantId, String role) {
        return Jwts.builder()
                .claim("userId", userId)
                .claim("tenantId", tenantId)
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(KEY)
                .compact();
    }

    /**
     * 解析JWT Token
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(KEY)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从Token获取用户ID
     */
    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        return claims != null ? claims.get("userId", Long.class) : null;
    }

    /**
     * 从Token获取租户ID
     */
    public static Long getTenantId(String token) {
        Claims claims = parseToken(token);
        return claims != null ? claims.get("tenantId", Long.class) : null;
    }

    /**
     * 从Token获取角色
     */
    public static String getRole(String token) {
        Claims claims = parseToken(token);
        return claims != null ? claims.get("role", String.class) : null;
    }

    /**
     * 校验Token是否有效
     */
    public static boolean validateToken(String token) {
        return parseToken(token) != null;
    }
}
