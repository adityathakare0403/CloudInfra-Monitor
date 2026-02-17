package com.cloudinfra.monitor.logs.repository;

import com.cloudinfra.monitor.logs.model.LogEntry;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface LogEntryRepository extends JpaRepository<LogEntry, UUID>, JpaSpecificationExecutor<LogEntry> {
    boolean existsByLogId(String logId);

    Optional<LogEntry> findByLogId(String logId);

    @Query("SELECT COUNT(l) FROM LogEntry l WHERE l.eventTimestamp BETWEEN :from AND :to")
    long countBetween(OffsetDateTime from, OffsetDateTime to);

    @Query("SELECT AVG(l.latencyMs) FROM LogEntry l WHERE l.eventTimestamp BETWEEN :from AND :to")
    Double averageLatencyBetween(OffsetDateTime from, OffsetDateTime to);

    @Query("SELECT l FROM LogEntry l WHERE l.flagged = true ORDER BY l.eventTimestamp DESC")
    Page<LogEntry> findFlagged(Pageable pageable);

    @Query("SELECT DISTINCT l.serviceName FROM LogEntry l")
    List<String> findDistinctServiceNames();

    @Query("SELECT DISTINCT l.environment FROM LogEntry l")
    List<String> findDistinctEnvironments();

    @Query("SELECT DISTINCT l.region FROM LogEntry l")
    List<String> findDistinctRegions();
}
