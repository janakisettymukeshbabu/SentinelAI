import React from 'react';
import { User as UserIcon, X, Shield, Calendar, Building, Mail, Clock, CheckCircle2 } from 'lucide-react';
import { AdminUser } from '@/services/admin.service';
import { StatusBadge } from '@/components/shared/StatusBadge';

interface ViewUserDialogProps {
  isOpen: boolean;
  onClose: () => void;
  user: AdminUser | null;
}

export function ViewUserDialog({ isOpen, onClose, user }: ViewUserDialogProps) {
  if (!isOpen || !user) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div
        className="bg-surface border border-outline-variant/30 rounded-xl shadow-2xl max-w-lg w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200"
        role="dialog"
        aria-modal="true"
      >
        <div className="flex items-center justify-between p-6 border-b border-outline-variant/20">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center text-primary font-bold">
              {user.name?.charAt(0) || <UserIcon size={20} />}
            </div>
            <div>
              <h2 className="text-xl font-bold text-on-surface">{user.name}</h2>
              <p className="text-sm text-on-surface-variant">{user.email}</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="w-8 h-8 flex items-center justify-center rounded-full hover:bg-surface-container-highest text-on-surface-variant transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        <div className="p-6 space-y-5">
          <div className="grid grid-cols-2 gap-4">
            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <Shield size={13} />
                <span>Role</span>
              </div>
              <p className="text-sm font-semibold text-on-surface uppercase">{user.role}</p>
            </div>

            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <CheckCircle2 size={13} />
                <span>Status</span>
              </div>
              <div className="mt-0.5">
                <StatusBadge
                  variant={user.status === 'active' ? 'success' : user.status === 'locked' ? 'critical' : 'default'}
                  label={user.status}
                  size="sm"
                  dot
                />
              </div>
            </div>

            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <Building size={13} />
                <span>Department</span>
              </div>
              <p className="text-sm font-semibold text-on-surface">{user.department || 'Not Assigned'}</p>
            </div>

            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <Shield size={13} />
                <span>MFA Status</span>
              </div>
              <p className={`text-sm font-semibold ${user.mfaEnabled ? 'text-emerald-400' : 'text-error'}`}>
                {user.mfaEnabled ? 'Enabled' : 'Disabled'}
              </p>
            </div>

            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <Clock size={13} />
                <span>Last Login</span>
              </div>
              <p className="text-sm font-mono text-on-surface-variant">{user.lastLogin || 'Never'}</p>
            </div>

            <div className="bg-surface-container-high/40 p-3 rounded-lg border border-outline-variant/20">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1">
                <Calendar size={13} />
                <span>Created At</span>
              </div>
              <p className="text-sm font-mono text-on-surface-variant">
                {user.createdAt ? new Date(user.createdAt).toLocaleDateString() : 'N/A'}
              </p>
            </div>
          </div>

          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-2">
              Permissions ({user.permissions?.length || 0})
            </h3>
            {user.permissions && user.permissions.length > 0 ? (
              <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto pr-1">
                {user.permissions.map((perm) => (
                  <span
                    key={perm}
                    className="px-2 py-0.5 text-[11px] font-mono rounded bg-surface-container-highest text-on-surface-variant border border-outline-variant/20"
                  >
                    {perm}
                  </span>
                ))}
              </div>
            ) : (
              <p className="text-xs text-on-surface-variant italic">No explicit individual permissions assigned (inherits from role).</p>
            )}
          </div>
        </div>

        <div className="flex justify-end p-4 border-t border-outline-variant/20 bg-surface-container-low">
          <button
            onClick={onClose}
            className="px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm font-semibold rounded-lg transition-all"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
