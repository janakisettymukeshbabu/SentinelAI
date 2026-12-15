import React, { useState } from 'react';
import { FileText, Loader2, X } from 'lucide-react';
import { policyService } from '@/services/policy.service';
import { useMutation } from '@tanstack/react-query';

interface CreatePolicyDialogProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export function CreatePolicyDialog({ isOpen, onClose, onSuccess }: CreatePolicyDialogProps) {
  const [formData, setFormData] = useState({
    title: '',
    category: '',
    version: '1.0',
    owner: '',
    description: ''
  });

  const [error, setError] = useState('');

  const mutation = useMutation({
    mutationFn: async (data: typeof formData) => {
      return policyService.createPolicy(data);
    },
    onSuccess: () => {
      onSuccess();
      onClose();
      setFormData({ title: '', category: '', version: '1.0', owner: '', description: '' });
      setError('');
    },
    onError: (err: any) => {
      setError(err.response?.data?.message || err.message || 'Failed to create policy');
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
              <FileText size={20} />
            </div>
            <div>
              <h2 className="text-xl font-bold text-on-surface">New Policy</h2>
              <p className="text-sm text-on-surface-variant">Create a new organizational policy.</p>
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
          
          <div className="grid grid-cols-1 gap-4">
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Title <span className="text-error">*</span></label>
              <input 
                required 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.title} 
                onChange={e => setFormData({ ...formData, title: e.target.value })} 
                placeholder="e.g. Acceptable Use Policy"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Category <span className="text-error">*</span></label>
              <input 
                required 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.category} 
                onChange={e => setFormData({ ...formData, category: e.target.value })} 
                placeholder="e.g. Access Control"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Version</label>
              <input 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.version} 
                onChange={e => setFormData({ ...formData, version: e.target.value })} 
                placeholder="1.0"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4">
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Owner</label>
              <input 
                type="text" 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary" 
                value={formData.owner} 
                onChange={e => setFormData({ ...formData, owner: e.target.value })} 
                placeholder="e.g. IT Security Team"
              />
            </div>
            <div className="space-y-1.5">
              <label className="text-sm font-semibold text-on-surface">Description</label>
              <textarea 
                className="w-full px-3 py-2 bg-surface border border-outline-variant rounded-lg text-on-surface focus:outline-none focus:border-primary focus:ring-1 focus:ring-primary resize-none h-20" 
                value={formData.description} 
                onChange={e => setFormData({ ...formData, description: e.target.value })} 
                placeholder="Brief description of the policy scope..."
              />
            </div>
          </div>
          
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
              {mutation.isPending ? 'Creating...' : 'Create Policy'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
