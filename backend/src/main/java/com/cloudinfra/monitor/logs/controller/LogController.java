package com.cloudinfra.monitor.logs.controller;

import com.cloudinfra.monitor.common.api.PageResponse;
import com.cloudinfra.monitor.logs.dto.BulkLogIngestRequest;
import com.cloudinfra.monitor.logs.dto.FilterMetadataResponse;
import com.cloudinfra.monitor.logs.dto.LogEntryResponse;
import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.service.LogAnalyticsService;
import com.cloudinfra.monitor.logs.service.LogIngestionService;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogController {
    private final LogAnalyticsService analyticsService;
    private final LogIngestionService ingestionService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public PageResponse<LogEntryResponse> findLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String environment,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) List<String> severities,
            @RequestParam(required = false) List<String> complianceStatuses,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Boolean flagged
    ) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(size, 100), Sort.by(Sort.Direction.DESC, "eventTimestamp"));
        LogSearchFilters filters = new LogSearchFilters(serviceName, environment, region, severities, complianceStatuses, from, to, flagged);
        return analyticsService.findLogs(filters, pageable);
    }

    @PostMapping("/ingest")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST')")
    public ResponseEntity<Void> ingest(@Valid @RequestBody BulkLogIngestRequest request) {
        ingestionService.ingestPayloads(request.logs());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/seed")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> seedDataset() {
        ingestionService.ingestSampleDatasetIfEmpty();
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/filters")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST','VIEWER')")
    public FilterMetadataResponse filters() {
        return analyticsService.filterMetadata();
    }
}
