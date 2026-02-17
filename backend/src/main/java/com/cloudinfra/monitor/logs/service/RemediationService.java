package com.cloudinfra.monitor.logs.service;

import com.cloudinfra.monitor.logs.model.LogEntry;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class RemediationService {
    public Set<String> buildSuggestions(LogEntry entry) {
        Set<String> suggestions = new LinkedHashSet<>();
        if (entry.getLatencyMs() > 500) {
            suggestions.add("Investigate downstream dependencies causing latency spikes and scale impacted services.");
        }
        if (entry.getErrorRate() > 0.05) {
            suggestions.add("Review recent deployments and rollback if error rate sustains above 5%.");
        }
        if (entry.getCpuUtilization() > 85) {
            suggestions.add("Increase compute capacity or optimize workload to reduce CPU saturation.");
        }
        if (entry.getMemoryUtilization() > 85) {
            suggestions.add("Trigger garbage collection analysis and right-size memory allocations.");
        }
        if ("VIOLATION".equalsIgnoreCase(entry.getComplianceStatus())) {
            suggestions.add("Escalate to compliance team and apply control remediation steps immediately.");
        }
        if (!StringUtils.hasText(entry.getRemediationAction())) {
            suggestions.add("Document remediation plan within the incident ticket for audit traceability.");
        }
        return suggestions;
    }
}
