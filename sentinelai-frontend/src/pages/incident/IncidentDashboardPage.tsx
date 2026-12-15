import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AlertTriangle, Download, Eye, Edit } from 'lucide-react';
import { incidentService } from '@/services/incident.service';
import { DataTable, Column } from '@/components/tables/DataTable';
import { KPICard } from '@/components/cards/KPICard';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { PageHeader } from '@/components/shared/PageHeader';
import { ChartCard } from '@/components/charts/Charts';
import { KPICardSkeleton } from '@/components/shared/LoadingSkeleton';
import { format } from 'date-fns';
import { Incident } from '@/types/incident.types';
import { cn } from '@/lib/utils';
import { Plus } from 'lucide-react';
import { exportToCsv } from '@/utils/exportCsv';

const formatMttr = (hours: number | undefined | null): string => {
  if (hours === undefined || hours === null || isNaN(hours) || hours <= 0) return '0m';
  if (hours < 1) {
    const mins = Math.max(1, Math.round(hours * 60));
    return `${mins}m`;
  }
  if (hours < 24) {
    return `${hours.toFixed(1)}h`;
  }
  const days = Math.floor(hours / 24);
  const remainingHours = Math.round(hours % 24);
  return remainingHours > 0 ? `${days}d ${remainingHours}h` : `${days}d`;
};

const severityToVariant = (s: string) =>
  (['critical', 'high', 'medium', 'low'].includes(s) ? s : 'default') as 'critical' | 'high' | 'medium' | 'low' | 'default';

const statusToVariant = (s: string): 'warning' | 'info' | 'success' | 'default' => {
  if (s === 'open') return 'warning';
  if (s === 'in_progress') return 'info';
  if (s === 'resolved') return 'success';
  if (s === 'closed') return 'default';
  return 'default';
};

const statusLabel = (s: string) =>
  s.replace(/_/g, ' ');

type IncidentRow = Record<string, unknown> & Incident;

