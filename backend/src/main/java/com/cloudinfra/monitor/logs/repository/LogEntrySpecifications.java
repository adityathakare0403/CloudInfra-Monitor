package com.cloudinfra.monitor.logs.repository;

import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.model.LogEntry;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.util.List;

public final class LogEntrySpecifications {
    private LogEntrySpecifications() {
    }

    public static Specification<LogEntry> withFilters(LogSearchFilters filters) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = LogEntryPredicates.build(root, criteriaBuilder, filters);
            query.orderBy(criteriaBuilder.desc(root.get("eventTimestamp")));
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
