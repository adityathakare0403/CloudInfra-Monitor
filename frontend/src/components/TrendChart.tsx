import {
  Area,
  AreaChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import dayjs from 'dayjs';

interface TrendChartProps<TData extends object> {
  title: string;
  data: TData[];
  lines: {
    dataKey: keyof TData;
    name: string;
    color: string;
  }[];
  xKey: keyof TData;
  valueFormatter?: (value: number) => string;
}

export function TrendChart<TData extends object>({
  title,
  data,
  lines,
  xKey,
  valueFormatter,
}: TrendChartProps<TData>) {
  return (
    <div className="panel">
      <header className="panel__header">
        <h2>{title}</h2>
      </header>
      <div className="panel__body panel__body--chart">
        <ResponsiveContainer width="100%" height={280}>
          <AreaChart data={data} margin={{ left: 0, right: 0, top: 16, bottom: 0 }}>
            <CartesianGrid strokeDasharray="4 4" stroke="var(--border-muted)" />
            <XAxis
              dataKey={xKey as string}
              tickFormatter={(value) => dayjs(value as string).format('HH:mm')}
              stroke="var(--text-secondary)"
            />
            <YAxis tickFormatter={(value) => (valueFormatter ? valueFormatter(Number(value)) : String(value))} stroke="var(--text-secondary)" />
            <Tooltip
              formatter={(value) => (valueFormatter ? valueFormatter(Number(value)) : value)}
              labelFormatter={(label) => dayjs(label as string).format('MMM D, HH:mm')}
            />
            <Legend />
            {lines.map((line) => (
              <Area
                key={line.dataKey as string}
                type="monotone"
                dataKey={line.dataKey as string}
                name={line.name}
                stroke={line.color}
                fill={line.color}
                fillOpacity={0.15}
              />
            ))}
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
