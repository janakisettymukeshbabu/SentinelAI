import {
  LineChart as ReLineChart, Line, BarChart as ReBarChart, Bar,
  AreaChart as ReAreaChart, Area, PieChart as RePieChart, Pie, Cell,
  RadarChart as ReRadarChart, Radar, PolarGrid, PolarAngleAxis, PolarRadiusAxis,
  XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer
} from 'recharts';
import { cn } from '@/lib/utils';
import { ChartDataPoint } from '@/types/common.types';

const COLORS = ['#b4c5ff', '#4cd7f6', '#d0bcff', '#ffb4ab', '#f59e0b', '#34d399'];

interface ChartCardProps {
  title: string;
  subtitle?: string;
  className?: string;
  children: React.ReactNode;
  actions?: React.ReactNode;
}

export function ChartCard({ title, subtitle, className, children, actions }: ChartCardProps) {
  return (
    <div className={cn('bg-surface-container border border-outline-variant/20 rounded-xl p-5 hover:border-primary/20 transition-all', className)}>
      <div className='flex items-start justify-between mb-4'>
        <div>
          <h3 className='text-[14px] font-bold text-on-surface'>{title}</h3>
          {subtitle && <p className='text-[12px] text-on-surface-variant mt-0.5'>{subtitle}</p>}
        </div>
        {actions}
      </div>
      {children}
    </div>
  );
}

const tooltipStyle = {
  backgroundColor: '#171f33',
  border: '1px solid #434655',
  borderRadius: '8px',
  color: '#dae2fd',
  fontSize: '12px',
};

interface LineChartProps {
  data: ChartDataPoint[];
  lines: { key: string; color?: string; name?: string }[];
  height?: number;
  showGrid?: boolean;
}

export function SentinelLineChart({ data, lines, height = 200, showGrid = true }: LineChartProps) {
  return (
    <ResponsiveContainer width='100%' height={height}>
      <ReLineChart data={data} margin={{ top: 5, right: 5, bottom: 5, left: -10 }}>
        {showGrid && <CartesianGrid strokeDasharray='3 3' stroke='#434655' opacity={0.3} />}
        <XAxis dataKey='name' tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={tooltipStyle} />
        <Legend wrapperStyle={{ fontSize: '11px', color: '#c3c6d7' }} />
        {lines.map((line, i) => (
          <Line
            key={line.key}
            type='monotone'
            dataKey={line.key}
            name={line.name || line.key}
            stroke={line.color || COLORS[i % COLORS.length]}
            strokeWidth={2}
            dot={false}
            activeDot={{ r: 4, strokeWidth: 0 }}
          />
        ))}
      </ReLineChart>
    </ResponsiveContainer>
  );
}

interface BarChartProps {
  data: ChartDataPoint[];
  bars: { key: string; color?: string; name?: string }[];
  height?: number;
  stacked?: boolean;
}

export function SentinelBarChart({ data, bars, height = 200, stacked = false }: BarChartProps) {
  return (
    <ResponsiveContainer width='100%' height={height}>
      <ReBarChart data={data} margin={{ top: 5, right: 5, bottom: 5, left: -10 }}>
        <CartesianGrid strokeDasharray='3 3' stroke='#434655' opacity={0.3} vertical={false} />
        <XAxis dataKey='name' tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={tooltipStyle} cursor={{ fill: 'rgba(180,197,255,0.05)' }} />
        <Legend wrapperStyle={{ fontSize: '11px', color: '#c3c6d7' }} />
        {bars.map((bar, i) => (
          <Bar
            key={bar.key}
            dataKey={bar.key}
            name={bar.name || bar.key}
            fill={bar.color || COLORS[i % COLORS.length]}
            stackId={stacked ? 'a' : undefined}
            radius={stacked ? undefined : [3, 3, 0, 0]}
            maxBarSize={48}
          />
        ))}
      </ReBarChart>
    </ResponsiveContainer>
  );
}

interface AreaChartProps {
  data: ChartDataPoint[];
  areas: { key: string; color?: string; name?: string }[];
  height?: number;
}

