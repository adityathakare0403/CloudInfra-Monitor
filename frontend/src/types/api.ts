export type Role = 'ADMIN' | 'ANALYST' | 'VIEWER';

export interface LoginResponse {
  token: string;
  refreshToken: string;
  expiresAt: string;
  roles: Role[];
}

export interface TokenRefreshResponse {
  token: string;
  expiresAt: string;
}

export interface LogEntry {
  id: string;
  logId: string;
  eventTimestamp: string;
  serviceName: string;
  environment: string;
  region: string;
  status: string;
  severity: string;
  latencyMs: number;
  throughputRps: number;
  cpuUtilization: number;
  memoryUtilization: number;
  errorRate: number;
  complianceStatus: string;
  complianceControl: string | null;
  complianceDetails: string | null;
  remediationAction: string | null;
  category: string | null;
  resourceId: string | null;
  owner: string | null;
  source: string | null;
  flagged: boolean;
  tags: string[];
  remediationSuggestions: string[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export interface MetricsOverviewResponse {
  totalLogs: number;
  activeAlerts: number;
  averageLatencyMs: number;
  ninetyFifthLatencyMs: number;
  ninetyNinthLatencyMs: number;
  complianceBreakdown: Record<string, number>;
  severityBreakdown: Record<string, number>;
  uniqueServices: number;
}

export interface LatencyTimeseriesPoint {
  bucketStart: string;
  p95LatencyMs: number;
  p99LatencyMs: number;
  averageLatencyMs: number;
}

export interface ThroughputTimeseriesPoint {
  bucketStart: string;
  averageThroughputRps: number;
  errorRate: number;
}

export interface AlertSummary {
  id: string;
  serviceName: string;
  environment: string;
  severity: string;
  complianceStatus: string;
  latencyMs: number;
  remediationAction: string | null;
  remediationSuggestions: string[];
  eventTimestamp: string;
}

export interface FilterMetadataResponse {
  services: string[];
  environments: string[];
  regions: string[];
  severities: string[];
  complianceStatuses: string[];
}

export interface LogsQueryParams {
  page?: number;
  size?: number;
  serviceName?: string;
  environment?: string;
  region?: string;
  severities?: string[];
  complianceStatuses?: string[];
  from?: string;
  to?: string;
  flagged?: boolean;
}
