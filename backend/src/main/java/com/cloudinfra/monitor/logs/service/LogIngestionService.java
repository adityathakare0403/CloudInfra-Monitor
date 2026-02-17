package com.cloudinfra.monitor.logs.service;

import com.cloudinfra.monitor.logs.dto.LogIngestPayload;
import com.cloudinfra.monitor.logs.model.LogEntry;
import com.cloudinfra.monitor.logs.repository.LogEntryRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class LogIngestionService {
    private static final int BATCH_SIZE = 500;

    private final LogEntryRepository repository;
    private final ObjectMapper objectMapper;
    private final RemediationService remediationService;
    private final ResourceLoader resourceLoader;

    @Value("${app.ingestion.sample-file}")
    private String sampleFile;

    @Transactional
    public void ingestPayloads(List<LogIngestPayload> payloads) {
        if (CollectionUtils.isEmpty(payloads)) {
            return;
        }
        List<LogEntry> buffer = new ArrayList<>(BATCH_SIZE);
        for (LogIngestPayload payload : payloads) {
            repository.findByLogId(payload.logId())
                    .ifPresentOrElse(existing -> updateEntity(existing, payload),
                            () -> buffer.add(toEntity(payload)));
            if (buffer.size() == BATCH_SIZE) {
                repository.saveAll(buffer);
                buffer.clear();
            }
        }
        if (!buffer.isEmpty()) {
            repository.saveAll(buffer);
            buffer.clear();
        }
    }

    @Transactional
    public void ingestSampleDatasetIfEmpty() {
        if (repository.count() > 0) {
            return;
        }
        Resource resource = resourceLoader.getResource(sampleFile);
        if (!resource.exists()) {
            log.warn("Sample dataset not found at {}", sampleFile);
            return;
        }
        List<LogEntry> entries = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!StringUtils.hasText(line)) {
                    continue;
                }
                try {
                    JsonNode node = objectMapper.readTree(line);
                    entries.add(fromJson(node, line));
                    if (entries.size() == BATCH_SIZE) {
                        repository.saveAll(entries);
                        entries.clear();
                    }
                } catch (JsonProcessingException e) {
                    log.warn("Skipping invalid log payload: {}", e.getMessage());
                }
            }
            if (!entries.isEmpty()) {
                repository.saveAll(entries);
            }
        } catch (IOException ioEx) {
            log.error("Failed to ingest sample dataset", ioEx);
        }
        long currentCount = repository.count();
        if (currentCount < 10_000) {
            int missing = (int) (10_000 - currentCount);
            List<LogEntry> synthetic = generateSyntheticEntries(missing);
            for (int i = 0; i < synthetic.size(); i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, synthetic.size());
                repository.saveAll(synthetic.subList(i, end));
            }
            log.info("Generated {} synthetic log entries to reach 10k dataset", missing);
        }
        log.info("Seeded sample dataset from {}", sampleFile);
    }

    private LogEntry toEntity(LogIngestPayload payload) {
        LogEntry entry = LogEntry.builder()
                .logId(payload.logId())
                .eventTimestamp(payload.timestamp())
                .serviceName(payload.serviceName())
                .environment(payload.environment())
                .region(payload.region())
                .status(payload.status())
                .severity(payload.severity())
                .latencyMs(payload.latencyMs())
                .throughputRps(payload.throughputRps())
                .cpuUtilization(payload.cpuUtilization())
                .memoryUtilization(payload.memoryUtilization())
                .errorRate(payload.errorRate())
                .complianceStatus(payload.complianceStatus())
                .complianceControl(payload.complianceControl())
                .complianceDetails(payload.complianceDetails())
                .remediationAction(payload.remediationAction())
                .category(payload.category())
                .resourceId(payload.resourceId())
                .owner(payload.owner())
                .source(payload.source())
                .rawPayload(writePayloadAsString(payload))
                .tags(payload.tags() == null ? Set.of() : new LinkedHashSet<>(payload.tags()))
                .build();
        entry.setFlagged(shouldFlag(entry));
        entry.setRemediationSuggestions(remediationService.buildSuggestions(entry));
        return entry;
    }

    private void updateEntity(LogEntry entry, LogIngestPayload payload) {
        entry.setEventTimestamp(payload.timestamp());
        entry.setServiceName(payload.serviceName());
        entry.setEnvironment(payload.environment());
        entry.setRegion(payload.region());
        entry.setStatus(payload.status());
        entry.setSeverity(payload.severity());
        entry.setLatencyMs(payload.latencyMs());
        entry.setThroughputRps(payload.throughputRps());
        entry.setCpuUtilization(payload.cpuUtilization());
        entry.setMemoryUtilization(payload.memoryUtilization());
        entry.setErrorRate(payload.errorRate());
        entry.setComplianceStatus(payload.complianceStatus());
        entry.setComplianceControl(payload.complianceControl());
        entry.setComplianceDetails(payload.complianceDetails());
        entry.setRemediationAction(payload.remediationAction());
        entry.setCategory(payload.category());
        entry.setResourceId(payload.resourceId());
        entry.setOwner(payload.owner());
        entry.setSource(payload.source());
        entry.setRawPayload(writePayloadAsString(payload));
        entry.setFlagged(shouldFlag(entry));
        entry.setTags(payload.tags() == null ? Set.of() : new LinkedHashSet<>(payload.tags()));
        entry.setRemediationSuggestions(remediationService.buildSuggestions(entry));
    }

    private LogEntry fromJson(JsonNode node, String rawPayload) {
        LogEntry entry = LogEntry.builder()
                .logId(node.path("logId").asText())
                .eventTimestamp(parseTimestamp(node.path("timestamp").asText()))
                .serviceName(node.path("serviceName").asText())
                .environment(node.path("environment").asText())
                .region(node.path("region").asText())
                .status(node.path("status").asText())
                .severity(node.path("severity").asText())
                .latencyMs(node.path("latencyMs").asDouble())
                .throughputRps(node.path("throughputRps").asDouble())
                .cpuUtilization(node.path("cpuUtilization").asDouble())
                .memoryUtilization(node.path("memoryUtilization").asDouble())
                .errorRate(node.path("errorRate").asDouble())
                .complianceStatus(node.path("complianceStatus").asText())
                .complianceControl(node.path("complianceControl").asText(null))
                .complianceDetails(node.path("complianceDetails").asText(null))
                .remediationAction(node.path("remediationAction").asText(null))
                .category(node.path("category").asText(null))
                .resourceId(node.path("resourceId").asText(null))
                .owner(node.path("owner").asText(null))
                .source(node.path("source").asText(null))
                .rawPayload(rawPayload)
                .tags(parseTags(node.path("tags")))
                .build();
        entry.setFlagged(shouldFlag(entry));
        entry.setRemediationSuggestions(remediationService.buildSuggestions(entry));
        return entry;
    }

    private OffsetDateTime parseTimestamp(String value) {
        return StringUtils.hasText(value) ? OffsetDateTime.parse(value) : OffsetDateTime.now();
    }

    private Set<String> parseTags(JsonNode tagsNode) {
        if (tagsNode == null || !tagsNode.isArray()) {
            return Set.of();
        }
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        tagsNode.forEach(node -> tags.add(node.asText()));
        return tags;
    }

    private boolean shouldFlag(LogEntry entry) {
        return entry.getSeverity().equalsIgnoreCase("HIGH")
                || entry.getSeverity().equalsIgnoreCase("CRITICAL")
                || entry.getLatencyMs() > 500
                || "VIOLATION".equalsIgnoreCase(entry.getComplianceStatus())
                || entry.getErrorRate() > 0.05;
    }

    private String writePayloadAsString(LogIngestPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            return "";
        }
    }

    private List<LogEntry> generateSyntheticEntries(int count) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String[] services = {"billing-api", "inventory-service", "compliance-engine", "edge-gateway", "reporting-job"};
        String[] environments = {"prod", "stage"};
        String[] regions = {"us-east-1", "us-west-2", "eu-central-1"};
        String[] severities = {"LOW", "MEDIUM", "HIGH", "CRITICAL"};
        String[] complianceStatuses = {"COMPLIANT", "WARNING", "VIOLATION"};
        List<LogEntry> generated = new ArrayList<>(count);
        OffsetDateTime base = OffsetDateTime.now().minusHours(24);
        for (int i = 0; i < count; i++) {
            String service = services[random.nextInt(services.length)];
            String environment = environments[random.nextInt(environments.length)];
            String region = regions[random.nextInt(regions.length)];
            String severity = severities[random.nextInt(severities.length)];
            String compliance = complianceStatuses[random.nextInt(complianceStatuses.length)];
            double latency = switch (severity) {
                case "CRITICAL" -> random.nextDouble(800, 1500);
                case "HIGH" -> random.nextDouble(500, 800);
                case "MEDIUM" -> random.nextDouble(200, 500);
                default -> random.nextDouble(50, 200);
            };
            double throughput = random.nextDouble(50, 500);
            double cpu = random.nextDouble(40, 95);
            double memory = random.nextDouble(40, 95);
            double errorRate = severity.equals("CRITICAL") ? random.nextDouble(0.05, 0.15) : random.nextDouble(0.0, 0.08);
            OffsetDateTime timestamp = base.plusMinutes(random.nextInt(0, 24 * 60));
            LogEntry entry = LogEntry.builder()
                    .logId("synthetic-" + UUID.randomUUID())
                    .eventTimestamp(timestamp)
                    .serviceName(service)
                    .environment(environment)
                    .region(region)
                    .status(errorRate > 0.08 ? "ERROR" : "SUCCESS")
                    .severity(severity)
                    .latencyMs(latency)
                    .throughputRps(throughput)
                    .cpuUtilization(cpu)
                    .memoryUtilization(memory)
                    .errorRate(errorRate)
                    .complianceStatus(compliance)
                    .complianceControl("CTRL-" + (100 + random.nextInt(20)))
                    .complianceDetails(compliance.equals("VIOLATION") ? "Control drift detected" : "")
                    .remediationAction(compliance.equals("VIOLATION") ? "Apply remediation playbook" : "")
                    .category("synthetic")
                    .resourceId("res-" + random.nextInt(1000, 9999))
                    .owner("platform-observability")
                    .source("synthetic-generator")
                    .rawPayload("{}").build();
            entry.setFlagged(shouldFlag(entry));
            entry.setRemediationSuggestions(remediationService.buildSuggestions(entry));
            generated.add(entry);
        }
        return generated;
    }
}
