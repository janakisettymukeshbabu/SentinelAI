import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X, Loader2, CheckSquare } from 'lucide-react';
import { complianceService } from '@/services/compliance.service';

interface NewAssessmentModalProps {
  isOpen: boolean;
  onClose: () => void;
  frameworkOptions?: { framework: string; displayName: string }[];
}

const DEFAULT_FRAMEWORKS = [
  { framework: 'ISO27001', displayName: 'ISO 27001' },
  { framework: 'SOC2', displayName: 'SOC 2' },
  { framework: 'NIST', displayName: 'NIST CSF' },
  { framework: 'GDPR', displayName: 'GDPR' },
  { framework: 'PCI_DSS', displayName: 'PCI DSS' },
  { framework: 'HIPAA', displayName: 'HIPAA' },
  { framework: 'CIS', displayName: 'CIS Controls' },
  { framework: 'CMMC', displayName: 'CMMC' },
];

export function NewAssessmentModal({ isOpen, onClose, frameworkOptions }: NewAssessmentModalProps) {
  const queryClient = useQueryClient();
  const availableFrameworks = (frameworkOptions && frameworkOptions.length > 0) ? frameworkOptions : DEFAULT_FRAMEWORKS;

  const [formData, setFormData] = useState({
    name: '',
    framework: availableFrameworks[0]?.framework || 'ISO27001',
    description: '',
    leadAssessor: '',
    targetDate: '',
  });

  const [error, setError] = useState<string | null>(null);

  const mutation = useMutation({
    mutationFn: () => {
      const payload: { name: string; framework: string; description?: string; leadAssessor?: string; targetDate?: string } = {
        name: formData.name.trim(),
        framework: formData.framework,
      };
      if (formData.description.trim()) payload.description = formData.description.trim();
      if (formData.targetDate) {
        const parsed = new Date(formData.targetDate);
        if (!isNaN(parsed.getTime())) {
          payload.targetDate = parsed.toISOString();
        }
      }

      return complianceService.createAssessment(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['compliance-frameworks'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-stats'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-assessments'] });
      setFormData({
        name: '',
        framework: availableFrameworks[0]?.framework || 'ISO27001',
        description: '',
        leadAssessor: '',
        targetDate: '',
      });
      setError(null);
      onClose();
    },
    onError: (err: any) => {
      setError(err.response?.data?.message || 'Failed to create assessment. Please try again.');
    },
  });

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!formData.name.trim()) {
      setError('Assessment name is required.');
      return;
    }
    mutation.mutate();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div className="bg-surface-container border border-outline-variant/30 rounded-2xl shadow-2xl w-full max-w-lg overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        <div className="flex items-center justify-between p-5 border-b border-outline-variant/20 bg-surface-container-high/40">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-primary/10 flex items-center justify-center text-primary">
              <CheckSquare size={18} />
            </div>
            <div>
              <h2 className="text-base font-bold text-on-surface">New Compliance Assessment</h2>
              <p className="text-xs text-on-surface-variant">Initialize an assessment evaluation for a regulatory framework</p>
            </div>
          </div>
          <button onClick={onClose} className="w-8 h-8 rounded-lg flex items-center justify-center text-on-surface-variant hover:bg-surface-container-highest transition-colors">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="p-3 bg-error/10 border border-error/20 rounded-lg text-xs text-error font-medium">
              {error}
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-on-surface uppercase tracking-wider mb-1.5">
              Regulatory Framework <span className="text-error">*</span>
            </label>
            <select
              value={formData.framework}
              onChange={e => setFormData({ ...formData, framework: e.target.value })}
              className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3.5 py-2.5 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors"
            >
              {availableFrameworks.map(f => (
                <option key={f.framework} value={f.framework}>
                  {f.displayName} ({f.framework})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-on-surface uppercase tracking-wider mb-1.5">
              Assessment Name <span className="text-error">*</span>
            </label>
            <input
              required
              type="text"
              placeholder="e.g. Q3 2026 Internal SOC2 Readiness Assessment"
              value={formData.name}
              onChange={e => setFormData({ ...formData, name: e.target.value })}
              className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3.5 py-2.5 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-on-surface uppercase tracking-wider mb-1.5">
                Lead Assessor / Owner
              </label>
              <input
                type="text"
                placeholder="e.g. Compliance Officer"
                value={formData.leadAssessor}
                onChange={e => setFormData({ ...formData, leadAssessor: e.target.value })}
                className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3.5 py-2.5 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-on-surface uppercase tracking-wider mb-1.5">
                Target Audit Date
              </label>
              <input
                type="date"
                value={formData.targetDate}
                onChange={e => setFormData({ ...formData, targetDate: e.target.value })}
                className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3.5 py-2.5 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-on-surface uppercase tracking-wider mb-1.5">
              Scope / Description
            </label>
            <textarea
              rows={3}
              placeholder="Define the scope, affected systems, and evaluation objectives..."
              value={formData.description}
              onChange={e => setFormData({ ...formData, description: e.target.value })}
              className="w-full bg-surface-container-high border border-outline-variant/30 rounded-lg px-3.5 py-2.5 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors"
            />
          </div>

          <div className="flex items-center justify-end gap-3 pt-4 border-t border-outline-variant/20">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-lg border border-outline-variant/30 text-xs font-semibold text-on-surface-variant hover:bg-surface-container-highest transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={mutation.isPending}
              className="px-5 py-2 bg-primary text-white rounded-lg text-xs font-bold hover:bg-primary/90 transition-all flex items-center gap-2 shadow-sm disabled:opacity-50"
            >
              {mutation.isPending ? <Loader2 size={14} className="animate-spin" /> : null}
              {mutation.isPending ? 'Creating Assessment...' : 'Start Assessment'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
