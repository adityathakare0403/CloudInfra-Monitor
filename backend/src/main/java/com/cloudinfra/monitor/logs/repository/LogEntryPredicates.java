package com.cloudinfra.monitor.logs.repository;

import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.model.LogEntry;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import org.springframework.util.CollectionUtils;

final class LogEntryPredicates {
    private LogEntryPredicates() {
    }

    static List<Predicate> build(Root<LogEntry> root, CriteriaBuilder cb, LogSearchFilters filters) {
        List<Predicate> predicates = new ArrayList<>();
        if (filters == null) {
            return predicates;
        }
        if (filters.serviceName() != null && !filters.serviceName().isBlank()) {
            predicates.add(cb.equal(root.get("serviceName"), filters.serviceName()));
        }
        if (filters.environment() != null && !filters.environment().isBlank()) {
            predicates.add(cb.equal(root.get("environment"), filters.environment()));
        }
        if (filters.region() != null && !filters.region().isBlank()) {
            predicates.add(cb.equal(root.get("region"), filters.region()));
        }
        if (!CollectionUtils.isEmpty(filters.severities())) {
            predicates.add(root.get("severity").in(filters.severities()));
        }
        if (!CollectionUtils.isEmpty(filters.complianceStatuses())) {
            predicates.add(root.get("complianceStatus").in(filters.complianceStatuses()));
        }
        if (filters.from() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("eventTimestamp"), filters.from()));
        }
        if (filters.to() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("eventTimestamp"), filters.to()));
        }
        if (filters.flagged() != null) {
            predicates.add(cb.equal(root.get("flagged"), filters.flagged()));
        }
        return predicates;
    }
}
