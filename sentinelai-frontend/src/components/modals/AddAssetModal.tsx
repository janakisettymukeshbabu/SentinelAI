import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X } from 'lucide-react';
import { assetService } from '@/services/asset.service';

export function AddAssetModal({ isOpen, onClose }: { isOpen: boolean; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [formData, setFormData] = useState({ name: '', type: 'server', ipAddress: '', owner: '' });

  const mutation = useMutation({
    mutationFn: () => assetService.createAsset({ ...formData, status: 'active', criticality: 'medium', vulnerabilities: 0, patchLevel: 100 } as any),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['assets'] });
      queryClient.invalidateQueries({ queryKey: ['asset-stats'] });
      onClose();
    },
    onError: (err: any) => alert(err.response?.data?.message || 'Failed to add asset')
  });

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-sm p-4">
      <div className="bg-surface-container rounded-xl shadow-lg w-full max-w-md overflow-hidden">
        <div className="flex items-center justify-between p-4 border-b border-outline-variant/20">
          <h2 className="text-lg font-bold text-on-surface">Add Asset</h2>
          <button onClick={onClose} className="text-on-surface-variant hover:text-on-surface">
            <X size={20} />
          </button>
        </div>
        <form onSubmit={(e) => { e.preventDefault(); mutation.mutate(); }} className="p-4 space-y-4">
          <div>
            <label className="block text-sm font-medium mb-1">Asset Name</label>
            <input required type="text" value={formData.name} onChange={e => setFormData({...formData, name: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Type</label>
            <select value={formData.type} onChange={e => setFormData({...formData, type: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none">
              <option value="server">Server</option>
              <option value="workstation">Workstation</option>
              <option value="network_device">Network Device</option>
              <option value="cloud_resource">Cloud Resource</option>
              <option value="mobile">Mobile</option>
              <option value="iot">IoT Device</option>
              <option value="application">Application</option>
              <option value="database">Database</option>
            </select>
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">IP Address</label>
            <input type="text" value={formData.ipAddress} onChange={e => setFormData({...formData, ipAddress: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium mb-1">Owner</label>
            <input type="text" value={formData.owner} onChange={e => setFormData({...formData, owner: e.target.value})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-sm focus:border-primary focus:outline-none" />
          </div>
          <div className="flex justify-end gap-2 pt-4">
            <button type="button" onClick={onClose} className="px-4 py-2 rounded-lg border border-outline-variant/30 text-sm hover:bg-surface-container-highest transition-colors">Cancel</button>
            <button type="submit" disabled={mutation.isPending} className="px-4 py-2 bg-primary text-white rounded-lg text-sm font-bold hover:brightness-110 transition-colors">Save Asset</button>
          </div>
        </form>
      </div>
    </div>
  );
}