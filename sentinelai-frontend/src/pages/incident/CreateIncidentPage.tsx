import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, Save, ArrowLeft, Loader2, Info } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { incidentService } from '@/services/incident.service';
import { Incident, IncidentCategory } from '@/types/incident.types';
import { Severity } from '@/types/common.types';

const severities: Severity[] = ['critical', 'high', 'medium', 'low', 'info'];
const categories: IncidentCategory[] = [
  'malware', 'phishing', 'data_breach', 'unauthorized_access', 'ddos', 
  'insider_threat', 'ransomware', 'vulnerability_exploit', 'social_engineering', 'other'
];

export default function CreateIncidentPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [formData, setFormData] = useState<Partial<Incident>>({
    title: '',
    description: '',
    severity: 'medium' as Severity,
    category: 'other' as IncidentCategory,
  });
  
  const [error, setError] = useState<string | null>(null);

  const { mutate: submitIncident, isPending } = useMutation({
    mutationFn: (data: Partial<Incident>) => incidentService.createIncident(data),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['incidents'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-recent-incidents'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-kpis'] });
      queryClient.invalidateQueries({ queryKey: ['incident-stats'] });
      navigate(`/incidents/${data.id}`);
    },
    onError: (err: any) => {
      const msg = err.response?.data?.message || 'Failed to create incident. Please check your inputs.';
      setError(msg);
    }
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!formData.title || !formData.description || !formData.severity || !formData.category) {
      setError('Title, description, severity, and category are required.');
      return;
    }
    submitIncident(formData);
  };

  return (
    <div className="p-6 space-y-6 max-w-4xl mx-auto">
      <div className="flex items-center gap-3 text-on-surface-variant hover:text-primary cursor-pointer mb-2 w-fit transition-colors" onClick={() => navigate('/incidents')}>
        <ArrowLeft size={16} />
        <span className="text-sm font-medium">Back to Incidents</span>
      </div>
      
      <PageHeader
        title="Report New Incident"
        subtitle="Create a new security incident record"
        icon={<AlertTriangle size={22} />}
      />

      <div className="bg-surface-container border border-outline-variant/20 rounded-xl overflow-hidden glass-panel">
        <form onSubmit={handleSubmit} className="p-6 space-y-6">
          {error && (
            <div className="p-4 bg-error/10 border border-error/20 rounded-lg flex gap-3 text-error">
              <Info size={18} className="flex-shrink-0 mt-0.5" />
              <p className="text-sm font-medium">{error}</p>
            </div>
          )}

          <div className="space-y-4">
            <div>
              <label className="block text-sm font-medium text-on-surface mb-1.5">Title <span className="text-error">*</span></label>
              <input
                type="text"
                className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-4 py-2.5 text-on-surface focus:outline-none focus:border-primary/50 focus:ring-1 focus:ring-primary/50 transition-all"
                placeholder="e.g., Suspicious login activity detected"
                value={formData.title}
                onChange={e => setFormData({ ...formData, title: e.target.value })}
                required
              />
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-on-surface mb-1.5">Severity <span className="text-error">*</span></label>
                <select
                  className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-4 py-2.5 text-on-surface focus:outline-none focus:border-primary/50 focus:ring-1 focus:ring-primary/50 transition-all capitalize"
                  value={formData.severity}
                  onChange={e => setFormData({ ...formData, severity: e.target.value as Severity })}
                  required
                >
                  {severities.map(s => <option key={s} value={s}>{s}</option>)}
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-on-surface mb-1.5">Category <span className="text-error">*</span></label>
                <select
                  className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-4 py-2.5 text-on-surface focus:outline-none focus:border-primary/50 focus:ring-1 focus:ring-primary/50 transition-all capitalize"
                  value={formData.category}
                  onChange={e => setFormData({ ...formData, category: e.target.value as IncidentCategory })}
                  required
                >
                  {categories.map(c => <option key={c} value={c}>{c.replace(/_/g, ' ')}</option>)}
                </select>
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-on-surface mb-1.5">Description <span className="text-error">*</span></label>
              <textarea
                className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-4 py-3 text-on-surface focus:outline-none focus:border-primary/50 focus:ring-1 focus:ring-primary/50 transition-all min-h-[120px]"
                placeholder="Detailed description of the incident..."
                value={formData.description}
                onChange={e => setFormData({ ...formData, description: e.target.value })}
                required
              />
            </div>
          </div>

          <div className="pt-4 border-t border-outline-variant/20 flex justify-end gap-3">
            <button
              type="button"
              onClick={() => navigate('/incidents')}
              className="px-5 py-2.5 rounded-lg border border-outline-variant/40 text-on-surface-variant font-medium hover:bg-surface-container-highest transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isPending}
              className="px-5 py-2.5 rounded-lg bg-primary text-white font-bold hover:bg-primary/90 transition-all flex items-center gap-2 shadow-sm disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {isPending ? <Loader2 size={18} className="animate-spin" /> : <Save size={18} />}
              {isPending ? 'Creating...' : 'Create Incident'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
