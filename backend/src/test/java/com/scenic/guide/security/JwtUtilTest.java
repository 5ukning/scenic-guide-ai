package com.scenic.guide.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "unit-test-secret-key-0123456789abcdef";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET);

    @Test
    void generateAndParseRoundTrip() {
        String token = jwtUtil.generateToken("visitor01", "VISITOR");

        Claims claims = jwtUtil.parseToken(token);

        assertEquals("visitor01", claims.getSubject());
        assertEquals("VISITOR", claims.get("role", String.class));
    }

    @Test
    void parseInvalidTokenThrows() {
        assertThrows(Exception.class, () -> jwtUtil.parseToken("not-a-jwt"));
    }

    @Test
    void parseTamperedTokenThrows() {
        String token = jwtUtil.generateToken("visitor01", "VISITOR");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThrows(Exception.class, () -> jwtUtil.parseToken(tampered));
    }

    @Test
    void parseExpiredTokenThrows() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Date expiredAt = new Date(System.currentTimeMillis() - 1000L);
        String expired = Jwts.builder()
                .subject("visitor01")
                .claim("role", "VISITOR")
                .issuedAt(new Date(expiredAt.getTime() - 60_000L))
                .expiration(expiredAt)
                .signWith(key)
                .compact();

        assertThrows(Exception.class, () -> jwtUtil.parseToken(expired));
    }
}
