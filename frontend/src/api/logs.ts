import api from './client';
import type {
  AlertSummary,
  FilterMetadataResponse,
  LatencyTimeseriesPoint,
  LogsQueryParams,
  MetricsOverviewResponse,
  PageResponse,
  ThroughputTimeseriesPoint,
  LogEntry,
} from '../types/api';

export async function fetchLogs(params: LogsQueryParams): Promise<PageResponse<LogEntry>> {
  const { data } = await api.get<PageResponse<LogEntry>>('/logs', { params });
  return data;
}

export async function fetchOverview(filters: LogsQueryParams): Promise<MetricsOverviewResponse> {
  const { data } = await api.get<MetricsOverviewResponse>('/metrics/overview', { params: filters });
  return data;
}

export async function fetchLatencyTrend(filters: LogsQueryParams & { bucketMinutes?: number }): Promise<LatencyTimeseriesPoint[]> {
  const { data } = await api.get<LatencyTimeseriesPoint[]>('/metrics/latency', { params: filters });
  return data;
}

export async function fetchThroughputTrend(filters: LogsQueryParams & { bucketMinutes?: number }): Promise<ThroughputTimeseriesPoint[]> {
  const { data } = await api.get<ThroughputTimeseriesPoint[]>('/metrics/throughput', { params: filters });
  return data;
}

export async function fetchRecentAlerts(limit = 10): Promise<AlertSummary[]> {
  const { data } = await api.get<AlertSummary[]>('/metrics/alerts', { params: { limit } });
  return data;
}

export async function fetchFilterMetadata(): Promise<FilterMetadataResponse> {
  const { data } = await api.get<FilterMetadataResponse>('/logs/filters');
  return data;
}
