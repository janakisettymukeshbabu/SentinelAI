import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X, Loader2, ClipboardCheck, AlertTriangle } from 'lucide-react';
import { complianceService } from '@/services/compliance.service';
import { ComplianceControl, ControlStatus } from '@/types/compliance.types';

interface EvaluateControlModalProps {
  isOpen: boolean;
  onClose: () => void;
  control: ComplianceControl | null;
  assessmentId?: string;
}

export function EvaluateControlModal({ isOpen, onClose, control, assessmentId }: EvaluateControlModalProps) {
  const queryClient = useQueryClient();

  const [status, setStatus] = useState<ControlStatus>('implemented');
  const [notes, setNotes] = useState('');
  const [remediationPlan, setRemediationPlan] = useState('');
  const [gapTitle, setGapTitle] = useState('');
  const [gapDescription, setGapDescription] = useState('');
  const [gapSeverity, setGapSeverity] = useState<'critical' | 'high' | 'medium' | 'low'>('medium');
  const [error, setError] = useState<string | null>(null);

  const isFailed = status === 'not_implemented' || status === 'partial';

  const mutation = useMutation({
    mutationFn: async () => {
      if (!control) return;
      return complianceService.evaluateControl(control.id, {
        status,
        assessmentId: assessmentId || control.assessmentId,
        notes: notes.trim() || undefined,
        remediationPlan: remediationPlan.trim() || undefined,
        gapTitle: isFailed && gapTitle.trim() ? gapTitle.trim() : undefined,
        gapDescription: isFailed && gapDescription.trim() ? gapDescription.trim() : undefined,
        gapSeverity: isFailed ? gapSeverity : undefined,
      });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['compliance-controls'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-assessments'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-stats'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-gaps'] });
      onClose();
    },
    onError: (err: any) => {
      setError(err?.response?.data?.message || 'Failed to evaluate control. Please try again.');
    },
  });

  if (!isOpen || !control) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-xl bg-slate-900 border border-slate-800 rounded-xl shadow-2xl p-6 overflow-hidden max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between pb-4 border-b border-slate-800">
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-lg bg-indigo-500/10 text-indigo-400">
              <ClipboardCheck className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-lg font-semibold text-white">Evaluate Control</h2>
              <p className="text-xs text-slate-400">
                {control.controlId}: {control.title}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1 text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {error && (
          <div className="mt-4 p-3 rounded-lg bg-red-500/10 border border-red-500/20 text-red-400 text-sm flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}

        <form
          onSubmit={(e) => {
            e.preventDefault();
            setError(null);
            mutation.mutate();
          }}
          className="mt-4 space-y-4"
        >
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Evaluation Outcome</label>
            <select
              value={status}
              onChange={(e) => setStatus(e.target.value as ControlStatus)}
              className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
            >
              <option value="implemented">IMPLEMENTED (Compliant / Passed)</option>
              <option value="not_implemented">NOT_IMPLEMENTED (Non-compliant / Failed)</option>
              <option value="partial">PARTIAL (Partially Compliant / Action Required)</option>
              <option value="not_applicable">NOT_APPLICABLE (Out of Scope)</option>
            </select>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Assessor Notes / Evidence Summary</label>
            <textarea
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Provide context or findings from this evaluation..."
              rows={3}
              className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
            />
          </div>

          {isFailed && (
            <div className="p-4 rounded-lg bg-amber-500/5 border border-amber-500/20 space-y-3">
              <div className="flex items-center gap-2 text-amber-400 text-xs font-semibold uppercase tracking-wider">
                <AlertTriangle className="w-4 h-4" />
                <span>Non-Compliant Control &mdash; Compliance Gap Creation</span>
              </div>
              <p className="text-xs text-slate-400">
                A formal Compliance Gap will be recorded and linked to this assessment and control for remediation.
              </p>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Gap Title</label>
                <input
                  type="text"
                  value={gapTitle}
                  onChange={(e) => setGapTitle(e.target.value)}
                  placeholder={`Non-compliant: ${control.title}`}
                  className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Severity</label>
                  <select
                    value={gapSeverity}
                    onChange={(e) => setGapSeverity(e.target.value as any)}
                    className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
                  >
                    <option value="critical">Critical</option>
                    <option value="high">High</option>
                    <option value="medium">Medium</option>
                    <option value="low">Low</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-medium text-slate-300 mb-1">Remediation Plan</label>
                  <input
                    type="text"
                    value={remediationPlan}
                    onChange={(e) => setRemediationPlan(e.target.value)}
                    placeholder="Short remediation action..."
                    className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Detailed Finding Description</label>
                <textarea
                  value={gapDescription}
                  onChange={(e) => setGapDescription(e.target.value)}
                  placeholder="Detail the specific failure reason or missing control element..."
                  rows={2}
                  className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
                />
              </div>
            </div>
          )}

          <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-800">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 text-sm text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={mutation.isPending}
              className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50"
            >
              {mutation.isPending && <Loader2 className="w-4 h-4 animate-spin" />}
              Save Evaluation
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
