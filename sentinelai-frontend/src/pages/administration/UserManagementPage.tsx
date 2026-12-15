import { useState } from 'react';
import { Users, Plus, Download, Shield, Lock, Eye, Edit, Trash2 } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { DataTable, Column } from '@/components/tables/DataTable';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { CreateUserDialog } from '@/components/dialogs/CreateUserDialog';
import { ViewUserDialog } from '@/components/dialogs/ViewUserDialog';
import { EditUserDialog } from '@/components/dialogs/EditUserDialog';
import { exportToCsv } from '@/utils/exportCsv';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { adminService, AdminUser } from '@/services/admin.service';

export default function UserManagementPage() {
  const queryClient = useQueryClient();
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; ids: string[]; name: string; clearSelection?: () => void }>({ isOpen: false, ids: [], name: '' });
  const [isCreateDialogOpen, setIsCreateDialogOpen] = useState(false);
  const [viewUser, setViewUser] = useState<AdminUser | null>(null);
  const [editUser, setEditUser] = useState<AdminUser | null>(null);

  const { data: usersData } = useQuery({
    queryKey: ['admin-users'],
    queryFn: () => adminService.searchUsers(),
  });

  const { data: stats } = useQuery({
    queryKey: ['admin-users-stats'],
    queryFn: () => adminService.getStats(),
  });

  const deleteMutation = useMutation({
    mutationFn: async (ids: string[]) => {
      for (const id of ids) {
        await adminService.deleteUser(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      queryClient.invalidateQueries({ queryKey: ['admin-users-stats'] });
      if (deleteDialog.clearSelection) deleteDialog.clearSelection();
      setDeleteDialog({ isOpen: false, ids: [], name: '' });
      alert('User(s) deleted successfully');
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete user(s)');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: AdminUser[]) => {
    exportToCsv('SentinelAI_Users', [
      { header: 'ID', key: 'id' },
      { header: 'Name', key: 'name' },
      { header: 'Email', key: 'email' },
      { header: 'Role', key: 'role' },
      { header: 'Department', key: 'department' },
      { header: 'Status', key: 'status' },
      { header: 'MFA Enabled', key: 'mfaEnabled' },
      { header: 'Last Login', key: 'lastLogin' },
    ], dataToExport);
  };

  const handleExport = () => {
    if (!usersData?.data) return;
    exportData(usersData.data);
  };

  const handleBulkExport = (selectedItems: AdminUser[], clearSelection: () => void) => {
    exportData(selectedItems);
    clearSelection();
  };

  const handleBulkDelete = (selectedItems: AdminUser[], clearSelection: () => void) => {
    setDeleteDialog({ isOpen: true, ids: selectedItems.map(item => item.id), name: `${selectedItems.length} selected user(s)`, clearSelection });
  };

  const kpis = [
    { id: 'total', label: 'Total Users', value: stats?.total ?? 0, color: 'primary' as const },
    { id: 'active', label: 'Active', value: stats?.active ?? 0, color: 'tertiary' as const },
    { id: 'inactive', label: 'Inactive', value: stats?.inactive ?? 0, color: 'default' as const },
    { id: 'locked', label: 'Locked', value: stats?.locked ?? 0, color: 'error' as const },
    { id: 'mfa', label: 'MFA Enabled', value: `${stats?.mfaEnabledPercent ?? 0}%`, color: 'tertiary' as const },
    { id: 'admins', label: 'Admins', value: stats?.admins ?? 0, color: 'warning' as const },
  ];

  const columns: Column<AdminUser>[] = [
    {
      key: 'name', label: 'User', sortable: true,
      render: (v, row) => (
        <div className="flex items-center gap-3">
          <div className="w-8 h-8 rounded-full bg-primary/20 flex items-center justify-center text-primary font-bold text-sm flex-shrink-0">
            {String(v).charAt(0)}
          </div>
          <div>
            <p className="font-semibold text-on-surface text-[13px]">{String(v)}</p>
            <p className="text-[11px] text-on-surface-variant">{String(row.email)}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'role', label: 'Role',
      render: (v) => <span className="text-[12px] font-semibold text-on-surface">{String(v)}</span>,
    },
    {
      key: 'department', label: 'Department',
      render: (v) => <span className="text-[12px] text-on-surface-variant">{String(v)}</span>,
    },
    {
      key: 'status', label: 'Status',
      render: (v) => (
        <StatusBadge
          variant={String(v) === 'active' ? 'success' : String(v) === 'locked' ? 'critical' : 'default'}
          label={String(v)}
          size="sm"
          dot
        />
      ),
    },
    {
      key: 'mfaEnabled', label: 'MFA',
      render: (v) => v
        ? <span className="text-[11px] text-emerald-400 font-bold flex items-center gap-1"><Shield size={11} /> Enabled</span>
        : <span className="text-[11px] text-error font-bold flex items-center gap-1"><Lock size={11} /> Disabled</span>,
    },
    {
      key: 'lastLogin', label: 'Last Login',
      render: (v) => <span className="text-[12px] font-mono text-on-surface-variant">{String(v)}</span>,
    },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="User & Role Management"
        subtitle="Manage users, roles, and access permissions across the platform"
        icon={<Users size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export
            </button>
            <button onClick={() => setIsCreateDialogOpen(true)} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Plus size={15} /> Add User
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpis.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <DataTable
          columns={columns}
          data={usersData?.data ?? []}
          selectable
          searchable
          searchPlaceholder="Search users, email, role..."
          onBulkExport={handleBulkExport}
          onBulkDelete={handleBulkDelete}
          actions={(row) => (
            <div className="flex items-center gap-1">
              <button 
                onClick={() => setViewUser(row)}
                title="View User Details"
                className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-primary hover:bg-primary/10 rounded transition-colors"
              >
                <Eye size={13} />
              </button>
              <button 
                onClick={() => setEditUser(row)}
                title="Edit User"
                className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-amber-400 hover:bg-amber-400/10 rounded transition-colors"
              >
                <Edit size={13} />
              </button>
              <button 
                onClick={() => setDeleteDialog({ isOpen: true, ids: [row.id], name: row.name })}
                title="Delete User"
                className="w-7 h-7 flex items-center justify-center text-on-surface-variant hover:text-error hover:bg-error/10 rounded transition-colors"
              >
                <Trash2 size={13} />
              </button>
            </div>
          )}
        />
      </div>

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete User"
        itemName={deleteDialog.name}
        description="Are you sure you want to delete? This action cannot be undone and will revoke all access."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, ids: [], name: '' })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.ids)}
      />

      <CreateUserDialog 
        isOpen={isCreateDialogOpen}
        onClose={() => setIsCreateDialogOpen(false)}
        onSuccess={() => {
          queryClient.invalidateQueries({ queryKey: ['admin-users'] });
          queryClient.invalidateQueries({ queryKey: ['admin-users-stats'] });
        }}
      />

      <ViewUserDialog
        isOpen={!!viewUser}
        user={viewUser}
        onClose={() => setViewUser(null)}
      />

      <EditUserDialog
        isOpen={!!editUser}
        user={editUser}
        onClose={() => setEditUser(null)}
        onSuccess={() => {
          queryClient.invalidateQueries({ queryKey: ['admin-users'] });
          queryClient.invalidateQueries({ queryKey: ['admin-users-stats'] });
        }}
      />
    </div>
  );
}
