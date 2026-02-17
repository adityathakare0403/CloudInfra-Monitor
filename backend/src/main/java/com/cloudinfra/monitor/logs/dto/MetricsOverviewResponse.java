package com.cloudinfra.monitor.logs.dto;

import java.util.Map;

public record MetricsOverviewResponse(
        long totalLogs,
        long activeAlerts,
        double averageLatencyMs,
        double ninetyFifthLatencyMs,
        double ninetyNinthLatencyMs,
        Map<String, Long> complianceBreakdown,
        Map<String, Long> severityBreakdown,
        long uniqueServices
) {}
