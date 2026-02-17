package com.cloudinfra.monitor.logs.service;

import com.cloudinfra.monitor.common.api.PageResponse;
import com.cloudinfra.monitor.logs.dto.AlertSummary;
import com.cloudinfra.monitor.logs.dto.FilterMetadataResponse;
import com.cloudinfra.monitor.logs.dto.LatencyTimeseriesPoint;
import com.cloudinfra.monitor.logs.dto.LogEntryResponse;
import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.dto.MetricsOverviewResponse;
import com.cloudinfra.monitor.logs.dto.ThroughputTimeseriesPoint;
import com.cloudinfra.monitor.logs.model.LogEntry;
import com.cloudinfra.monitor.logs.repository.LogEntryQueryRepository;
import com.cloudinfra.monitor.logs.repository.LogEntryRepository;
import com.cloudinfra.monitor.logs.repository.LogEntrySpecifications;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.DoubleStream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LogAnalyticsService {
    private final LogEntryRepository repository;
    private final LogEntryQueryRepository queryRepository;

    public PageResponse<LogEntryResponse> findLogs(LogSearchFilters filters, Pageable pageable) {
        Page<LogEntry> page = repository.findAll(LogEntrySpecifications.withFilters(filters), pageable);
        List<LogEntryResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PageResponse<>(content, page.getTotalElements(), page.getTotalPages(), page.getNumber(), page.getSize());
    }

    public MetricsOverviewResponse overview(LogSearchFilters filters) {
        LogEntryQueryRepository.MetricsAggregation aggregation = queryRepository.aggregateMetrics(filters);

        Map<String, Long> compliance = Map.copyOf(aggregation.complianceBreakdown());
        Map<String, Long> severity = Map.copyOf(aggregation.severityBreakdown());

        return new MetricsOverviewResponse(
            aggregation.totalLogs(),
            aggregation.flaggedLogs(),
            round(aggregation.averageLatency()),
            round(aggregation.percentile95Latency()),
            round(aggregation.percentile99Latency()),
            compliance,
            severity,
            aggregation.uniqueServices());
    }

    public List<LatencyTimeseriesPoint> latencyTrend(LogSearchFilters filters, int bucketMinutes) {
        List<LogEntry> entries = repository.findAll(LogEntrySpecifications.withFilters(filters));
        if (entries.isEmpty()) {
            return List.of();
        }
        Map<OffsetDateTime, List<LogEntry>> buckets = bucketize(entries, bucketMinutes);
        return buckets.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<LogEntry> bucketEntries = entry.getValue();
                    double avg = bucketEntries.stream().mapToDouble(LogEntry::getLatencyMs).average().orElse(0.0);
                    double p95 = percentile(bucketEntries.stream().mapToDouble(LogEntry::getLatencyMs), 0.95);
                    double p99 = percentile(bucketEntries.stream().mapToDouble(LogEntry::getLatencyMs), 0.99);
                    return new LatencyTimeseriesPoint(entry.getKey(), round(p95), round(p99), round(avg));
                })
                .toList();
    }

    public List<ThroughputTimeseriesPoint> throughputTrend(LogSearchFilters filters, int bucketMinutes) {
        List<LogEntry> entries = repository.findAll(LogEntrySpecifications.withFilters(filters));
        if (entries.isEmpty()) {
            return List.of();
        }
        Map<OffsetDateTime, List<LogEntry>> buckets = bucketize(entries, bucketMinutes);
        return buckets.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<LogEntry> bucketEntries = entry.getValue();
                    double throughput = bucketEntries.stream().mapToDouble(LogEntry::getThroughputRps).average().orElse(0.0);
                    double error = bucketEntries.stream().mapToDouble(LogEntry::getErrorRate).average().orElse(0.0);
                    return new ThroughputTimeseriesPoint(entry.getKey(), round(throughput), round(error));
                })
                .toList();
    }

    public List<AlertSummary> recentAlerts(int limit) {
        return repository.findFlagged(PageRequest.of(0, limit)).getContent().stream()
                .map(entry -> new AlertSummary(
                        entry.getId(),
                        entry.getServiceName(),
                        entry.getEnvironment(),
                        entry.getSeverity(),
                        entry.getComplianceStatus(),
                        entry.getLatencyMs(),
                        entry.getRemediationAction(),
                        new LinkedHashSet<>(entry.getRemediationSuggestions()),
                        entry.getEventTimestamp()))
                .toList();
    }

    public FilterMetadataResponse filterMetadata() {
        List<String> services = repository.findDistinctServiceNames().stream()
                .sorted()
                .toList();
        List<String> environments = repository.findDistinctEnvironments().stream()
                .sorted()
                .toList();
        List<String> regions = repository.findDistinctRegions().stream()
                .sorted()
                .toList();
        List<String> severities = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");
        List<String> complianceStatuses = List.of("COMPLIANT", "WARNING", "VIOLATION");
        return new FilterMetadataResponse(services, environments, regions, severities, complianceStatuses);
    }

    private LogEntryResponse toResponse(LogEntry entry) {
        Set<String> tags = entry.getTags() == null ? Set.of() : new LinkedHashSet<>(entry.getTags());
        Set<String> suggestions = entry.getRemediationSuggestions() == null ? Set.of() : new LinkedHashSet<>(entry.getRemediationSuggestions());
        return new LogEntryResponse(
                entry.getId(),
                entry.getLogId(),
                entry.getEventTimestamp(),
                entry.getServiceName(),
                entry.getEnvironment(),
                entry.getRegion(),
                entry.getStatus(),
                entry.getSeverity(),
                entry.getLatencyMs(),
                entry.getThroughputRps(),
                entry.getCpuUtilization(),
                entry.getMemoryUtilization(),
                entry.getErrorRate(),
                entry.getComplianceStatus(),
                entry.getComplianceControl(),
                entry.getComplianceDetails(),
                entry.getRemediationAction(),
                entry.getCategory(),
                entry.getResourceId(),
                entry.getOwner(),
                entry.getSource(),
                entry.isFlagged(),
                tags,
                suggestions);
    }

    private Map<OffsetDateTime, List<LogEntry>> bucketize(List<LogEntry> entries, int bucketMinutes) {
        if (bucketMinutes <= 0) {
            bucketMinutes = 15;
        }
        int bucket = Math.max(bucketMinutes, 5);
        Map<OffsetDateTime, List<LogEntry>> grouped = new TreeMap<>();
        for (LogEntry entry : entries) {
            OffsetDateTime timestamp = entry.getEventTimestamp();
            OffsetDateTime key = timestamp
                    .minusMinutes(timestamp.getMinute() % bucket)
                    .truncatedTo(ChronoUnit.MINUTES);
            grouped.computeIfAbsent(key, ignored -> new java.util.ArrayList<>()).add(entry);
        }
        return grouped;
    }

    private double percentile(DoubleStream stream, double percentile) {
        double[] sorted = stream.sorted().toArray();
        if (sorted.length == 0) {
            return 0.0;
        }
        double position = percentile * (sorted.length - 1);
        int lower = (int) Math.floor(position);
        int upper = (int) Math.ceil(position);
        if (lower == upper) {
            return sorted[lower];
        }
        double weight = position - lower;
        return sorted[lower] * (1 - weight) + sorted[upper] * weight;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
