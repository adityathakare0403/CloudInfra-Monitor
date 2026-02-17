package com.cloudinfra.monitor.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security.cors")
public record AppCorsProperties(List<String> allowedOrigins) {
    public List<String> resolvedAllowedOrigins() {
        return allowedOrigins == null || allowedOrigins.isEmpty()
                ? List.of("http://localhost:5173")
                : allowedOrigins;
    }
}
