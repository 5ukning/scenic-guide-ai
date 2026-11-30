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
        // HS256 要求密钥 >= 256 位（32 字节）；长度不足时 Keys.hmacShaKeyFor 会抛
        // WeakKeyException，此处提前校验并给出可读的错误提示，便于部署排查。
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT 密钥长度不足：HS256 要求至少 32 字节，请检查 jwt.secret 配置（可用 openssl rand -hex 32 生成）");
        }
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
