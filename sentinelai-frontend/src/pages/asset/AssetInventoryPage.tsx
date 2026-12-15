import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Package, Eye, Server, Monitor, Network, Cloud, Wifi, Cpu, Plus, Download } from 'lucide-react';
import { assetService } from '@/services/asset.service';
import { DataTable, Column } from '@/components/tables/DataTable';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ChartCard, SentinelDonutChart } from '@/components/charts/Charts';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { KPICardSkeleton } from '@/components/shared/LoadingSkeleton';
import { Asset } from '@/types/asset.types';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';
import { AddAssetModal } from '@/components/modals/AddAssetModal';

import { exportToCsv } from '@/utils/exportCsv';

type AssetRow = Record<string, unknown> & Asset;

const typeIcon = (t: string) => {
  const icons: Record<string, React.ReactNode> = {
    server: <Server size={14} />, workstation: <Monitor size={14} />, network_device: <Network size={14} />,
    cloud_resource: <Cloud size={14} />, mobile: <Wifi size={14} />, iot: <Cpu size={14} />,
    application: <Package size={14} />, database: <Server size={14} />,
  };
  return icons[t] || <Package size={14} />;
};

type BadgeVariant = 'critical' | 'high' | 'medium' | 'low' | 'info' | 'success' | 'warning' | 'default';

const criticalityVariant = (c: string): BadgeVariant => ({ critical:'critical', high:'high', medium:'medium', low:'low' }[c] as BadgeVariant || 'default');
const statusVariant = (s: string): BadgeVariant => ({ active:'success', inactive:'default', maintenance:'warning', decommissioned:'default' }[s] as BadgeVariant || 'default');
const complianceVariant = (c: string): BadgeVariant => ({ compliant:'success', non_compliant:'critical', partial:'warning', unknown:'default' }[c || 'unknown'] as BadgeVariant || 'default');

