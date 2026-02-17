package com.cloudinfra.monitor.logs.controller;

import com.cloudinfra.monitor.logs.dto.AlertSummary;
import com.cloudinfra.monitor.logs.dto.LatencyTimeseriesPoint;
import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.dto.MetricsOverviewResponse;
import com.cloudinfra.monitor.logs.dto.ThroughputTimeseriesPoint;
import com.cloudinfra.monitor.logs.service.LogAnalyticsService;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
public class MetricsController {
    private final LogAnalyticsService analyticsService;

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public MetricsOverviewResponse overview(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) List<String> severities,
            @RequestParam(required = false) List<String> complianceStatuses,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Boolean flagged
    ) {
        LogSearchFilters filters = new LogSearchFilters(serviceName, environment, region, severities, complianceStatuses, from, to, flagged);
        return analyticsService.overview(filters);
    }

    @GetMapping("/latency")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public List<LatencyTimeseriesPoint> latency(
            @RequestParam(defaultValue = "15") int bucketMinutes,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) List<String> severities,
            @RequestParam(required = false) List<String> complianceStatuses,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Boolean flagged
    ) {
        LogSearchFilters filters = new LogSearchFilters(serviceName, environment, region, severities, complianceStatuses, from, to, flagged);
        return analyticsService.latencyTrend(filters, bucketMinutes);
    }

    @GetMapping("/throughput")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public List<ThroughputTimeseriesPoint> throughput(
            @RequestParam(defaultValue = "15") int bucketMinutes,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) List<String> severities,
            @RequestParam(required = false) List<String> complianceStatuses,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Boolean flagged
    ) {
        LogSearchFilters filters = new LogSearchFilters(serviceName, environment, region, severities, complianceStatuses, from, to, flagged);
        return analyticsService.throughputTrend(filters, bucketMinutes);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public List<AlertSummary> alerts(@RequestParam(defaultValue = "10") int limit) {
        return analyticsService.recentAlerts(Math.min(Math.max(limit, 1), 50));
    }
}
