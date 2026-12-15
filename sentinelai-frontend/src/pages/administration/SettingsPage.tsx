import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Settings, Save } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { apiClient } from '@/lib/apiClient';

export default function SettingsPage() {
  const queryClient = useQueryClient();
  const [formData, setFormData] = useState({ mfaEnforced: false, sessionTimeout: 30 });

  const { data: settings, isLoading } = useQuery({
    queryKey: ['settings'],
    queryFn: async () => {
      const { data } = await apiClient.get('/api/v1/administration/settings');
      return data.data;
    }
  });

  useEffect(() => {
    if (settings) setFormData(settings);
  }, [settings]);

  const mutation = useMutation({
    mutationFn: async (updatedSettings: any) => {
      const { data } = await apiClient.put('/api/v1/administration/settings', updatedSettings);
      return data;
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['settings'] });
      alert('Settings saved successfully');
    },
    onError: (err: any) => alert(err.response?.data?.message || 'Failed to save settings')
  });

  return (
    <div className="p-6 space-y-6">
      <PageHeader title="Platform Settings" subtitle="Manage global configuration" icon={<Settings size={22} />} />
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 max-w-2xl">
        {isLoading ? <p>Loading...</p> : (
          <form onSubmit={(e) => { e.preventDefault(); mutation.mutate(formData); }} className="space-y-4">
            <div>
              <label className="flex items-center gap-2">
                <input type="checkbox" checked={formData.mfaEnforced} onChange={e => setFormData({...formData, mfaEnforced: e.target.checked})} className="rounded bg-surface-container-high border-outline-variant/30 text-primary focus:ring-primary" />
                <span className="text-sm font-medium text-on-surface">Enforce MFA Globally</span>
              </label>
            </div>
            <div>
              <label className="block text-sm font-medium text-on-surface mb-1">Session Timeout (minutes)</label>
              <input type="number" value={formData.sessionTimeout} onChange={e => setFormData({...formData, sessionTimeout: parseInt(e.target.value) || 30})} className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3 py-2 text-on-surface focus:border-primary focus:outline-none transition-colors" />
            </div>
            <button type="submit" disabled={mutation.isPending} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Save size={15} /> Save Settings
            </button>
          </form>
        )}
      </div>
    </div>
  );
}