package com.cloudinfra.monitor.logs.repository;

import com.cloudinfra.monitor.logs.dto.LogSearchFilters;
import com.cloudinfra.monitor.logs.model.LogEntry;
import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class LogEntryQueryRepository {
    @PersistenceContext
    private EntityManager entityManager;

    public MetricsAggregation aggregateMetrics(LogSearchFilters filters) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Tuple> aggregateQuery = cb.createTupleQuery();
        Root<LogEntry> aggregateRoot = aggregateQuery.from(LogEntry.class);
        List<Predicate> predicates = LogEntryPredicates.build(aggregateRoot, cb, filters);

        Expression<Long> totalExpr = cb.count(aggregateRoot);
        Expression<Long> flaggedExpr = cb.sum(cb.<Long>selectCase()
            .when(cb.isTrue(aggregateRoot.get("flagged")), cb.literal(1L))
            .otherwise(cb.literal(0L)));
        Expression<Double> avgLatencyExpr = cb.avg(aggregateRoot.get("latencyMs"));
        Expression<Long> uniqueServicesExpr = cb.countDistinct(aggregateRoot.get("serviceName"));

        aggregateQuery.multiselect(
                totalExpr.alias("totalLogs"),
                flaggedExpr.alias("flaggedLogs"),
                avgLatencyExpr.alias("averageLatency"),
                uniqueServicesExpr.alias("uniqueServices"));
        if (!predicates.isEmpty()) {
            aggregateQuery.where(predicates.toArray(new Predicate[0]));
        }

        Tuple tuple = entityManager.createQuery(aggregateQuery).getSingleResult();
        long totalLogs = tuple.get("totalLogs", Long.class);
        long flaggedLogs = valueOrZero(tuple.get("flaggedLogs", Long.class));
        double averageLatency = valueOrZero(tuple.get("averageLatency", Double.class));
        long uniqueServices = tuple.get("uniqueServices", Long.class);

        double p95Latency = totalLogs > 0 ? percentile(filters, 0.95, totalLogs) : 0.0;
        double p99Latency = totalLogs > 0 ? percentile(filters, 0.99, totalLogs) : 0.0;

        Map<String, Long> compliance = aggregateCategory(filters, "complianceStatus");
        Map<String, Long> severity = aggregateCategory(filters, "severity");

        return new MetricsAggregation(totalLogs, flaggedLogs, averageLatency, p95Latency, p99Latency, uniqueServices, compliance, severity);
    }

    private Map<String, Long> aggregateCategory(LogSearchFilters filters, String attribute) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Tuple> query = cb.createTupleQuery();
        Root<LogEntry> root = query.from(LogEntry.class);
        List<Predicate> predicates = LogEntryPredicates.build(root, cb, filters);

        Path<String> keyPath = root.get(attribute);
        Expression<Long> countExpr = cb.count(root);

        query.multiselect(keyPath.alias("key"), countExpr.alias("value"));
        if (!predicates.isEmpty()) {
            query.where(predicates.toArray(new Predicate[0]));
        }
        query.groupBy(keyPath);
        query.orderBy(cb.desc(countExpr), cb.asc(keyPath));

        return entityManager.createQuery(query).getResultList().stream()
                .filter(tuple -> tuple.get("key") != null)
                .collect(Collectors.toMap(
                        tuple -> tuple.get("key", String.class),
                        tuple -> tuple.get("value", Long.class),
                        Long::sum,
                        LinkedHashMap::new));
    }

    private double percentile(LogSearchFilters filters, double percentile, long total) {
        int index = (int) Math.floor((total - 1) * percentile);
        if (index < 0) {
            return 0.0;
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Double> query = cb.createQuery(Double.class);
        Root<LogEntry> root = query.from(LogEntry.class);
        List<Predicate> predicates = LogEntryPredicates.build(root, cb, filters);
        query.select(root.get("latencyMs"));
        if (!predicates.isEmpty()) {
            query.where(predicates.toArray(new Predicate[0]));
        }
        query.orderBy(cb.asc(root.get("latencyMs")));

        TypedQuery<Double> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult(index);
        typedQuery.setMaxResults(1);
        List<Double> result = typedQuery.getResultList();
        return result.isEmpty() ? 0.0 : valueOrZero(result.get(0));
    }

    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    private double valueOrZero(Double value) {
        return value == null ? 0.0 : value;
    }

    public record MetricsAggregation(
            long totalLogs,
            long flaggedLogs,
            double averageLatency,
            double percentile95Latency,
            double percentile99Latency,
            long uniqueServices,
            Map<String, Long> complianceBreakdown,
            Map<String, Long> severityBreakdown
    ) {
    }
}
