package com.cloudinfra.monitor.logs.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "log_entries",
        indexes = {
                @Index(name = "idx_log_event_timestamp", columnList = "event_timestamp"),
                @Index(name = "idx_log_service_environment", columnList = "service_name,environment"),
                @Index(name = "idx_log_severity", columnList = "severity"),
                @Index(name = "idx_log_compliance", columnList = "compliance_status")
        })
public class LogEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "log_id", nullable = false, unique = true, length = 64)
    private String logId;

    @Column(name = "event_timestamp", nullable = false)
    private OffsetDateTime eventTimestamp;

    @Column(name = "ingested_at", nullable = false)
    private OffsetDateTime ingestedAt;

    @Column(name = "service_name", nullable = false, length = 80)
    private String serviceName;

    @Column(name = "environment", nullable = false, length = 40)
    private String environment;

    @Column(name = "region", nullable = false, length = 40)
    private String region;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "severity", nullable = false, length = 24)
    private String severity;

    @Column(name = "latency_ms")
    private double latencyMs;

    @Column(name = "throughput_rps")
    private double throughputRps;

    @Column(name = "cpu_utilization")
    private double cpuUtilization;

    @Column(name = "memory_utilization")
    private double memoryUtilization;

    @Column(name = "error_rate")
    private double errorRate;

    @Column(name = "compliance_status", nullable = false, length = 32)
    private String complianceStatus;

    @Column(name = "compliance_control", length = 80)
    private String complianceControl;

    @Column(name = "compliance_details", length = 512)
    private String complianceDetails;

    @Column(name = "remediation_action", length = 512)
    private String remediationAction;

    @Column(name = "category", length = 64)
    private String category;

    @Column(name = "resource_id", length = 120)
    private String resourceId;

    @Column(name = "owner", length = 120)
    private String owner;

    @Column(name = "source", length = 80)
    private String source;

    @Column(name = "raw_payload", columnDefinition = "TEXT")
    private String rawPayload;

    @Builder.Default
    @Column(name = "flagged", nullable = false)
    private boolean flagged = false;

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "log_entry_tags", joinColumns = @JoinColumn(name = "log_entry_id"))
    @Column(name = "tag", length = 64)
    private Set<String> tags = new LinkedHashSet<>();

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "log_entry_suggestions", joinColumns = @JoinColumn(name = "log_entry_id"))
    @Column(name = "suggestion", length = 512)
    private Set<String> remediationSuggestions = new LinkedHashSet<>();

    @PrePersist
    void prePersist() {
        if (ingestedAt == null) {
            ingestedAt = OffsetDateTime.now();
        }
    }
}
