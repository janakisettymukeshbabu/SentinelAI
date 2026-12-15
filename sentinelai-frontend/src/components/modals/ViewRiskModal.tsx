import React from 'react';
import { Scale, X, User, Calendar, AlertTriangle, ShieldCheck, Activity, FileText, CheckCircle2 } from 'lucide-react';
import { Risk } from '@/services/risk.service';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';

interface ViewRiskModalProps {
  isOpen: boolean;
  onClose: () => void;
  risk: Risk | null;
}

const levelVariant = (l: string) => ({ critical: 'critical', high: 'high', medium: 'medium', low: 'low' }[l] as 'critical' | 'high' | 'medium' | 'low' | 'default' || 'default');
const statusVariant = (s: string) => ({ treating: 'info', assessed: 'warning', accepted: 'default', identified: 'warning', closed: 'success' }[s] as 'info' | 'warning' | 'default' | 'success' || 'default');

export function ViewRiskModal({ isOpen, onClose, risk }: ViewRiskModalProps) {
  if (!isOpen || !risk) return null;

  const score = Number(risk.riskScore || (risk.likelihood * risk.impact) || 0);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
      <div
        className="bg-surface-container border border-outline-variant/30 rounded-2xl shadow-2xl max-w-2xl w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200 my-8"
        role="dialog"
        aria-modal="true"
      >
        {/* Header */}
        <div className="flex items-center justify-between p-6 border-b border-outline-variant/20 bg-surface-container-high/40">
          <div className="flex items-center gap-3">
            <div className={cn(
              "w-11 h-11 rounded-xl flex items-center justify-center font-bold text-white shadow-md",
              risk.level === 'critical' ? 'bg-error shadow-error/20' :
              risk.level === 'high' ? 'bg-amber-500 shadow-amber-500/20' :
              risk.level === 'medium' ? 'bg-yellow-500 shadow-yellow-500/20' :
              'bg-primary shadow-primary/20'
            )}>
              <Scale size={22} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-mono text-xs font-bold text-primary px-2 py-0.5 rounded bg-primary/10 border border-primary/20">
                  {risk.id}
                </span>
                <span className="text-xs text-on-surface-variant/70 uppercase tracking-wide font-medium capitalize">
                  {risk.category} Risk
                </span>
              </div>
              <h2 className="text-lg font-bold text-on-surface mt-0.5 line-clamp-1">{risk.title}</h2>
            </div>
          </div>
          <button
            onClick={onClose}
            className="w-8 h-8 flex items-center justify-center rounded-lg hover:bg-surface-container-highest text-on-surface-variant transition-colors"
          >
            <X size={18} />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 space-y-5 max-h-[calc(85vh-160px)] overflow-y-auto">
          {/* Risk Level & Score Card */}
          <div className="bg-surface-container-high/40 border border-outline-variant/20 rounded-xl p-4 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div>
              <div className="text-xs text-on-surface-variant/70 uppercase font-semibold">Risk Classification</div>
              <div className="mt-1 flex items-center gap-2">
                <StatusBadge variant={levelVariant(risk.level)} label={risk.level} size="md" dot />
                <StatusBadge variant={statusVariant(risk.status)} label={risk.status} size="md" />
              </div>
            </div>

            <div className="flex items-center gap-3 bg-surface-container-lowest/60 px-4 py-2.5 rounded-xl border border-outline-variant/20">
              <div className="text-right">
                <div className="text-[11px] text-on-surface-variant uppercase font-semibold">Composite Risk Score</div>
                <div className="text-xs text-on-surface-variant/60 font-mono">Likelihood ({risk.likelihood}) × Impact ({risk.impact})</div>
              </div>
              <div className={cn(
                "text-2xl font-mono font-black px-3 py-1 rounded-lg",
                score >= 16 ? 'bg-error/20 text-error' :
                score >= 10 ? 'bg-amber-500/20 text-amber-400' :
                score >= 5 ? 'bg-yellow-500/20 text-yellow-400' :
                'bg-primary/20 text-primary'
              )}>
                {score}
              </div>
            </div>
          </div>

          {/* Matrix Breakdown: Likelihood & Impact Bars */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-surface-container-high/20 border border-outline-variant/20 p-4 rounded-xl">
            <div>
              <div className="flex justify-between text-xs font-semibold mb-1.5">
                <span className="text-on-surface-variant">Likelihood</span>
                <span className="font-mono text-primary">{risk.likelihood}/5</span>
              </div>
              <div className="w-full bg-surface-container-highest h-2.5 rounded-full overflow-hidden flex gap-1">
                {[1, 2, 3, 4, 5].map((lvl) => (
                  <div
                    key={lvl}
                    className={cn(
                      "flex-1 h-full rounded-sm transition-all",
                      lvl <= risk.likelihood ? 'bg-amber-400' : 'bg-surface-container-highest/40'
                    )}
                  />
                ))}
              </div>
            </div>

            <div>
              <div className="flex justify-between text-xs font-semibold mb-1.5">
                <span className="text-on-surface-variant">Impact</span>
                <span className="font-mono text-error">{risk.impact}/5</span>
              </div>
              <div className="w-full bg-surface-container-highest h-2.5 rounded-full overflow-hidden flex gap-1">
                {[1, 2, 3, 4, 5].map((lvl) => (
                  <div
                    key={lvl}
                    className={cn(
                      "flex-1 h-full rounded-sm transition-all",
                      lvl <= risk.impact ? 'bg-error' : 'bg-surface-container-highest/40'
                    )}
                  />
                ))}
              </div>
            </div>
          </div>

          {/* Meta Information Grid */}
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
            <div className="bg-surface-container-high/30 p-3 rounded-xl border border-outline-variant/15">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1 font-medium">
                <User size={14} className="text-primary" />
                <span>Assigned Owner</span>
              </div>
              <p className="text-sm font-semibold text-on-surface truncate">
                {risk.owner || <span className="italic text-on-surface-variant/60">Unassigned</span>}
              </p>
            </div>

            <div className="bg-surface-container-high/30 p-3 rounded-xl border border-outline-variant/15">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1 font-medium">
                <ShieldCheck size={14} className="text-emerald-400" />
                <span>Category</span>
              </div>
              <p className="text-sm font-semibold text-on-surface capitalize">
                {risk.category}
              </p>
            </div>

            <div className="bg-surface-container-high/30 p-3 rounded-xl border border-outline-variant/15">
              <div className="flex items-center gap-1.5 text-xs text-on-surface-variant mb-1 font-medium">
                <Calendar size={14} className="text-on-surface-variant" />
                <span>Identified Date</span>
              </div>
              <p className="text-xs font-mono text-on-surface font-semibold truncate">
                {risk.identifiedAt ? format(new Date(risk.identifiedAt), 'yyyy-MM-dd') : 'Recently'}
              </p>
            </div>
          </div>

          {/* Description */}
          <div className="space-y-2">
            <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-on-surface-variant">
              <FileText size={14} />
              <span>Risk Description</span>
            </div>
            <div className="bg-surface-container-high/20 border border-outline-variant/20 rounded-xl p-4 text-sm text-on-surface leading-relaxed">
              {risk.description || 'No detailed risk description has been documented.'}
            </div>
          </div>

          {/* Treatments & Mitigation */}
          {risk.treatments && risk.treatments.length > 0 ? (
            <div className="space-y-2">
              <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-emerald-400">
                <CheckCircle2 size={14} />
                <span>Treatments & Mitigation ({risk.treatments.length})</span>
              </div>
              <div className="space-y-2">
                {risk.treatments.map((treatment, idx) => (
                  <div key={idx} className="bg-emerald-500/5 border border-emerald-500/20 rounded-xl p-3.5 space-y-1">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-emerald-400 uppercase tracking-wide">
                        {treatment.type}
                      </span>
                      <span className="text-[11px] font-mono text-on-surface-variant">
                        Status: {treatment.status}
                      </span>
                    </div>
                    <p className="text-xs text-on-surface leading-relaxed">{treatment.description}</p>
                    {treatment.targetDate && (
                      <p className="text-[11px] text-on-surface-variant/70 pt-1">
                        Target Date: {treatment.targetDate}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </div>
          ) : (
            <div className="space-y-2">
              <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-primary">
                <Activity size={14} />
                <span>Mitigation Status</span>
              </div>
              <div className="bg-primary/5 border border-primary/20 rounded-xl p-4 text-xs text-on-surface-variant leading-relaxed">
                Risk is under active management. Review controls and mitigation treatments in the next periodic assessment cycle.
              </div>
            </div>
          )}

          {/* Affected Assets if any */}
          {risk.affectedAssets && risk.affectedAssets.length > 0 && (
            <div className="space-y-2">
              <div className="text-xs font-bold uppercase tracking-wider text-on-surface-variant">
                Associated Assets
              </div>
              <div className="flex flex-wrap gap-2">
                {risk.affectedAssets.map((asset) => (
                  <span key={asset} className="px-2.5 py-1 text-xs font-mono rounded-lg bg-surface-container-highest text-on-surface border border-outline-variant/20">
                    {asset}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="flex justify-end p-4 border-t border-outline-variant/20 bg-surface-container-low">
          <button
            onClick={onClose}
            className="px-5 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface text-sm font-semibold rounded-lg transition-all shadow-sm"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
