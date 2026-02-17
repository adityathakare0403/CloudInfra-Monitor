package com.cloudinfra.monitor.logs.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record BulkLogIngestRequest(
        @NotEmpty(message = "At least one log entry is required")
        @Valid
        List<LogIngestPayload> logs
) {}
