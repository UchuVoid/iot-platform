package com.example.iotplatform.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "iot.jwt")
public class JwtProperties {

    private String secret;

    private Long expirationMinutes;
}
