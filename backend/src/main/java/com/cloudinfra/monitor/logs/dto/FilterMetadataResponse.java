package com.cloudinfra.monitor.logs.dto;

import java.util.List;

public record FilterMetadataResponse(
        List<String> services,
        List<String> environments,
        List<String> regions,
        List<String> severities,
        List<String> complianceStatuses
) {}
