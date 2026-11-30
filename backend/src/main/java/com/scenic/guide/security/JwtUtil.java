package com.scenic.guide.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 生成与解析。有效期固定 7200 秒，不实现 refresh（对齐 api.yaml）。
 */
@Component
public class JwtUtil {

    /** Token 有效期（秒），与 api.yaml LoginResponse.expiresIn 一致。 */
    public static final long EXPIRES_IN_SECONDS = 7200L;

    private final SecretKey key;

    public JwtUtil(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发 token：subject 为账号，role 声明角色标识（VISITOR / ADMIN / OPERATOR）。
     */
    public String generateToken(String username, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + EXPIRES_IN_SECONDS * 1000L);
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    /**
     * 解析 token。token 无效、过期或签名不符时抛 JwtException，由调用方决定处理。
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
