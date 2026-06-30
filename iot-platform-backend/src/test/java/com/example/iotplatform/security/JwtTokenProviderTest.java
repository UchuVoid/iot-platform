package com.example.iotplatform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private static final String SECRET = "iot-platform-demo-secret-key-must-be-at-least-32-bytes";

    private JwtTokenProvider provider;
    private SecretKey secretKey;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setExpirationMinutes(120L);

        provider = new JwtTokenProvider(properties);
        secretKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void generatesAndParsesToken() {
        String token = provider.generateToken(1L, "admin", "admin");
        Claims claims = provider.parseToken(token);

        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get("userId", Long.class)).isEqualTo(1L);
        assertThat(claims.get("role", String.class)).isEqualTo("admin");
        assertThat(provider.getExpiresInSeconds()).isEqualTo(7200L);
    }

    @Test
    void rejectsExpiredToken() {
        String expiredToken = Jwts.builder()
                .subject("admin")
                .claim("userId", 1L)
                .claim("role", "admin")
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(secretKey)
                .compact();

        assertThatThrownBy(() -> provider.parseToken(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTamperedToken() {
        String token = provider.generateToken(1L, "admin", "admin");
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThatThrownBy(() -> provider.parseToken(tampered))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void rejectsNullOrBlankToken() {
        assertThatThrownBy(() -> provider.parseToken(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> provider.parseToken(""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtProperties otherProperties = new JwtProperties();
        otherProperties.setSecret("another-demo-secret-key-at-least-32-bytes-long");
        otherProperties.setExpirationMinutes(120L);

        JwtTokenProvider otherProvider = new JwtTokenProvider(otherProperties);
        String token = otherProvider.generateToken(1L, "admin", "admin");

        assertThatThrownBy(() -> provider.parseToken(token))
                .isInstanceOf(SignatureException.class);
    }
}
