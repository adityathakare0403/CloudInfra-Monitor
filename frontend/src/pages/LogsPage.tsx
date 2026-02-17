import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import dayjs from 'dayjs';
import { fetchFilterMetadata, fetchLogs } from '../api/logs';
import { LogsTable } from '../components/LogsTable';
import type { LogEntry, LogsQueryParams, PageResponse } from '../types/api';

const DEFAULT_PAGE_SIZE = 25;

const datetimeFormat = 'YYYY-MM-DDTHH:mm';

function toInputValue(value?: string) {
  return value ? dayjs(value).format(datetimeFormat) : '';
}

export function LogsPage() {
  const [query, setQuery] = useState<LogsQueryParams>({ page: 0, size: DEFAULT_PAGE_SIZE });

  const { data: metadata } = useQuery({
    queryKey: ['logs', 'metadata'],
    queryFn: fetchFilterMetadata,
    staleTime: 1000 * 60 * 10,
  });

  const { data, isLoading } = useQuery<PageResponse<LogEntry>>({
    queryKey: ['logs', query],
    queryFn: () => fetchLogs(query),
    // keepPreviousData: true, // Removed unsupported option
  });

  const severityOptions = useMemo(() => metadata?.severities ?? [], [metadata]);
  const environmentOptions = useMemo(() => metadata?.environments ?? [], [metadata]);
  const serviceOptions = useMemo(() => metadata?.services ?? [], [metadata]);
  const complianceOptions = useMemo(() => metadata?.complianceStatuses ?? [], [metadata]);

  const updateQuery = (changes: Partial<LogsQueryParams>) => {
    setQuery((prev) => ({ ...prev, ...changes, page: 0 }));
  };

  return (
    <div className="page-grid" style={{ gap: '1.5rem' }}>
      <section className="panel">
        <header className="panel__header">
          <h2>Log Filters</h2>
        </header>
        <div className="panel__body">
          <form className="filter-bar" onSubmit={(event) => event.preventDefault()}>
            <label>
              Service
              <select
                value={query.serviceName ?? ''}
                onChange={(event) => updateQuery({ serviceName: event.target.value || undefined })}
              >
                <option value="">All</option>
                {serviceOptions.map((service) => (
                  <option key={service} value={service}>
                    {service}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Environment
              <select
                value={query.environment ?? ''}
                onChange={(event) => updateQuery({ environment: event.target.value || undefined })}
              >
                <option value="">All</option>
                {environmentOptions.map((env) => (
                  <option key={env} value={env}>
                    {env}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Severity
              <select
                value={query.severities?.[0] ?? ''}
                onChange={(event) => updateQuery({ severities: event.target.value ? [event.target.value] : undefined })}
              >
                <option value="">All</option>
                {severityOptions.map((severity) => (
                  <option key={severity} value={severity}>
                    {severity}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Compliance
              <select
                value={query.complianceStatuses?.[0] ?? ''}
                onChange={(event) =>
                  updateQuery({ complianceStatuses: event.target.value ? [event.target.value] : undefined })
                }
              >
                <option value="">All</option>
                {complianceOptions.map((status) => (
                  <option key={status} value={status}>
                    {status}
                  </option>
                ))}
              </select>
            </label>
            <label>
              From
              <input
                type="datetime-local"
                value={toInputValue(query.from)}
                onChange={(event) =>
                  updateQuery({ from: event.target.value ? dayjs(event.target.value).toISOString() : undefined })
                }
              />
            </label>
            <label>
              To
              <input
                type="datetime-local"
                value={toInputValue(query.to)}
                onChange={(event) =>
                  updateQuery({ to: event.target.value ? dayjs(event.target.value).toISOString() : undefined })
                }
              />
            </label>
            <label style={{ flexDirection: 'row', gap: '0.4rem', alignItems: 'center' }}>
              <input
                type="checkbox"
                checked={Boolean(query.flagged)}
                onChange={(event) => updateQuery({ flagged: event.target.checked || undefined })}
              />
              Flagged only
            </label>
            <div className="filter-bar__actions">
              <button
                className="button button--ghost"
                type="button"
                onClick={() => setQuery({ page: 0, size: DEFAULT_PAGE_SIZE })}
              >
                Reset
              </button>
            </div>
          </form>
        </div>
      </section>

      <LogsTable
        response={data}
        isLoading={isLoading}
        onPageChange={(page) => setQuery((prev) => ({ ...prev, page }))}
      />
    </div>
  );
}
