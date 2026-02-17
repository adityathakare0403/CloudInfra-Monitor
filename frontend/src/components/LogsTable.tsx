import dayjs from 'dayjs';
import type { LogEntry, PageResponse } from '../types/api';

interface LogsTableProps {
  response?: PageResponse<LogEntry>;
  isLoading: boolean;
  onPageChange: (page: number) => void;
}

export function LogsTable({ response, isLoading, onPageChange }: LogsTableProps) {
  if (isLoading) {
    return <div className="panel">Loading logs…</div>;
  }

  if (!response || response.content.length === 0) {
    return <div className="panel">No logs found for selected filters.</div>;
  }

  return (
    <div className="panel">
      <div className="panel__body">
        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Service</th>
                <th>Environment</th>
                <th>Severity</th>
                <th>Latency (ms)</th>
                <th>Error rate</th>
                <th>Compliance</th>
                <th>Tags</th>
              </tr>
            </thead>
            <tbody>
              {response.content.map((entry) => (
                <tr key={entry.id} className={entry.flagged ? 'row--flagged' : undefined}>
                  <td>{dayjs(entry.eventTimestamp).format('MMM D, HH:mm')}</td>
                  <td>{entry.serviceName}</td>
                  <td>{entry.environment}</td>
                  <td>{entry.severity}</td>
                  <td>{entry.latencyMs.toFixed(1)}</td>
                  <td>{(entry.errorRate * 100).toFixed(2)}%</td>
                  <td>{entry.complianceStatus}</td>
                  <td>
                    <div className="tag-list">
                      {entry.tags.map((tag) => (
                        <span key={tag} className="tag">
                          {tag}
                        </span>
                      ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <footer className="table-footer">
          <span>
            Page {response.page + 1} of {response.totalPages} — {response.totalElements} logs
          </span>
          <div className="pagination">
            <button
              className="button button--ghost"
              disabled={response.page === 0}
              onClick={() => onPageChange(response.page - 1)}
            >
              Previous
            </button>
            <button
              className="button button--ghost"
              disabled={response.page >= response.totalPages - 1}
              onClick={() => onPageChange(response.page + 1)}
            >
              Next
            </button>
          </div>
        </footer>
      </div>
    </div>
  );
}
