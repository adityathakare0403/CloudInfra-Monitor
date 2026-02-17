package com.cloudinfra.monitor.logs.dto;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record LogEntryResponse(
        UUID id,
        String logId,
        OffsetDateTime eventTimestamp,
        String serviceName,
        String environment,
        String region,
        String status,
        String severity,
        double latencyMs,
        double throughputRps,
        double cpuUtilization,
        double memoryUtilization,
        double errorRate,
        String complianceStatus,
        String complianceControl,
        String complianceDetails,
        String remediationAction,
        String category,
        String resourceId,
        String owner,
        String source,
        boolean flagged,
        Set<String> tags,
        Set<String> remediationSuggestions
) {}
