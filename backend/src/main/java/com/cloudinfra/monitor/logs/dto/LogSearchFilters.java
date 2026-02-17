package com.cloudinfra.monitor.logs.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record LogSearchFilters(
        String serviceName,
        String environment,
        String region,
        List<String> severities,
        List<String> complianceStatuses,
        OffsetDateTime from,
        OffsetDateTime to,
        Boolean flagged
) {}
