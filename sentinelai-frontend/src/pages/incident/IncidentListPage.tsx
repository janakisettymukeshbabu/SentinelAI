import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { AlertTriangle, Eye, Plus, Download } from 'lucide-react';
import { incidentService } from '@/services/incident.service';
import { DataTable, Column } from '@/components/tables/DataTable';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { Incident } from '@/types/incident.types';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';
import { exportToCsv } from '@/utils/exportCsv';

type IncidentRow = Record<string, unknown> & Incident;

type BadgeVariant = 'critical' | 'high' | 'medium' | 'low' | 'info' | 'success' | 'warning' | 'default';

const severityVariant = (s: string): BadgeVariant => ({ critical: 'critical', high: 'high', medium: 'medium', low: 'low', info: 'info' }[s] as BadgeVariant || 'default');
const statusVariant = (s: string): BadgeVariant => ({ open: 'warning', assigned: 'warning', in_progress: 'info', resolved: 'success', closed: 'default' }[s] as BadgeVariant || 'default');

export default function IncidentListPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const initialSearch = searchParams.get('search') || '';
  const queryClient = useQueryClient();
  const [statusFilter, setStatusFilter] = useState('all');
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; ids: string[]; clearSelection?: () => void }>({ isOpen: false, ids: [] });

  const getParams = () => {
    const params: { status?: string; assigned?: boolean; search?: string; pageSize: number } = { pageSize: 100 };
    if (statusFilter !== 'all') {
      if (statusFilter === 'assigned') {
        params.assigned = true;
      } else {
        params.status = statusFilter;
      }
    }
    if (initialSearch.trim()) {
      params.search = initialSearch.trim();
    }
    return params;
  };

  const { data: incidents, isLoading } = useQuery({
    queryKey: ['incidents', statusFilter, initialSearch],
    queryFn: () => incidentService.getIncidents(getParams()),
    refetchInterval: 3000, // Lightweight polling for real-time updates
  });

  const deleteMutation = useMutation({
    mutationFn: async (ids: string[]) => {
      for (const id of ids) {
        await incidentService.deleteIncident(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['incidents'] });
      if (deleteDialog.clearSelection) deleteDialog.clearSelection();
      setDeleteDialog({ isOpen: false, ids: [] });
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete incidents');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: IncidentRow[]) => {
    exportToCsv('SentinelAI_Incidents', [
      { header: 'ID', key: 'id' },
      { header: 'Title', key: 'title' },
      { header: 'Severity', key: 'severity' },
      { header: 'Status', key: 'status' },
      { header: 'Category', key: 'category' },
      { header: 'Assignee', key: (row: any) => row.assignee?.name || 'Unassigned' },
      { header: 'Reporter', key: (row: any) => row.reporter?.name || 'System' },
      { header: 'Created At', key: (row: any) => format(new Date(row.createdAt), 'yyyy-MM-dd HH:mm:ss') }
    ], dataToExport);
  };

  const handleExport = () => {
    if (!incidents?.data) return;
    exportData(incidents.data as unknown as IncidentRow[]);
  };

  const handleBulkExport = (selectedItems: IncidentRow[], clearSelection: () => void) => {
    exportData(selectedItems);
    clearSelection();
  };

  const handleBulkDelete = (selectedItems: IncidentRow[], clearSelection: () => void) => {
    setDeleteDialog({ isOpen: true, ids: selectedItems.map(item => item.id), clearSelection });
  };

  const statusFilters = ['all', 'open', 'assigned', 'in_progress', 'resolved', 'closed'];

  const columns: Column<IncidentRow>[] = [
    { key: 'title', label: 'Incident Title', sortable: true, render: (v, row) => (
      <div className="flex items-center gap-2">
        <div className="w-7 h-7 rounded-lg bg-primary/10 flex items-center justify-center text-primary flex-shrink-0">
          <AlertTriangle size={14} />
        </div>
        <div>
          <p className="font-semibold text-on-surface text-[13px]">{String(v)}</p>
          <p className="text-[11px] font-mono text-on-surface-variant">ID: {row.id}</p>
        </div>
      </div>
    )},
    { key: 'severity', label: 'Severity', sortable: true, render: (v) => <StatusBadge variant={severityVariant(String(v))} label={String(v)} size="sm" dot /> },
    { key: 'status', label: 'Status', render: (v) => <StatusBadge variant={statusVariant(String(v))} label={String(v).replace(/_/g, ' ')} size="sm" /> },
    { key: 'category', label: 'Category', render: (v) => <span className="text-[12px] text-on-surface-variant capitalize">{String(v).replace(/_/g, ' ')}</span> },
    { key: 'assignee', label: 'Assignee', render: (v, row) => (
      <span className="text-[12px] text-on-surface-variant">
        {row.assignee ? String(row.assignee.name) : 'Unassigned'}
      </span>
    )},
    { key: 'reporter', label: 'Reporter', render: (v, row) => (
      <span className="text-[12px] text-on-surface-variant">
        {row.reporter ? String(row.reporter.name) : 'System'}
      </span>
    )},
    { key: 'createdAt', label: 'Created', sortable: true, render: (v) => (
      <span className="text-[11px] font-mono text-on-surface-variant">{v ? format(new Date(String(v)), 'MMM d HH:mm') : '-'}</span>
    )},
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="All Incidents"
        subtitle="Manage and track security incidents"
        icon={<AlertTriangle size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button 
              onClick={() => navigate('/incidents/new')}
              className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm"
            >
              <Plus size={15} /> Report Incident
            </button>
          </div>
        }
      />

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 glass-panel">
        <div className="flex gap-2 mb-5 overflow-x-auto pb-2 no-scrollbar">
          {statusFilters.map(f => (
            <button 
              key={f} 
              onClick={() => setStatusFilter(f)}
              className={cn('px-3 py-1.5 rounded-lg text-[12px] font-bold uppercase tracking-wide transition-all whitespace-nowrap',
                statusFilter === f ? 'bg-primary text-white shadow-sm' : 'text-on-surface-variant hover:bg-surface-container-highest border border-outline-variant/30'
              )}
            >
              {f.replace(/_/g, ' ')}
            </button>
          ))}
        </div>
        
        <DataTable 
          columns={columns} 
          data={(incidents?.data ?? []) as unknown as IncidentRow[]} 
          loading={isLoading}
          selectable 
          searchable 
          searchPlaceholder="Search incidents by title, ID, or category..."
          initialSearch={initialSearch}
          onRowClick={(row) => navigate(`/incidents/${row.id}`)}
          onBulkExport={handleBulkExport}
          onBulkDelete={handleBulkDelete}
          actions={(row) => (
            <button 
              onClick={() => navigate(`/incidents/${row.id}`)} 
              className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors"
            >
              <Eye size={13}/>
            </button>
          )}
        />
      </div>

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete Incidents"
        itemName={`${deleteDialog.ids.length} selected incident(s)`}
        description="Are you sure you want to delete the selected incidents? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, ids: [] })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.ids)}
      />
    </div>
  );
}
