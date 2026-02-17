interface MetricCardProps {
  label: string;
  value: string;
  accent?: 'primary' | 'warning' | 'danger' | 'neutral';
}

export function MetricCard({ label, value, accent = 'neutral' }: MetricCardProps) {
  return (
    <div className={`metric-card metric-card--${accent}`}>
      <span className="metric-card__label">{label}</span>
      <span className="metric-card__value">{value}</span>
    </div>
  );
}
