import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X, Loader2, FileText, CheckCircle } from 'lucide-react';
import { reportService } from '@/services/report.service';
import { CreateReportRequest, Report } from '@/types/report.types';

interface GenerateReportModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess?: (report: Report) => void;
}

const REPORT_TYPES = [
  { value: 'quarterly', label: 'Quarterly Board Report' },
  { value: 'monthly', label: 'Monthly Executive Summary' },
  { value: 'weekly', label: 'Weekly Operational Posture' },
  { value: 'semi_annual', label: 'Semi-Annual Governance Audit' },
  { value: 'annual', label: 'Annual Cybersecurity Review' },
  { value: 'custom', label: 'Custom Period Report' },
];

export function GenerateReportModal({ isOpen, onClose, onSuccess }: GenerateReportModalProps) {
  const queryClient = useQueryClient();

  const [formData, setFormData] = useState<CreateReportRequest>({
    title: '',
    type: 'quarterly',
    periodLabel: 'Q3 2026',
  });

  const [error, setError] = useState<string | null>(null);

  const mutation = useMutation({
    mutationFn: () => {
      if (!formData.title.trim()) {
        throw new Error('Report title is required');
      }
      if (!formData.periodLabel.trim()) {
        throw new Error('Reporting period label is required');
      }
      return reportService.generateReport({
        title: formData.title.trim(),
        type: formData.type,
        periodLabel: formData.periodLabel.trim(),
      });
    },
    onSuccess: (newReport) => {
      queryClient.invalidateQueries({ queryKey: ['report-list'] });
      queryClient.invalidateQueries({ queryKey: ['report-kpis'] });
      queryClient.invalidateQueries({ queryKey: ['report-trend'] });
      queryClient.invalidateQueries({ queryKey: ['report-risk'] });
      setFormData({
        title: '',
        type: 'quarterly',
        periodLabel: 'Q3 2026',
      });
      setError(null);
      onClose();
      if (onSuccess) {
        onSuccess(newReport);
      }
    },
    onError: (err: any) => {
      setError(err.response?.data?.message || err.message || 'Failed to generate report');
    },
  });

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div className="bg-surface border border-outline-variant/30 rounded-2xl w-full max-w-lg shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        {/* Header */}
        <div className="flex items-center justify-between p-6 border-b border-outline-variant/20 bg-surface-container/50">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-primary/10 border border-primary/20 flex items-center justify-center text-primary">
              <FileText size={20} />
            </div>
            <div>
              <h2 className="text-lg font-bold text-on-surface">Generate Executive Report</h2>
              <p className="text-xs text-on-surface-variant">Compile real-time posture snapshots into a board-ready report</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 rounded-lg text-on-surface-variant hover:bg-surface-container-high transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        {/* Content */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            mutation.mutate();
          }}
          className="p-6 space-y-4"
        >
          {error && (
            <div className="p-3 bg-error/10 border border-error/30 rounded-xl text-error text-xs font-medium">
              {error}
            </div>
          )}

          <div>
            <label className="block text-xs font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
              Report Title <span className="text-error">*</span>
            </label>
            <input
              type="text"
              required
              value={formData.title}
              onChange={(e) => setFormData({ ...formData, title: e.target.value })}
              placeholder="e.g. Q3 2026 Executive Security & Compliance Report"
              className="w-full bg-surface-container-lowest border border-outline-variant/30 rounded-xl px-4 py-2.5 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:outline-none focus:border-primary transition-colors"
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                Report Type <span className="text-error">*</span>
              </label>
              <select
                value={formData.type}
                onChange={(e) => setFormData({ ...formData, type: e.target.value })}
                className="w-full bg-surface-container-lowest border border-outline-variant/30 rounded-xl px-4 py-2.5 text-sm text-on-surface focus:outline-none focus:border-primary transition-colors"
              >
                {REPORT_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>
                    {t.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-on-surface-variant mb-1.5">
                Period Label <span className="text-error">*</span>
              </label>
              <input
                type="text"
                required
                value={formData.periodLabel}
                onChange={(e) => setFormData({ ...formData, periodLabel: e.target.value })}
                placeholder="e.g. Q3 2026 or Sept 2026"
                className="w-full bg-surface-container-lowest border border-outline-variant/30 rounded-xl px-4 py-2.5 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:outline-none focus:border-primary transition-colors"
              />
            </div>
          </div>

          <div className="bg-surface-container-high/30 border border-outline-variant/20 rounded-xl p-4 text-xs text-on-surface-variant space-y-1.5">
            <div className="flex items-center gap-1.5 font-bold text-on-surface text-[11px]">
              <CheckCircle size={14} className="text-primary" /> Point-In-Time Snapshot Guarantees:
            </div>
            <p className="text-[11px] leading-relaxed">
              Upon generation, real aggregates for Security Score, Compliance Score, Total Incidents,
              Critical Vulnerabilities, Remediation Tasks, and Compliance Gaps will be permanently stamped from MongoDB.
            </p>
          </div>

          {/* Footer */}
          <div className="flex items-center justify-end gap-3 pt-4 border-t border-outline-variant/20">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-sm font-semibold text-on-surface-variant hover:bg-surface-container-high rounded-xl transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={mutation.isPending}
              className="flex items-center gap-2 px-5 py-2.5 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-xl transition-all shadow-md shadow-primary/20 disabled:opacity-50"
            >
              {mutation.isPending ? (
                <>
                  <Loader2 size={16} className="animate-spin" /> Generating...
                </>
              ) : (
                <>
                  <FileText size={16} /> Generate Report
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