export function SentinelAreaChart({ data, areas, height = 200 }: AreaChartProps) {
  return (
    <ResponsiveContainer width='100%' height={height}>
      <ReAreaChart data={data} margin={{ top: 5, right: 5, bottom: 5, left: -10 }}>
        <defs>
          {areas.map((area, i) => (
            <linearGradient key={area.key} id={`gradient-${area.key}`} x1='0' y1='0' x2='0' y2='1'>
              <stop offset='5%' stopColor={area.color || COLORS[i % COLORS.length]} stopOpacity={0.3} />
              <stop offset='95%' stopColor={area.color || COLORS[i % COLORS.length]} stopOpacity={0} />
            </linearGradient>
          ))}
        </defs>
        <CartesianGrid strokeDasharray='3 3' stroke='#434655' opacity={0.3} />
        <XAxis dataKey='name' tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fill: '#c3c6d7', fontSize: 11, fontFamily: 'Inter' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={tooltipStyle} />
        <Legend wrapperStyle={{ fontSize: '11px', color: '#c3c6d7' }} />
        {areas.map((area, i) => (
          <Area
            key={area.key}
            type='monotone'
            dataKey={area.key}
            name={area.name || area.key}
            stroke={area.color || COLORS[i % COLORS.length]}
            fill={`url(#gradient-${area.key})`}
            strokeWidth={2}
          />
        ))}
      </ReAreaChart>
    </ResponsiveContainer>
  );
}

interface DonutChartProps {
  data: { name: string; value: number; color?: string }[];
  height?: number;
  innerRadius?: number;
  outerRadius?: number;
  centerLabel?: string;
  centerValue?: string;
}

export function SentinelDonutChart({ data, height = 200, innerRadius = 55, outerRadius = 80, centerLabel, centerValue }: DonutChartProps) {
  return (
    <ResponsiveContainer width='100%' height={height}>
      <RePieChart>
        <Pie
          data={data}
          cx='50%'
          cy='50%'
          innerRadius={innerRadius}
          outerRadius={outerRadius}
          paddingAngle={3}
          dataKey='value'
        >
          {data.map((entry, index) => (
            <Cell key={`cell-${index}`} fill={entry.color || COLORS[index % COLORS.length]} strokeWidth={0} />
          ))}
        </Pie>
        <Tooltip contentStyle={tooltipStyle} />
        <Legend
          iconType='circle'
          iconSize={8}
          wrapperStyle={{ fontSize: '11px', color: '#c3c6d7' }}
        />
        {centerLabel && (
          <text x='50%' y='45%' textAnchor='middle' dominantBaseline='middle' fill='#c3c6d7' fontSize={11}>
            {centerLabel}
          </text>
        )}
        {centerValue && (
          <text x='50%' y='55%' textAnchor='middle' dominantBaseline='middle' fill='#dae2fd' fontSize={22} fontWeight='bold'>
            {centerValue}
          </text>
        )}
      </RePieChart>
    </ResponsiveContainer>
  );
}

interface RadarChartProps {
  data: { subject: string; value: number; fullMark?: number }[];
  height?: number;
  color?: string;
}

export function SentinelRadarChart({ data, height = 250, color = '#b4c5ff' }: RadarChartProps) {
  return (
    <ResponsiveContainer width='100%' height={height}>
      <ReRadarChart cx='50%' cy='50%' outerRadius={80} data={data}>
        <PolarGrid stroke='#434655' />
        <PolarAngleAxis dataKey='subject' tick={{ fill: '#c3c6d7', fontSize: 11 }} />
        <PolarRadiusAxis angle={30} domain={[0, 100]} tick={{ fill: '#c3c6d7', fontSize: 10 }} />
        <Radar
          name='Score'
          dataKey='value'
          stroke={color}
          fill={color}
          fillOpacity={0.15}
          strokeWidth={2}
        />
        <Tooltip contentStyle={tooltipStyle} />
      </ReRadarChart>
    </ResponsiveContainer>
  );
}
