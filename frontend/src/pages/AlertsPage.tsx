import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import dayjs from 'dayjs';
import { fetchRecentAlerts } from '../api/logs';
import type { AlertSummary } from '../types/api';

interface AlertFilters {
  severity: string;
  environment: string;
  complianceStatus: string;
}

const limitOptions = [10, 20, 30, 40, 50];

export function AlertsPage() {
  const [limit, setLimit] = useState<number>(20);
  const [filters, setFilters] = useState<AlertFilters>({ severity: '', environment: '', complianceStatus: '' });

  const { data: alerts = [], isLoading } = useQuery<AlertSummary[]>({
    queryKey: ['alerts', limit],
    queryFn: () => fetchRecentAlerts(limit),
    refetchInterval: 60_000,
  });

  const filteredAlerts = useMemo(() => {
    return alerts.filter((alert) => {
      if (filters.severity && alert.severity !== filters.severity) {
        return false;
      }
      if (filters.environment && alert.environment !== filters.environment) {
        return false;
      }
      if (filters.complianceStatus && alert.complianceStatus !== filters.complianceStatus) {
        return false;
      }
      return true;
    });
  }, [alerts, filters]);

  const severities = useMemo(
    () => Array.from(new Set(alerts.map((alert) => alert.severity))).sort(),
    [alerts],
  );
  const environments = useMemo(
    () => Array.from(new Set(alerts.map((alert) => alert.environment))).sort(),
    [alerts],
  );
  const complianceStatuses = useMemo(
    () => Array.from(new Set(alerts.map((alert) => alert.complianceStatus))).sort(),
    [alerts],
  );

  return (
    <div className="page-grid" style={{ gap: '1.5rem' }}>
      <section className="panel">
        <header className="panel__header">
          <h2>Active Alerts</h2>
        </header>
        <div className="panel__body">
          <div className="filter-bar">
            <label>
              Limit
              <select value={limit} onChange={(event) => setLimit(Number(event.target.value))}>
                {limitOptions.map((option) => (
                  <option key={option} value={option}>
                    Last {option}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Severity
              <select
                value={filters.severity}
                onChange={(event) => setFilters((prev) => ({ ...prev, severity: event.target.value }))}
              >
                <option value="">All</option>
                {severities.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Environment
              <select
                value={filters.environment}
                onChange={(event) => setFilters((prev) => ({ ...prev, environment: event.target.value }))}
              >
                <option value="">All</option>
                {environments.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Compliance
              <select
                value={filters.complianceStatus}
                onChange={(event) => setFilters((prev) => ({ ...prev, complianceStatus: event.target.value }))}
              >
                <option value="">All</option>
                {complianceStatuses.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
            </label>
            <div className="filter-bar__actions">
              <button
                className="button button--ghost"
                type="button"
                onClick={() => setFilters({ severity: '', environment: '', complianceStatus: '' })}
              >
                Clear Filters
              </button>
            </div>
          </div>

          {isLoading ? (
            <div className="empty-state">Loading alerts…</div>
          ) : filteredAlerts.length === 0 ? (
            <div className="empty-state">No alerts match the selected filters.</div>
          ) : (
            <div className="alert-list">
              {filteredAlerts.map((alert) => (
                <article key={alert.id} className="alert-card">
                  <header style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.6rem' }}>
                    <div>
                      <strong>
                        {alert.serviceName} · {alert.environment}
                      </strong>
                      <p style={{ marginTop: '0.25rem' }}>Severity {alert.severity}</p>
                    </div>
                    <span>{dayjs(alert.eventTimestamp).format('MMM D, HH:mm')}</span>
                  </header>
                  <p>Compliance status: {alert.complianceStatus}</p>
                  <p style={{ marginTop: '0.5rem' }}>
                    Latency: {alert.latencyMs.toFixed(1)} ms · Suggested: {alert.remediationAction ?? 'Check runbook'}
                  </p>
                  {alert.remediationSuggestions.length > 0 && (
                    <ul style={{ marginTop: '0.75rem', paddingLeft: '1.2rem' }}>
                      {alert.remediationSuggestions.map((suggestion) => (
                        <li key={suggestion}>{suggestion}</li>
                      ))}
                    </ul>
                  )}
                </article>
              ))}
            </div>
          )}
        </div>
      </section>
    </div>
  );
}
