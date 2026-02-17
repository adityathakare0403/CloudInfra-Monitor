package com.cloudinfra.monitor.logs.dto;

import java.time.OffsetDateTime;

public record ThroughputTimeseriesPoint(OffsetDateTime bucketStart, double averageThroughputRps, double errorRate) {}
