package com.student.health.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    private String secret = "ChangeMeToAtLeast256BitsSecretKeyForHS512Algorithm!!";
    private long expirationMs = 86400000L;
}
