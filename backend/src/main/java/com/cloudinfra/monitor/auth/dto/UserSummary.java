package com.cloudinfra.monitor.auth.dto;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record UserSummary(UUID id, String username, String email, Set<String> roles, boolean active, OffsetDateTime createdAt) {}
