import { useState } from 'react';
import { FileText, Plus, Download, Eye } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { DataTable, Column } from '@/components/tables/DataTable';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { CreatePolicyDialog } from '@/components/dialogs/CreatePolicyDialog';
import { format } from 'date-fns';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { policyService, Policy } from '@/services/policy.service';

import { exportToCsv } from '@/utils/exportCsv';

type PolicyRow = Policy & { [key: string]: any };

export default function PolicyManagementPage() {
  const queryClient = useQueryClient();
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; ids: string[]; clearSelection?: () => void }>({ isOpen: false, ids: [] });
  const [isCreateDialogOpen, setIsCreateDialogOpen] = useState(false);
  const [viewingPolicy, setViewingPolicy] = useState<Policy | null>(null);
  
  const { data: policiesData, isLoading: policiesLoading } = useQuery({
    queryKey: ['policies'],
    queryFn: () => policyService.getPolicies(),
  });

  const { data: stats } = useQuery({
    queryKey: ['policy-stats'],
    queryFn: () => policyService.getStats(),
  });

  const deleteMutation = useMutation({
    mutationFn: async (ids: string[]) => {
      for (const id of ids) {
        await policyService.deletePolicy(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['policies'] });
      queryClient.invalidateQueries({ queryKey: ['policyStats'] });
      if (deleteDialog.clearSelection) deleteDialog.clearSelection();
      setDeleteDialog({ isOpen: false, ids: [] });
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete policies');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: PolicyRow[]) => {
    exportToCsv('SentinelAI_Policies', [
      { header: 'Policy ID', key: 'id' },
      { header: 'Name', key: 'title' },
      { header: 'Type', key: 'category' },
      { header: 'Status', key: 'status' },
      { header: 'Version', key: 'version' },
      { header: 'Review Date', key: (row) => format(new Date(String((row as any).nextReview || new Date())), 'yyyy-MM-dd') },
      { header: 'Owner', key: 'owner' },
      { header: 'Created At', key: (row) => format(new Date(String((row as any).createdAt || new Date())), 'yyyy-MM-dd') }
    ], dataToExport);
  };

  const handleExport = () => {
    if (!policiesData?.data) return;
    exportData(policiesData.data as unknown as PolicyRow[]);
  };

  const handleBulkExport = (selectedItems: any[], clearSelection: () => void) => {
    exportData(selectedItems as PolicyRow[]);
    clearSelection();
  };

  const handleBulkDelete = (selectedItems: any[], clearSelection: () => void) => {
    setDeleteDialog({ isOpen: true, ids: selectedItems.map(item => String(item.id)), clearSelection });
  };

  const kpis = [
    { id: 'total', label: 'Total Policies', value: stats?.total ?? 0, color: 'primary' as const },
    { id: 'active', label: 'Active', value: stats?.active ?? 0, color: 'tertiary' as const },
    { id: 'review', label: 'Under Review', value: stats?.review ?? 0, color: 'warning' as const },
    { id: 'draft', label: 'Draft', value: stats?.draft ?? 0, color: 'default' as const },
    { id: 'overdue', label: 'Overdue Review', value: stats?.overdue ?? 0, color: 'error' as const },
  ];

  const columns: Column<Policy>[] = [
    {
      key: 'id', label: 'ID', width: 'w-24',
      render: (v) => <span className="font-mono text-[12px] text-primary font-semibold">{String(v)}</span>,
    },
    {
      key: 'title', label: 'Policy Title', sortable: true,
      render: (v, row) => (
        <div>
          <p className="font-semibold text-on-surface text-[13px]">{String(v)}</p>
          <p className="text-[11px] text-on-surface-variant">{String(row.category)} · {String(row.version)}</p>
        </div>
      ),
    },
    {
      key: 'status', label: 'Status',
      render: (v) => (
        <StatusBadge
          variant={String(v) === 'active' ? 'success' : String(v) === 'review' ? 'warning' : 'default'}
          label={String(v)}
          dot
        />
      ),
    },
    {
      key: 'owner', label: 'Owner',
      render: (v) => <span className="text-[12px] text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'lastReviewed', label: 'Last Reviewed', sortable: true,
      render: (v) => <span className="font-mono text-[12px] text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'nextReview', label: 'Next Review',
      render: (v) => {
        const isPast = new Date(String(v)) < new Date();
        return (
          <span className={`font-mono text-[12px] font-bold ${isPast ? 'text-error' : 'text-on-surface-variant'}`}>
            {String(v)}
          </span>
        );
      },
    },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Enterprise Policy Management"
        subtitle="Manage, review and enforce organizational security policies"
        icon={<FileText size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button onClick={() => setIsCreateDialogOpen(true)} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Plus size={15} /> New Policy
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
        {kpis.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <DataTable
          columns={columns}
          data={policiesData?.data ?? []}
          loading={policiesLoading}
          selectable
          searchable
          searchPlaceholder="Search policies..."
          onBulkExport={handleBulkExport}
          onBulkDelete={handleBulkDelete}
          actions={(row) => (
            <button
              onClick={() => setViewingPolicy(row)}
              title="View Policy Details"
              className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors"
            >
              <Eye size={13} />
            </button>
          )}
        />
      </div>

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete Policies"
        itemName={`${deleteDialog.ids.length} selected policy(s)`}
        description="Are you sure you want to delete the selected policies? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, ids: [] })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.ids)}
      />

      <CreatePolicyDialog 
        isOpen={isCreateDialogOpen}
        onClose={() => setIsCreateDialogOpen(false)}
        onSuccess={() => {
          queryClient.invalidateQueries({ queryKey: ['policies'] });
          queryClient.invalidateQueries({ queryKey: ['policy-stats'] });
        }}
      />

      {/* View Policy Details Modal */}
      {viewingPolicy && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
          <div className="bg-surface-container border border-outline-variant/30 rounded-2xl shadow-2xl w-full max-w-lg overflow-hidden animate-in fade-in zoom-in-95 duration-200">
            <div className="flex items-center justify-between p-5 border-b border-outline-variant/20 bg-surface-container-high/40">
              <div className="flex items-center gap-2.5">
                <div className="w-8 h-8 rounded-lg bg-primary/10 flex items-center justify-center text-primary">
                  <FileText size={18} />
                </div>
                <div>
                  <h2 className="text-base font-bold text-on-surface">{viewingPolicy.title}</h2>
                  <p className="text-xs font-mono text-on-surface-variant">{String(viewingPolicy.policyId ?? viewingPolicy.id)}</p>
                </div>
              </div>
              <button
                onClick={() => setViewingPolicy(null)}
                className="w-8 h-8 rounded-lg flex items-center justify-center text-on-surface-variant hover:bg-surface-container-highest transition-colors"
              >
                ✕
              </button>
            </div>

            <div className="p-6 space-y-4">
              <div className="grid grid-cols-2 gap-4 text-xs">
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Framework</p>
                  <p className="font-bold text-on-surface mt-0.5">{String(viewingPolicy.framework ?? 'General')}</p>
                </div>
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Category</p>
                  <p className="font-bold text-on-surface mt-0.5">{viewingPolicy.category}</p>
                </div>
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Version</p>
                  <p className="font-mono text-on-surface mt-0.5">{viewingPolicy.version || 'v1.0'}</p>
                </div>
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Status</p>
                  <div className="mt-1">
                    <StatusBadge variant={viewingPolicy.status === 'active' ? 'success' : 'default'} label={viewingPolicy.status} size="sm" />
                  </div>
                </div>
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Review Date</p>
                  <p className="font-mono text-on-surface mt-0.5">{String(viewingPolicy.nextReview ?? viewingPolicy.reviewDate ?? 'N/A')}</p>
                </div>
                <div>
                  <p className="text-on-surface-variant/70 uppercase font-semibold">Owner</p>
                  <p className="text-on-surface mt-0.5">{viewingPolicy.owner || 'Unassigned'}</p>
                </div>
              </div>

              {viewingPolicy.description && (
                <div className="pt-3 border-t border-outline-variant/15">
                  <p className="text-xs text-on-surface-variant/70 uppercase font-semibold mb-1">Description / Requirements</p>
                  <p className="text-xs text-on-surface leading-relaxed whitespace-pre-wrap bg-surface-container-high/30 p-3 rounded-lg border border-outline-variant/20">
                    {String(viewingPolicy.description)}
                  </p>
                </div>
              )}

              <div className="flex justify-end pt-4 border-t border-outline-variant/20">
                <button
                  onClick={() => setViewingPolicy(null)}
                  className="px-4 py-2 rounded-lg bg-surface-container-highest hover:bg-surface-container-high text-on-surface text-xs font-semibold transition-colors"
                >
                  Close
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