export default function AssetInventoryPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [typeFilter, setTypeFilter] = useState('all');
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; ids: string[]; clearSelection?: () => void }>({ isOpen: false, ids: [] });
  const [isAddModalOpen, setIsAddModalOpen] = useState(false);

  const { data: stats, isLoading: statsLoading } = useQuery({ queryKey:['asset-stats'], queryFn: assetService.getStats });
  const { data: assets, isLoading: assetsLoading } = useQuery({
    queryKey:['assets', typeFilter],
    queryFn: () => assetService.getAssets(typeFilter !== 'all' ? { type: typeFilter } : undefined),
  });

  const deleteMutation = useMutation({
    mutationFn: async (ids: string[]) => {
      for (const id of ids) {
        await assetService.deleteAsset(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assets'] });
      queryClient.invalidateQueries({ queryKey: ['asset-stats'] });
      if (deleteDialog.clearSelection) deleteDialog.clearSelection();
      setDeleteDialog({ isOpen: false, ids: [] });
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete assets');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: AssetRow[]) => {
    exportToCsv('SentinelAI_Assets', [
      { header: 'Asset ID', key: 'id' },
      { header: 'Name', key: 'name' },
      { header: 'Type', key: 'type' },
      { header: 'Status', key: 'status' },
      { header: 'Criticality', key: 'criticality' },
      { header: 'IP Address', key: 'ipAddress' },
      { header: 'Owner', key: 'owner' },
      { header: 'Vulnerabilities', key: 'vulnerabilities' },
      { header: 'Compliance', key: 'complianceStatus' },
      { header: 'Created At', key: (row) => format(new Date(String((row as any).createdAt || new Date())), 'yyyy-MM-dd') }
    ], dataToExport);
  };

  const handleExport = () => {
    if (!assets?.data) return;
    exportData(assets.data as unknown as AssetRow[]);
  };

  const handleBulkExport = (selectedItems: AssetRow[], clearSelection: () => void) => {
    exportData(selectedItems);
    clearSelection();
  };

  const handleBulkDelete = (selectedItems: AssetRow[], clearSelection: () => void) => {
    setDeleteDialog({ isOpen: true, ids: selectedItems.map(item => String(item.id)), clearSelection });
  };

  const donutData = [
    { name:'Servers', value: stats?.byType?.server ?? 0, color:'#b4c5ff' },
    { name:'Workstations', value: stats?.byType?.workstation ?? 0, color:'#4cd7f6' },
    { name:'Network', value: stats?.byType?.network_device ?? 0, color:'#f59e0b' },
    { name:'Cloud', value: stats?.byType?.cloud_resource ?? 0, color:'#d0bcff' },
    { name:'Mobile', value: stats?.byType?.mobile ?? 0, color:'#34d399' },
    { name:'IoT', value: stats?.byType?.iot ?? 0, color:'#ffb4ab' },
    { name:'Application', value: stats?.byType?.application ?? 0, color:'#a78bfa' },
    { name:'Database', value: stats?.byType?.database ?? 0, color:'#f472b6' },
  ].filter(d => d.value > 0);

  const distributionCards = [
    {label:'Servers', type:'server', count:stats?.byType?.server ?? 0, icon:<Server size={24}/>, color:'text-primary', bg:'bg-primary/10'},
    {label:'Workstations', type:'workstation', count:stats?.byType?.workstation ?? 0, icon:<Monitor size={24}/>, color:'text-tertiary', bg:'bg-tertiary/10'},
    {label:'Network Devices', type:'network_device', count:stats?.byType?.network_device ?? 0, icon:<Network size={24}/>, color:'text-amber-400', bg:'bg-amber-400/10'},
    {label:'Cloud Resources', type:'cloud_resource', count:stats?.byType?.cloud_resource ?? 0, icon:<Cloud size={24}/>, color:'text-secondary', bg:'bg-secondary/10'},
    {label:'Mobile', type:'mobile', count:stats?.byType?.mobile ?? 0, icon:<Wifi size={24}/>, color:'text-emerald-400', bg:'bg-emerald-400/10'},
    {label:'IoT Devices', type:'iot', count:stats?.byType?.iot ?? 0, icon:<Cpu size={24}/>, color:'text-error', bg:'bg-error/10'},
    {label:'Applications', type:'application', count:stats?.byType?.application ?? 0, icon:<Package size={24}/>, color:'text-indigo-400', bg:'bg-indigo-400/10'},
    {label:'Databases', type:'database', count:stats?.byType?.database ?? 0, icon:<Server size={24}/>, color:'text-pink-400', bg:'bg-pink-400/10'},
  ];

  const typeFilters = ['all','server','workstation','network_device','cloud_resource','mobile','iot','application','database'];

  const columns: Column<AssetRow>[] = [
    { key:'name', label:'Asset Name', sortable:true, render:(v,row) => (
      <div className="flex items-center gap-2">
        <div className="w-7 h-7 rounded-lg bg-primary/10 flex items-center justify-center text-primary flex-shrink-0">{typeIcon(String(row.type))}</div>
        <div><p className="font-semibold text-on-surface text-[13px]">{String(v)}</p><p className="text-[11px] font-mono text-on-surface-variant">{row.ipAddress ? String(row.ipAddress) : ''}</p></div>
      </div>
    )},
    { key:'type', label:'Type', render:(v) => <span className="text-[12px] text-on-surface-variant capitalize">{String(v).replace(/_/g,' ')}</span> },
    { key:'criticality', label:'Criticality', sortable:true, render:(v) => <StatusBadge variant={criticalityVariant(String(v))} label={String(v)} size="sm" dot /> },
    { key:'status', label:'Status', render:(v) => <StatusBadge variant={statusVariant(String(v))} label={String(v)} size="sm" /> },
    { key:'vulnerabilities', label:'Vulns', sortable:true, render:(v) => <span className={cn('font-mono font-bold text-[13px]', Number(v)>10?'text-error':Number(v)>0?'text-amber-400':'text-emerald-400')}>{String(v)}</span> },
    { key:'patchLevel', label:'Patch Level', render:(v) => {
      const level = typeof v === 'number' && !isNaN(v) ? v : (v !== undefined && v !== null && !isNaN(Number(v)) ? Number(v) : 100);
      return (
        <div className="flex items-center gap-2">
          <div className="w-16 h-1.5 bg-surface-container-highest rounded-full overflow-hidden">
            <div className={cn('h-full rounded-full', level>=95?'bg-emerald-400':level>=80?'bg-primary':'bg-amber-400')} style={{width:`${level}%`}}/>
          </div>
          <span className="text-[11px] font-mono">{level}%</span>
        </div>
      );
    }},
    { key:'complianceStatus', label:'Compliance', render:(v) => <StatusBadge variant={complianceVariant(String(v||'unknown'))} label={String(v||'unknown').replace(/_/g,' ')} size="sm" /> },
    { key:'lastSeen', label:'Last Seen', sortable:true, render:(v) => <span className="text-[11px] font-mono text-on-surface-variant">{format(new Date(String(v)),'MMM d HH:mm')}</span> },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Enterprise Asset Inventory"
        subtitle="Discover, track, and manage all digital assets"
        icon={<Package size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button onClick={() => setIsAddModalOpen(true)} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Plus size={15} /> Add Asset
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {statsLoading ? Array.from({length:6}).map((_,i)=><KPICardSkeleton key={i}/>) : [
          { id:'total', label:'Total Assets', value: stats?.total?.toLocaleString() ?? 0, color:'primary' as const },
          { id:'active', label:'Active', value: stats?.active?.toLocaleString() ?? 0, color:'tertiary' as const },
          { id:'at-risk', label:'At Risk', value: stats?.atRisk ?? 0, color:'error' as const },
          { id:'critical', label:'Critical', value: stats?.critical ?? 0, color:'error' as const },
          { id:'vulns', label:'With Vulnerabilities', value: stats?.withVulnerabilities ?? 0, color:'warning' as const },
          { id:'discovered', label:'Discovered (24h)', value: stats?.discovered24h ?? 0, color:'tertiary' as const, trend:'up' as const, trendValue:`+${stats?.discovered24h ?? 0}` },
        ].map((k,i)=><KPICard key={k.id} {...k} index={i}/>)}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-4 gap-6">
        <ChartCard title="Asset Distribution" subtitle="By type">
          <SentinelDonutChart data={donutData} height={200} centerLabel="Total" centerValue={stats?.total?.toLocaleString() ?? "0"} />
        </ChartCard>
        <div className="xl:col-span-3 grid grid-cols-2 md:grid-cols-4 gap-4">
          {distributionCards.map((item) => (
            <motion.div
              key={item.label}
              whileHover={{scale:1.02}}
              onClick={() => setTypeFilter(item.type)}
              className={cn(
                "bg-surface-container border rounded-xl p-4 flex items-center gap-3 cursor-pointer transition-all",
                typeFilter === item.type ? "border-primary shadow-glow-primary/20" : "border-outline-variant/20 hover:border-primary/30"
              )}
            >
              <div className={cn('w-10 h-10 rounded-xl flex items-center justify-center', item.bg, item.color)}>{item.icon}</div>
              <div><p className="font-bold text-on-surface">{item.count.toLocaleString()}</p><p className="text-[11px] text-on-surface-variant">{item.label}</p></div>
            </motion.div>
          ))}
        </div>
      </div>

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex gap-2 mb-5">
          {typeFilters.map(f=>(
            <button key={f} onClick={()=>setTypeFilter(f)}
              className={cn('px-3 py-1.5 rounded-lg text-[12px] font-bold uppercase tracking-wide transition-all',
                typeFilter===f?'bg-primary text-white shadow-sm':'text-on-surface-variant hover:bg-surface-container-highest border border-outline-variant/30'
              )}>{f.replace(/_/g,' ')}
            </button>
          ))}
        </div>
        <DataTable columns={columns} data={(assets?.data ?? []) as unknown as AssetRow[]} loading={assetsLoading}
          selectable searchable searchPlaceholder="Search assets, IP, hostname..."
          onRowClick={(row)=>navigate(`/assets/${row.id}`)}
          onBulkExport={handleBulkExport}
          onBulkDelete={handleBulkDelete}
          actions={(row)=>(
            <button onClick={()=>navigate(`/assets/${row.id}`)} className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors">
              <Eye size={13}/>
            </button>
          )}
        />
      </div>

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete Assets"
        itemName={`${deleteDialog.ids.length} selected asset(s)`}
        description="Are you sure you want to delete the selected assets? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, ids: [] })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.ids)}
      />

      <AddAssetModal isOpen={isAddModalOpen} onClose={() => setIsAddModalOpen(false)} />
    </div>
  );
}