export default function IncidentDashboardPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const initialSearch = searchParams.get('search') || '';
  const [activeFilter, setActiveFilter] = useState('all');

  const { data: stats, isLoading: statsLoading } = useQuery({
    queryKey: ['incident-stats'],
    queryFn: incidentService.getStats,
  });

  const { data: incidents, isLoading: incidentsLoading } = useQuery({
    queryKey: ['incidents', activeFilter, initialSearch],
    queryFn: () => incidentService.getIncidents({
      ...(activeFilter !== 'all' ? { status: activeFilter } : {}),
      ...(initialSearch.trim() ? { search: initialSearch.trim() } : {}),
      pageSize: 100,
    }),
  });

  const handleExport = () => {
    if (!incidents?.data) return;
    exportToCsv('SentinelAI_Incidents_Dashboard', [
      { header: 'ID', key: 'id' },
      { header: 'Title', key: 'title' },
      { header: 'Severity', key: 'severity' },
      { header: 'Status', key: 'status' },
      { header: 'Category', key: 'category' },
      { header: 'Assignee', key: (row: any) => row.assignee?.name || 'Unassigned' },
      { header: 'Reporter', key: (row: any) => row.reporter?.name || 'System' },
      { header: 'Created At', key: (row: any) => format(new Date(row.createdAt), 'yyyy-MM-dd HH:mm:ss') }
    ], incidents.data);
  };

  // Compute severity percentages dynamically from backend totals — no division by zero
  const total = stats?.total ?? 0;
  const severityBreakdown = [
    { label: 'Critical', count: stats?.critical ?? 0, color: 'bg-error' },
    { label: 'High',     count: stats?.high     ?? 0, color: 'bg-amber-400' },
    { label: 'Medium',   count: stats?.medium   ?? 0, color: 'bg-yellow-400' },
    { label: 'Low',      count: stats?.low      ?? 0, color: 'bg-primary' },
  ].map((item) => ({
    ...item,
    pct: total > 0 ? Math.round((item.count / total) * 100) : 0,
  }));

  const columns: Column<IncidentRow>[] = [
    {
      key: 'id',
      label: 'ID',
      sortable: true,
      width: 'w-32',
      render: (v) => (
        <span className="font-mono text-[12px] text-primary font-semibold">{String(v)}</span>
      ),
    },
    {
      key: 'title',
      label: 'Title',
      sortable: true,
      render: (v, row) => (
        <div className="max-w-xs">
          <p className="font-semibold text-on-surface truncate">{String(v)}</p>
          <p className="text-[11px] text-on-surface-variant font-mono">{String(row.category).replace(/_/g, ' ')}</p>
        </div>
      ),
    },
    {
      key: 'severity',
      label: 'Severity',
      sortable: true,
      render: (v) => <StatusBadge variant={severityToVariant(String(v))} label={String(v)} dot />,
    },
    {
      key: 'status',
      label: 'Status',
      render: (v) => <StatusBadge variant={statusToVariant(String(v))} label={statusLabel(String(v))} />,
    },
    {
      key: 'assignee',
      label: 'Assignee',
      render: (v, row) => {
        const a = row.assignee as { name: string };
        return a ? (
          <div className="flex items-center gap-2">
            <div className="w-6 h-6 rounded-full bg-primary-container flex items-center justify-center text-white text-[10px] font-bold">
              {String(a.name).charAt(0)}
            </div>
            <span className="text-[12px]">{String(a.name).split(' ')[0]}</span>
          </div>
        ) : <span className="text-on-surface-variant/50 text-[12px]">Unassigned</span>;
      },
    },
    {
      key: 'createdAt',
      label: 'Created',
      sortable: true,
      render: (v) => (
        <span className="text-[12px] font-mono text-on-surface-variant">
          {format(new Date(String(v)), 'MMM d, HH:mm')}
        </span>
      ),
    },
  ];

  const statusFilters = ['all', 'open', 'in_progress', 'resolved', 'closed'];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Incident Management"
        subtitle="Monitor, triage, and respond to security incidents"
        icon={<AlertTriangle size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button
              onClick={() => navigate('/incidents/new')}
              className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm active:scale-95"
            >
              <Plus size={15} /> New Incident
            </button>
          </div>
        }
      />

      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 xl:grid-cols-6 gap-4">
        {statsLoading
          ? Array.from({ length: 6 }).map((_, i) => <KPICardSkeleton key={i} />)
          : [
              { id: 'total',       label: 'Total Incidents', value: stats?.total          ?? 0, color: 'primary'   as const },
              { id: 'open',        label: 'Open',            value: stats?.open           ?? 0, color: 'error'     as const },
              { id: 'in-progress', label: 'In Progress',     value: stats?.inProgress     ?? 0, color: 'secondary' as const },
              { id: 'resolved',    label: 'Resolved',        value: stats?.resolved       ?? 0, color: 'tertiary'  as const },
              { id: 'critical',    label: 'Critical',        value: stats?.critical       ?? 0, color: 'error'     as const },
              { id: 'mttr',        label: 'Avg MTTR',        value: formatMttr(stats?.avgResolutionTime), color: 'tertiary' as const },
            ].map((kpi, i) => (
              <KPICard key={kpi.id} {...kpi} index={i} />
            ))}
      </div>

      {/* Severity Breakdown */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="By Severity" subtitle="Distribution across all incidents" className="xl:col-span-1">
          <div className="space-y-3 mt-2">
            {severityBreakdown.map((item) => (
              <div key={item.label} className="space-y-1">
                <div className="flex justify-between text-[12px]">
                  <span className="text-on-surface-variant">{item.label}</span>
                  <span className="font-bold text-on-surface">{item.count}</span>
                </div>
                <div className="h-2 bg-surface-container-highest rounded-full overflow-hidden">
                  <motion.div
                    className={cn('h-full rounded-full', item.color)}
                    initial={{ width: 0 }}
                    animate={{ width: `${item.pct}%` }}
                    transition={{ duration: 0.8, delay: 0.2 }}
                  />
                </div>
              </div>
            ))}
            {total === 0 && !statsLoading && (
              <p className="text-[12px] text-on-surface-variant/60 text-center py-4">No incident data available</p>
            )}
          </div>
        </ChartCard>

        {/* Status Summary */}
        <ChartCard title="Status Summary" subtitle="Current incident status breakdown" className="xl:col-span-2">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 mt-2">
            {[
              { label: 'Open',        count: stats?.open        ?? 0, color: 'text-error',         bg: 'bg-error/10' },
              { label: 'In Progress', count: stats?.inProgress  ?? 0, color: 'text-blue-400',      bg: 'bg-blue-400/10' },
              { label: 'Resolved',    count: stats?.resolved    ?? 0, color: 'text-green-400',     bg: 'bg-green-400/10' },
              { label: 'Total',       count: stats?.total       ?? 0, color: 'text-primary',       bg: 'bg-primary/10' },
            ].map((item) => (
              <div key={item.label} className={cn('rounded-xl p-4 text-center', item.bg)}>
                <p className={cn('text-2xl font-bold', item.color)}>{item.count}</p>
                <p className="text-[11px] text-on-surface-variant mt-1 font-medium uppercase tracking-wide">{item.label}</p>
              </div>
            ))}
          </div>
        </ChartCard>
      </div>

      {/* Incidents Table */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        {/* Filters */}
        <div className="flex items-center gap-2 mb-5 flex-wrap">
          {statusFilters.map((f) => (
            <button
              key={f}
              onClick={() => setActiveFilter(f)}
              className={cn(
                'px-3 py-1.5 rounded-lg text-[12px] font-bold uppercase tracking-wide transition-all',
                activeFilter === f
                  ? 'bg-primary text-white shadow-sm'
                  : 'text-on-surface-variant hover:bg-surface-container-highest border border-outline-variant/30'
              )}
            >
              {f.replace('_', ' ')}
            </button>
          ))}
        </div>

        <DataTable
          columns={columns}
          data={((incidents?.data ?? []) as unknown as IncidentRow[])}
          loading={incidentsLoading}
          selectable
          searchable
          searchPlaceholder="Search incidents..."
          initialSearch={initialSearch}
          onRowClick={(row) => navigate(`/incidents/${row.id}`)}
          actions={(row) => (
            <div className="flex items-center gap-1 justify-end">
              <button
                onClick={() => navigate(`/incidents/${row.id}`)}
                className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors"
              >
                <Eye size={13} />
              </button>
              <button className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-amber-400 hover:bg-amber-400/10 rounded transition-colors">
                <Edit size={13} />
              </button>
            </div>
          )}
          emptyMessage="No incidents found"
        />
      </div>
    </div>
  );
}
