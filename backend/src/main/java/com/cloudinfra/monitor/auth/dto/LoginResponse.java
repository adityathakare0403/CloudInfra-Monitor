package com.cloudinfra.monitor.auth.dto;

import java.time.Instant;
import java.util.Set;

public record LoginResponse(String token, String refreshToken, Instant expiresAt, Set<String> roles) {}
