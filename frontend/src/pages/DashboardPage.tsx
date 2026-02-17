import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import dayjs from 'dayjs';
import {
  fetchLatencyTrend,
  fetchOverview,
  fetchRecentAlerts,
  fetchThroughputTrend,
} from '../api/logs';
import { MetricCard } from '../components/MetricCard';
import { TrendChart } from '../components/TrendChart';
import type {
  AlertSummary,
  LatencyTimeseriesPoint,
  LogsQueryParams,
  MetricsOverviewResponse,
  ThroughputTimeseriesPoint,
} from '../types/api';

const numberFormatter = new Intl.NumberFormat('en-US');
const latencyFormatter = new Intl.NumberFormat('en-US', { maximumFractionDigits: 1 });
const percentageFormatter = new Intl.NumberFormat('en-US', { maximumFractionDigits: 2 });

const rangeOptions = [
  { label: 'Last 1 hour', minutes: 60 },
  { label: 'Last 6 hours', minutes: 360 },
  { label: 'Last 12 hours', minutes: 720 },
  { label: 'Last 24 hours', minutes: 1440 },
];

function buildFilters(minutes: number): LogsQueryParams {
  const to = dayjs();
  return {
    from: to.subtract(minutes, 'minute').toISOString(),
    to: to.toISOString(),
  };
}

function bucketSizeForRange(minutes: number): number {
  if (minutes <= 60) {
    return 5;
  }
  if (minutes <= 360) {
    return 15;
  }
  if (minutes <= 720) {
    return 30;
  }
  return 60;
}

export function DashboardPage() {
  const [selectedRange, setSelectedRange] = useState(rangeOptions[1].minutes);

  const filters = useMemo(() => buildFilters(selectedRange), [selectedRange]);
  const bucketMinutes = useMemo(() => bucketSizeForRange(selectedRange), [selectedRange]);

  const { data: overview, isLoading: isOverviewLoading } = useQuery<MetricsOverviewResponse>({
    queryKey: ['metrics', 'overview', filters],
    queryFn: () => fetchOverview(filters),
  });

  const { data: latencyTrend = [] } = useQuery<LatencyTimeseriesPoint[]>({
    queryKey: ['metrics', 'latency', filters, bucketMinutes],
    queryFn: () => fetchLatencyTrend({ ...filters, bucketMinutes }),
  });

  const { data: throughputTrend = [] } = useQuery<ThroughputTimeseriesPoint[]>({
    queryKey: ['metrics', 'throughput', filters, bucketMinutes],
    queryFn: () => fetchThroughputTrend({ ...filters, bucketMinutes }),
  });

  const { data: recentAlerts = [] } = useQuery<AlertSummary[]>({
    queryKey: ['metrics', 'alerts'],
    queryFn: () => fetchRecentAlerts(5),
  });

  return (
    <div className="page-grid">
      <section className="panel">
        <header className="panel__header">
          <h2>Key Metrics</h2>
        </header>
        <div className="panel__body">
          <div className="filter-bar">
            {rangeOptions.map((option) => (
              <button
                key={option.minutes}
                className={`button button--ghost range-chip${selectedRange === option.minutes ? ' range-chip--active' : ''}`}
                onClick={() => setSelectedRange(option.minutes)}
              >
                {option.label}
              </button>
            ))}
          </div>
          <div className="metric-grid" style={{ marginTop: '1.5rem' }}>
            <MetricCard
              label="Total Logs"
              value={isOverviewLoading ? '—' : numberFormatter.format(overview?.totalLogs ?? 0)}
              accent="neutral"
            />
            <MetricCard
              label="Active Alerts"
              value={isOverviewLoading ? '—' : numberFormatter.format(overview?.activeAlerts ?? 0)}
              accent="danger"
            />
            <MetricCard
              label="Services"
              value={isOverviewLoading ? '—' : numberFormatter.format(overview?.uniqueServices ?? 0)}
              accent="primary"
            />
            <MetricCard
              label="Avg Latency"
              value={
                isOverviewLoading
                  ? '—'
                  : `${latencyFormatter.format(overview?.averageLatencyMs ?? 0)} ms`
              }
              accent="warning"
            />
            <MetricCard
              label="P95 Latency"
              value={
                isOverviewLoading
                  ? '—'
                  : `${latencyFormatter.format(overview?.ninetyFifthLatencyMs ?? 0)} ms`
              }
            />
            <MetricCard
              label="P99 Latency"
              value={
                isOverviewLoading
                  ? '—'
                  : `${latencyFormatter.format(overview?.ninetyNinthLatencyMs ?? 0)} ms`
              }
            />
          </div>
        </div>
      </section>

      <div className="page-grid" style={{ gridTemplateColumns: '2fr 1fr' }}>
        <TrendChart
          title="Latency Trend"
          data={latencyTrend}
          lines={[
            { dataKey: 'averageLatencyMs', name: 'Average', color: '#38bdf8' },
            { dataKey: 'p95LatencyMs', name: 'P95', color: '#facc15' },
            { dataKey: 'p99LatencyMs', name: 'P99', color: '#f87171' },
          ]}
          xKey="bucketStart"
          valueFormatter={(value) => `${latencyFormatter.format(value)} ms`}
        />

        <TrendChart
          title="Throughput & Error Rate"
          data={throughputTrend}
          lines={[
            { dataKey: 'averageThroughputRps', name: 'Throughput (rps)', color: '#34d399' },
            { dataKey: 'errorRate', name: 'Error Rate', color: '#f87171' },
          ]}
          xKey="bucketStart"
          valueFormatter={(value) =>
            value <= 1 ? `${percentageFormatter.format(value * 100)}%` : numberFormatter.format(value)
          }
        />
      </div>

      <section className="panel">
        <header className="panel__header">
          <h2>Recent Alerts</h2>
        </header>
        <div className="panel__body">
          {recentAlerts.length === 0 ? (
            <div className="empty-state">No active alerts in this period.</div>
          ) : (
            <div className="alert-list">
              {recentAlerts.map((alert) => (
                <article key={alert.id} className="alert-card">
                  <header style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                    <strong>
                      {alert.serviceName} · {alert.environment}
                    </strong>
                    <span>{dayjs(alert.eventTimestamp).format('MMM D, HH:mm')}</span>
                  </header>
                  <p>
                    Severity: {alert.severity} · Compliance: {alert.complianceStatus} · Latency:{' '}
                    {latencyFormatter.format(alert.latencyMs)} ms
                  </p>
                  {alert.remediationAction && (
                    <p style={{ marginTop: '0.6rem' }}>Recommended: {alert.remediationAction}</p>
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
