package com.cloudinfra.monitor.common.api;

import java.time.Instant;
import java.util.List;

public record ApiError(int status, String error, String message, String path, Instant timestamp, List<FieldViolation> violations) {
    public record FieldViolation(String field, String message) {}
}
