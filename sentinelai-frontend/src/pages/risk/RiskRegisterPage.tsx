import { useState } from 'react';
import { Scale, Plus, Download, Eye } from 'lucide-react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { DataTable, Column } from '@/components/tables/DataTable';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { KPICardSkeleton } from '@/components/shared/LoadingSkeleton';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ChartCard, SentinelDonutChart, SentinelBarChart } from '@/components/charts/Charts';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { cn } from '@/lib/utils';
import { riskService, Risk } from '@/services/risk.service';
import { AddRiskModal } from '@/components/modals/AddRiskModal';
import { ViewRiskModal } from '@/components/modals/ViewRiskModal';

import { exportToCsv } from '@/utils/exportCsv';
import { format } from 'date-fns';

type RiskRow = Record<string, unknown> & Risk;

const levelVariant = (l: string) => ({ critical:'critical', high:'high', medium:'medium', low:'low' }[l] as 'critical' | 'high' | 'medium' | 'low' | 'default' || 'default');
const statusVariant = (s: string) => ({ treating:'info', assessed:'warning', accepted:'default', identified:'warning', closed:'success' }[s] as 'info' | 'warning' | 'default' | 'success' || 'default');

export default function RiskRegisterPage() {
  const queryClient = useQueryClient();
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; ids: string[]; clearSelection?: () => void }>({ isOpen: false, ids: [] });
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [viewingRisk, setViewingRisk] = useState<Risk | null>(null);
  const { data: risksData, isLoading: risksLoading } = useQuery({
    queryKey: ['risks'],
    queryFn: () => riskService.getRisks()
  });

  const { data: stats, isLoading: statsLoading } = useQuery({
    queryKey: ['riskStats'],
    queryFn: () => riskService.getStats()
  });

  const deleteMutation = useMutation({
    mutationFn: async (ids: string[]) => {
      for (const id of ids) {
        await riskService.deleteRisk(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['risks'] });
      queryClient.invalidateQueries({ queryKey: ['riskStats'] });
      if (deleteDialog.clearSelection) deleteDialog.clearSelection();
      setDeleteDialog({ isOpen: false, ids: [] });
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete risks');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: RiskRow[]) => {
    exportToCsv('SentinelAI_Risks', [
      { header: 'Risk ID', key: 'id' },
      { header: 'Title', key: 'title' },
      { header: 'Category', key: 'category' },
      { header: 'Level', key: 'level' },
      { header: 'Risk Score', key: 'riskScore' },
      { header: 'Likelihood', key: 'likelihood' },
      { header: 'Impact', key: 'impact' },
      { header: 'Status', key: 'status' },
      { header: 'Owner', key: 'owner' },
      { header: 'Created At', key: (row) => format(new Date(String((row as any).createdAt || new Date())), 'yyyy-MM-dd') }
    ], dataToExport);
  };

  const handleExport = () => {
    if (!risksData?.data) return;
    exportData(risksData.data as unknown as RiskRow[]);
  };

  const handleBulkExport = (selectedItems: RiskRow[], clearSelection: () => void) => {
    exportData(selectedItems);
    clearSelection();
  };

  const handleBulkDelete = (selectedItems: RiskRow[], clearSelection: () => void) => {
    setDeleteDialog({ isOpen: true, ids: selectedItems.map(item => String(item.id)), clearSelection });
  };

  const kpis = [
    { id:'total', label:'Total Risks', value: stats?.total ?? 0, color:'primary' as const },
    { id:'critical', label:'Critical', value: stats?.critical ?? 0, color:'error' as const },
    { id:'high', label:'High', value: stats?.high ?? 0, color:'warning' as const },
    { id:'treating', label:'In Treatment', value: stats?.treated ?? 0, color:'info' as const },
    { id:'accepted', label:'Accepted', value: stats?.accepted ?? 0, color:'default' as const },
    { id:'avg', label:'Avg Risk Score', value: stats?.avgRiskScore?.toFixed(1) ?? '0.0', color:'primary' as const },
  ];

  const donutData = [
    { name:'Critical', value: stats?.critical ?? 0, color:'#ffb4ab' },
    { name:'High', value: stats?.high ?? 0, color:'#f59e0b' },
    { name:'Medium', value: stats?.medium ?? 0, color:'#fbbf24' },
    { name:'Low', value: stats?.low ?? 0, color:'#60a5fa' },
  ];

  // TODO: Replace with real API data once backend supports historical category trends
  const categoryData: {name: string; value: number}[] = [
    // { name:'Technical', value:32 },
    // { name:'Operational', value:18 },
    // { name:'Compliance', value:14 },
    // { name:'Strategic', value:9 },
    // { name:'Financial', value:7 },
  ];

  const columns: Column<RiskRow>[] = [
    { key:'id', label:'Risk ID', sortable:true, width:'w-28', render:(v) => <span className="font-mono text-[12px] text-primary font-semibold">{String(v)}</span> },
    { key:'title', label:'Risk Title', sortable:true, render:(v, row) => (
      <div><p className="font-semibold text-on-surface truncate max-w-xs">{String(v)}</p><p className="text-[11px] text-on-surface-variant capitalize">{String(row.category)}</p></div>
    )},
    { key:'level', label:'Level', render:(v) => <StatusBadge variant={levelVariant(String(v))} label={String(v)} dot /> },
    { key:'riskScore', label:'Score', sortable:true, render:(v) => (
      <span className={cn('font-mono font-bold text-[14px]', Number(v)>=16?'text-error':Number(v)>=10?'text-amber-400':'text-yellow-400')}>{String(v)}</span>
    )},
    { key:'likelihood', label:'Likelihood', render:(v) => <span className="font-mono text-[13px]">{String(v)}/5</span> },
    { key:'impact', label:'Impact', render:(v) => <span className="font-mono text-[13px]">{String(v)}/5</span> },
    { key:'owner', label:'Owner', render:(v) => <span className="text-[12px] text-on-surface-variant">{v ? String(v) : <span className="italic text-on-surface-variant/50">Unassigned</span>}</span> },
    { key:'status', label:'Status', render:(v) => <StatusBadge variant={statusVariant(String(v))} label={String(v)} /> },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Enterprise Risk Register"
        subtitle="Identify, assess, and treat organizational risks"
        icon={<Scale size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button onClick={() => setIsAddModalOpen(true)} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Plus size={15} /> Add Risk
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {statsLoading ? Array.from({length:6}).map((_,i)=><KPICardSkeleton key={i}/>) : kpis.map((k,i)=><KPICard key={k.id} {...k} index={i}/>)}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="Risk by Severity" subtitle="Distribution of active risks">
          <SentinelDonutChart data={donutData} height={220} centerLabel="Total" centerValue={String(stats?.total ?? 0)} />
        </ChartCard>
        <ChartCard title="Risk by Category" subtitle="Categorized risk count" className="xl:col-span-2">
          {categoryData.length > 0 ? (
             <SentinelBarChart data={categoryData} bars={[{key:'value', name:'Risk Count', color:'#b4c5ff'}]} height={200} />
          ) : (
             <div className="flex items-center justify-center h-[200px] text-on-surface-variant/50 text-sm italic">
                No category data available
             </div>
          )}
        </ChartCard>
      </div>

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <DataTable
          columns={columns as unknown as Column<Record<string, unknown>>[]}
          data={(risksData?.data ?? []) as unknown as RiskRow[]}
          loading={risksLoading}
          selectable searchable searchPlaceholder="Search risks..."
          onRowClick={(row) => setViewingRisk(row as unknown as Risk)}
          onBulkExport={handleBulkExport}
          onBulkDelete={handleBulkDelete}
          actions={(row) => (
            <button
              onClick={(e) => {
                e.stopPropagation();
                setViewingRisk(row as unknown as Risk);
              }}
              title="View Risk Details"
              className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors"
            >
              <Eye size={13} />
            </button>
          )}
        />
      </div>

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete Risks"
        itemName={`${deleteDialog.ids.length} selected risk(s)`}
        description="Are you sure you want to delete the selected risks? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, ids: [] })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.ids)}
      />

      <AddRiskModal isOpen={isAddModalOpen} onClose={() => setIsAddModalOpen(false)} />
      <ViewRiskModal isOpen={!!viewingRisk} onClose={() => setViewingRisk(null)} risk={viewingRisk} />
    </div>
  );
}
