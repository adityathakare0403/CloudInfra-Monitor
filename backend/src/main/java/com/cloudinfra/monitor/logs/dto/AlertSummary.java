package com.cloudinfra.monitor.logs.dto;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record AlertSummary(
        UUID id,
        String serviceName,
        String environment,
        String severity,
        String complianceStatus,
        double latencyMs,
        String remediationAction,
        Set<String> remediationSuggestions,
        OffsetDateTime eventTimestamp
) {}
