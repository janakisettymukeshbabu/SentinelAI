import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X } from 'lucide-react';
import { riskService } from '@/services/risk.service';

export function AddRiskModal({ isOpen, onClose }: { isOpen: boolean; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [formData, setFormData] = useState({ title: '', description: '', category: 'technical', likelihood: 3, impact: 3, owner: '' });

  const mutation = useMutation({
    mutationFn: () => riskService.createRisk({
      ...formData,
      description: formData.description.trim() || formData.title.trim(),
      status: 'identified'
    } as any),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['risks'] });
      queryClient.invalidateQueries({ queryKey: ['riskStats'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-kpis'] });
      onClose();
    },
    onError: (err: any) => {
      const msg = err.response?.data?.message || err.response?.data?.data?.[0]?.message || 'Failed to add risk';
      alert(msg);
    }
  });

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
      <div className="bg-surface-container rounded-xl shadow-lg w-full max-w-md overflow-hidden">
        <div className="flex items-center justify-between p-4 border-b border-outline-variant/20">
          <h2 className="text-lg font-bold text-on-surface">Add Risk</h2>
          <button onClick={onClose} className="text-on-surface-variant hover:text-on-surface">
            <X size={20} />
          </button>
        </div>
        <form onSubmit={(e) => { e.preventDefault(); mutation.mutate(); }} className="p-4 space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1">Risk Title</label>
            <input required type="text" value={formData.title} onChange={e => setFormData({...formData, title: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Description</label>
            <textarea value={formData.description} onChange={e => setFormData({...formData, description: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none resize-none" rows={2} placeholder="Risk description and details..." />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Category</label>
            <select value={formData.category} onChange={e => setFormData({...formData, category: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none">
              <option value="technical">Technical</option>
              <option value="operational">Operational</option>
              <option value="compliance">Compliance</option>
            </select>
          </div>
          <div className="flex gap-4">
            <div className="flex-1">
              <label className="block text-sm font-medium mb-1">Likelihood (1-5)</label>
              <input required type="number" min="1" max="5" value={formData.likelihood} onChange={e => setFormData({...formData, likelihood: Number(e.target.value)})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
            </div>
            <div className="flex-1">
              <label className="block text-sm font-medium mb-1">Impact (1-5)</label>
              <input required type="number" min="1" max="5" value={formData.impact} onChange={e => setFormData({...formData, impact: Number(e.target.value)})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-4">
            <button type="button" onClick={onClose} className="px-4 py-2 rounded-lg border border-outline-variant/30 text-sm hover:bg-surface-container-highest transition-colors">Cancel</button>
            <button type="submit" disabled={mutation.isPending} className="px-4 py-2 bg-primary text-white rounded-lg text-sm font-bold hover:brightness-110 transition-colors">Save Risk</button>
          </div>
        </form>
      </div>
    </div>
  );
}