import { History, Download } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { DataTable, Column } from '@/components/tables/DataTable';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { format } from 'date-fns';

import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { auditService, AuditLog } from '@/services/audit.service';

import { exportToCsv } from '@/utils/exportCsv';

export default function AuditLogsPage() {
  const [page, setPage] = useState(1);
  const [pageSize] = useState(15);
  const [search, setSearch] = useState('');

  const { data: logsData, isLoading } = useQuery({
    queryKey: ['audit-logs', { page, pageSize, search }],
    queryFn: () => auditService.searchLogs({ page: page - 1, pageSize, search }),
  });

  const { data: stats } = useQuery({
    queryKey: ['audit-stats'],
    queryFn: () => auditService.getStats(),
  });

  const exportData = (dataToExport: AuditLog[]) => {
    exportToCsv('SentinelAI_Audit_Logs', [
      { header: 'Log ID', key: 'id' },
      { header: 'Timestamp', key: (row) => format(new Date(String(row.timestamp)), 'yyyy-MM-dd HH:mm:ss') },
      { header: 'User', key: 'user' },
      { header: 'Action', key: 'action' },
      { header: 'Resource', key: 'resource' },
      { header: 'IP Address', key: 'ip' },
      { header: 'Result', key: 'result' },
      { header: 'Severity', key: 'severity' }
    ], dataToExport);
  };

  const handleExport = () => {
    if (!logsData?.data) return;
    exportData(logsData.data);
  };

  const handleBulkExport = (selectedItems: AuditLog[], clearSelection: () => void) => {
    exportData(selectedItems);
    clearSelection();
  };

  const kpis = [
    { id: 'total', label: 'Total Events (24h)', value: stats?.totalEvents24h ?? 0, color: 'primary' as const },
    { id: 'users', label: 'Active Users', value: stats?.activeUsers ?? 0, color: 'tertiary' as const },
    { id: 'failures', label: 'Auth Failures', value: stats?.authFailures ?? 0, color: 'error' as const },
    { id: 'suspicious', label: 'Suspicious', value: stats?.suspicious ?? 0, color: 'warning' as const },
  ];

  const columns: Column<AuditLog>[] = [
    {
      key: 'id', label: 'Log ID', width: 'w-32',
      render: (v) => <span className="font-mono text-[11px] text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'timestamp', label: 'Timestamp', sortable: true,
      render: (v) => <span className="font-mono text-[12px]">{format(new Date(String(v)), 'MMM d HH:mm:ss')}</span>,
    },
    {
      key: 'user', label: 'User',
      render: (v) => <span className="font-mono text-[12px] text-primary">{String(v)}</span>,
    },
    {
      key: 'action', label: 'Action',
      render: (v) => <span className="font-mono text-[12px] font-bold text-on-surface">{String(v)}</span>,
    },
    {
      key: 'resource', label: 'Resource',
      render: (v) => <span className="text-[12px] capitalize text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'ip', label: 'IP Address',
      render: (v) => <span className="font-mono text-[12px] text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'result', label: 'Result',
      render: (v) => (
        <StatusBadge
          variant={String(v) === 'success' ? 'success' : 'critical'}
          label={String(v)}
          size="sm"
        />
      ),
    },
    {
      key: 'severity', label: 'Severity',
      render: (v) => <StatusBadge variant={String(v) as 'default' | 'critical' | 'high' | 'medium' | 'low' | 'success' | 'warning' | 'info'} label={String(v)} size="sm" dot />,
    },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Audit Logs & Activity Monitoring"
        subtitle="Track all user and system activities for compliance and forensics"
        icon={<History size={22} />}
        actions={
          <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
            <Download size={15} /> Export Logs
          </button>
        }
      />
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {kpis.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <DataTable
          columns={columns}
          data={logsData?.data ?? []}
          searchable
          searchPlaceholder="Search logs, users, actions..."
          selectable
          onBulkExport={handleBulkExport}
          pageSize={pageSize}
          serverSide
          totalCount={logsData?.total ?? 0}
          page={page}
          onPageChange={setPage}
          onSearch={setSearch}
          loading={isLoading}
        />
      </div>
    </div>
  );
}
