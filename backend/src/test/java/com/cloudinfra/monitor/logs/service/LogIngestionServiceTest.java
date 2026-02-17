package com.cloudinfra.monitor.logs.service;

import com.cloudinfra.monitor.logs.dto.LogIngestPayload;
import com.cloudinfra.monitor.logs.model.LogEntry;
import com.cloudinfra.monitor.logs.repository.LogEntryRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogIngestionServiceTest {
    @Autowired
    private LogIngestionService ingestionService;

    @Autowired
    private LogEntryRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void shouldIngestPayloadsAndComputeSuggestions() {
        LogIngestPayload payload = new LogIngestPayload(
                "test-log-1",
                OffsetDateTime.now(),
                "billing-api",
                "prod",
                "us-east-1",
                "ERROR",
                "HIGH",
                720.0,
                120.0,
                90.0,
                80.0,
                0.08,
                "VIOLATION",
                "PCI-DSS-3.5",
                "Encryption key rotation overdue",
                "Rotate keys within 24 hours",
                "payments",
                "payment-vm-9",
                "platform",
                "test-suite",
                Set.of("pci", "latency"));

        ingestionService.ingestPayloads(List.of(payload));

        List<LogEntry> entries = repository.findAll();
        assertThat(entries).hasSize(1);
        LogEntry entry = entries.get(0);
        assertThat(entry.isFlagged()).isTrue();
        assertThat(entry.getRemediationSuggestions()).isNotEmpty();
        assertThat(entry.getTags()).contains("pci");
    }

    @Test
    void shouldSeedSampleDatasetWhenEmpty() {
        ingestionService.ingestSampleDatasetIfEmpty();
        long count = repository.count();
        assertThat(count).isGreaterThanOrEqualTo(10_000);
    }
}
