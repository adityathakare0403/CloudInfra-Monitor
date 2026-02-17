package com.cloudinfra.monitor.auth.dto;

import java.time.Instant;

public record TokenRefreshResponse(String token, Instant expiresAt) {}
