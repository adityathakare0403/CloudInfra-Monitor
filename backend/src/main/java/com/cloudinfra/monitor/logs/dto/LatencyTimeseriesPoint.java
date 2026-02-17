package com.cloudinfra.monitor.logs.dto;

import java.time.OffsetDateTime;

public record LatencyTimeseriesPoint(OffsetDateTime bucketStart, double p95LatencyMs, double p99LatencyMs, double averageLatencyMs) {}
