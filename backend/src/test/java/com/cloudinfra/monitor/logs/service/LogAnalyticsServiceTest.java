package com.cloudinfra.monitor.logs.service;

import com.cloudinfra.monitor.logs.dto.LatencyTimeseriesPoint;
import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.dto.MetricsOverviewResponse;
import com.cloudinfra.monitor.logs.dto.ThroughputTimeseriesPoint;
import com.cloudinfra.monitor.logs.repository.LogEntryRepository;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LogAnalyticsServiceTest {
    @Autowired
    private LogAnalyticsService analyticsService;

    @Autowired
    private LogIngestionService ingestionService;

    @Autowired
    private LogEntryRepository repository;

    @BeforeAll
    void setup() {
        if (repository.count() == 0) {
            ingestionService.ingestSampleDatasetIfEmpty();
        }
    }

    @Test
    void overviewShouldProvideAggregateMetrics() {
        LogSearchFilters filters = new LogSearchFilters(null, null, null, null, null, null, null, null);
        MetricsOverviewResponse response = analyticsService.overview(filters);
        assertThat(response.totalLogs()).isGreaterThanOrEqualTo(10_000);
        assertThat(response.complianceBreakdown()).isNotEmpty();
        assertThat(response.severityBreakdown()).isNotEmpty();
    }

    @Test
    void trendsShouldReturnBuckets() {
        OffsetDateTime now = OffsetDateTime.now();
        LogSearchFilters filters = new LogSearchFilters(null, null, null, Collections.emptyList(), Collections.emptyList(), now.minusHours(6), now, null);
        List<LatencyTimeseriesPoint> latencyPoints = analyticsService.latencyTrend(filters, 30);
        List<ThroughputTimeseriesPoint> throughputPoints = analyticsService.throughputTrend(filters, 30);
        assertThat(latencyPoints).isNotEmpty();
        assertThat(throughputPoints).isNotEmpty();
    }
}
