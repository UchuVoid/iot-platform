package com.example.iotplatform.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    @Test
    void generatesAndParsesToken() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("iot-platform-demo-secret-key-must-be-at-least-32-bytes");
        properties.setExpirationMinutes(120L);

        JwtTokenProvider provider = new JwtTokenProvider(properties);

        String token = provider.generateToken(1L, "admin", "admin");
        Claims claims = provider.parseToken(token);

        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get("userId", Long.class)).isEqualTo(1L);
        assertThat(claims.get("role", String.class)).isEqualTo("admin");
        assertThat(provider.getExpiresInSeconds()).isEqualTo(7200L);
    }
}
