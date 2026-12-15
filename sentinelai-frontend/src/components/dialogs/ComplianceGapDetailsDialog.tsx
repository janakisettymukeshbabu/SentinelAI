import { useNavigate } from 'react-router-dom';
import {
  X,
  AlertTriangle,
  FileCheck,
  Shield,
  Layers,
  User,
  Calendar,
  ExternalLink,
  Wrench,
  CheckCircle2
} from 'lucide-react';
import { ComplianceGap } from '@/types/compliance.types';

interface ComplianceGapDetailsDialogProps {
  gap: ComplianceGap | null;
  isOpen: boolean;
  onClose: () => void;
  onCreateTask?: (gap: ComplianceGap) => void;
}

export function ComplianceGapDetailsDialog({
  gap,
  isOpen,
  onClose,
  onCreateTask
}: ComplianceGapDetailsDialogProps) {
  const navigate = useNavigate();

  if (!isOpen || !gap) return null;

  const isResolved = gap.status === 'resolved';

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
      <div className="relative w-full max-w-2xl bg-slate-900 border border-slate-800 rounded-xl shadow-2xl p-6 overflow-hidden max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between pb-4 border-b border-slate-800">
          <div className="flex items-center gap-2">
            <div className="p-2 rounded-lg bg-amber-500/10 text-amber-400">
              <AlertTriangle className="w-5 h-5" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-mono text-xs text-indigo-400 font-semibold">{gap.id}</span>
                <span className={`px-2 py-0.5 rounded text-[10px] font-semibold uppercase ${
                  gap.status === 'resolved'
                    ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                    : gap.status === 'in_progress'
                    ? 'bg-blue-500/10 text-blue-400 border border-blue-500/20'
                    : 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                }`}>
                  {gap.status}
                </span>
              </div>
              <h2 className="text-base font-semibold text-white mt-0.5">{gap.title}</h2>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1 text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="mt-5 space-y-5">
          {/* Metadata Grid */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 p-3.5 rounded-lg bg-slate-950/60 border border-slate-800 text-xs">
            <div>
              <span className="text-slate-500 block text-[10px] uppercase font-medium">Framework</span>
              <span className="font-semibold text-slate-200 mt-0.5 block">{gap.framework}</span>
            </div>
            <div>
              <span className="text-slate-500 block text-[10px] uppercase font-medium">Control Reference</span>
              <span className="font-semibold font-mono text-indigo-400 mt-0.5 block">{gap.controlId}</span>
            </div>
            <div>
              <span className="text-slate-500 block text-[10px] uppercase font-medium">Severity</span>
              <span className={`font-semibold capitalize mt-0.5 block ${
                gap.severity === 'critical' ? 'text-rose-400' :
                gap.severity === 'high' ? 'text-amber-400' :
                gap.severity === 'medium' ? 'text-yellow-400' : 'text-slate-400'
              }`}>
                {gap.severity}
              </span>
            </div>
            <div>
              <span className="text-slate-500 block text-[10px] uppercase font-medium">Due Date</span>
              <span className="font-semibold text-slate-300 mt-0.5 block">
                {gap.dueDate ? new Date(gap.dueDate).toLocaleDateString() : 'None'}
              </span>
            </div>
          </div>

          {/* Description */}
          <div>
            <h3 className="text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1">
              Gap Description & Non-Compliance Details
            </h3>
            <div className="p-3 rounded-lg bg-slate-950/50 border border-slate-800/80 text-sm text-slate-300 leading-relaxed">
              {gap.description || 'No detailed description provided.'}
            </div>
          </div>

          {/* Remediation Action / Notes */}
          <div>
            <h3 className="text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1">
              Remediation Action Plan
            </h3>
            <div className="p-3 rounded-lg bg-slate-950/50 border border-slate-800/80 text-sm text-slate-300 leading-relaxed">
              {gap.remediation || 'Pending remediation instructions.'}
            </div>
          </div>

          {/* Traceability Details */}
          <div className="p-4 rounded-lg bg-slate-950/60 border border-slate-800 space-y-3">
            <h3 className="text-xs font-semibold text-white flex items-center gap-1.5">
              <Shield className="w-4 h-4 text-indigo-400" />
              Closed-Loop Traceability
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div className="p-2.5 rounded bg-slate-900 border border-slate-800">
                <span className="text-slate-500 block text-[10px]">Assessment Record</span>
                <span className="font-mono text-slate-300 mt-0.5 block truncate">
                  {gap.assessmentId || 'Not linked to assessment'}
                </span>
              </div>

              <div className="p-2.5 rounded bg-slate-900 border border-slate-800">
                <span className="text-slate-500 block text-[10px]">Assigned Solver</span>
                <span className="text-slate-300 mt-0.5 flex items-center gap-1">
                  <User className="w-3.5 h-3.5 text-slate-400" />
                  {gap.owner || 'Unassigned'}
                </span>
              </div>

              <div className="p-2.5 rounded bg-slate-900 border border-slate-800 sm:col-span-2 flex items-center justify-between">
                <div>
                  <span className="text-slate-500 block text-[10px]">Linked Remediation Task</span>
                  <span className="font-mono text-indigo-400 font-semibold mt-0.5 block">
                    {gap.remediationTaskId || 'No active remediation task'}
                  </span>
                </div>

                {gap.remediationTaskId ? (
                  <button
                    onClick={() => {
                      onClose();
                      navigate('/remediation');
                    }}
                    className="flex items-center gap-1 px-3 py-1.5 bg-indigo-600/20 hover:bg-indigo-600/30 text-indigo-300 border border-indigo-500/30 rounded text-xs font-medium transition-colors"
                  >
                    View Active Task <ExternalLink className="w-3.5 h-3.5 ml-0.5" />
                  </button>
                ) : (
                  onCreateTask && !isResolved && (
                    <button
                      onClick={() => {
                        onClose();
                        onCreateTask(gap);
                      }}
                      className="flex items-center gap-1 px-3 py-1.5 bg-indigo-600 hover:bg-indigo-500 text-white rounded text-xs font-medium transition-colors shadow"
                    >
                      <Wrench className="w-3.5 h-3.5 mr-0.5" /> Create Remediation Task
                    </button>
                  )
                )}
              </div>
            </div>
          </div>
        </div>

        <div className="flex items-center justify-end pt-5 mt-5 border-t border-slate-800">
          <button
            onClick={onClose}
            className="px-4 py-2 text-sm bg-slate-800 hover:bg-slate-700 text-slate-300 hover:text-white rounded-lg transition-colors"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
