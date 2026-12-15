import React, { useState } from 'react';
import { Users, Loader2, X } from 'lucide-react';
import { adminService } from '@/services/admin.service';
import { useMutation } from '@tanstack/react-query';

interface CreateUserDialogProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export function CreateUserDialog({ isOpen, onClose, onSuccess }: CreateUserDialogProps) {
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    role: 'EMPLOYEE',
    department: '',
    password: '',
    confirmPassword: ''
  });

  const [error, setError] = useState('');

  const mutation = useMutation({
    mutationFn: async (data: typeof formData) => {
      const payload: any = {
        name: data.name,
        email: data.email,
        role: data.role,
        department: data.department || undefined
      };

      if (data.role === 'ISSUE_SOLVER' || data.role === 'EMPLOYEE') {
        if (!data.password || !data.confirmPassword) {
          throw new Error(`Password and confirmation are required for ${data.role === 'EMPLOYEE' ? 'Employee' : 'Issue Solver'}`);
        }
        if (data.password !== data.confirmPassword) {
          throw new Error('Passwords do not match');
        }
        payload.password = data.password;
        payload.confirmPassword = data.confirmPassword;
      }

      return adminService.createUser(payload);
    },
    onSuccess: () => {
      onSuccess();
      onClose();
      setFormData({ name: '', email: '', role: 'EMPLOYEE', department: '', password: '', confirmPassword: '' });
      setError('');
    },
    onError: (err: any) => {
      setError(err.response?.data?.message || err.message || 'Failed to create user');
    }
  });

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    mutation.mutate(formData);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div 
        className="bg-surface border border-outline-variant/30 rounded-xl shadow-2xl max-w-lg w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200"
        role="dialog"
        aria-modal="true"
      >
        <div className="flex items-center justify-between p-6 border-b border-outline-variant/20">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center text-primary">
              <Users size={20} />
            </div>
            <div>
              <h2 className="text-xl font-bold text-on-surface">Add User</h2>
              <p className="text-sm text-on-surface-variant">Provision a new account for the platform.</p>
            </div>
          </div>
          <button 
            onClick={onClose}
            className="w-8 h-8 flex items-center justify-center rounded-full hover:bg-surface-container-highest text-on-surface-variant transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="p-3 rounded bg-error/10 border border-error/20 text-error text-sm">
              {error}
            </div>
          )}
          
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Name <span className="text-error">*</span></label>
              <input 
                required 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.name} 
                onChange={e => setFormData({ ...formData, name: e.target.value })} 
                placeholder="John Doe"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Email <span className="text-error">*</span></label>
              <input 
                required 
                type="email" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.email} 
                onChange={e => setFormData({ ...formData, email: e.target.value })} 
                placeholder="john@example.com"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Role <span className="text-error">*</span></label>
              <select 
                required 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.role} 
                onChange={e => setFormData({ ...formData, role: e.target.value })}
              >
                <option value="EMPLOYEE">Employee</option>
                <option value="ISSUE_SOLVER">Issue Solver</option>
                <option value="SECURITY_ANALYST">Security Analyst</option>
                <option value="ADMIN">System Admin</option>
                <option value="SUPER_ADMIN">Super Admin</option>
              </select>
            </div>
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Department</label>
              <input 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.department} 
                onChange={e => setFormData({ ...formData, department: e.target.value })} 
                placeholder="e.g. IT Security"
              />
            </div>
          </div>

          {(formData.role === 'ISSUE_SOLVER' || formData.role === 'EMPLOYEE') && (
            <>
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <label className="text-sm font-semibold text-on-surface">Initial Password <span className="text-error">*</span></label>
                  <input 
                    required 
                    type="password" 
                    className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                    value={formData.password} 
                    onChange={e => setFormData({ ...formData, password: e.target.value })} 
                  />
                </div>
                <div className="space-y-1.5">
                  <label className="text-sm font-semibold text-on-surface">Confirm Password <span className="text-error">*</span></label>
                  <input 
                    required 
                    type="password" 
                    className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                    value={formData.confirmPassword} 
                    onChange={e => setFormData({ ...formData, confirmPassword: e.target.value })} 
                  />
                </div>
              </div>
              {formData.role === 'EMPLOYEE' && (
                <div className="p-3.5 rounded-lg bg-primary/5 border border-primary/20 text-on-surface-variant text-xs flex items-center gap-2.5">
                  <span className="font-semibold text-primary">Dual Login:</span>
                  <span>Employees can sign in with Email & Password or via Google Sign-In matching this email.</span>
                </div>
              )}
            </>
          )}
          
          <div className="pt-4 flex justify-end gap-3 border-t border-outline-variant/20 mt-6">
            <button
              type="button"
              onClick={onClose}
              disabled={mutation.isPending}
              className="px-4 py-2 text-sm font-semibold text-on-surface hover:bg-surface-container-highest rounded-lg transition-colors disabled:opacity-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={mutation.isPending}
              className="px-4 py-2 text-sm font-semibold bg-primary text-white rounded-lg flex items-center gap-2 hover:bg-primary/90 transition-colors disabled:opacity-70 shadow-lg shadow-primary/20"
            >
              {mutation.isPending ? <Loader2 size={16} className="animate-spin" /> : null}
              {mutation.isPending ? 'Creating...' : 'Create User'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
