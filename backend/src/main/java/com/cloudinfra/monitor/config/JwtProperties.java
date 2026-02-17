package com.cloudinfra.monitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(String issuer, String secret, int expirationMinutes, int refreshExpirationMinutes) {}
