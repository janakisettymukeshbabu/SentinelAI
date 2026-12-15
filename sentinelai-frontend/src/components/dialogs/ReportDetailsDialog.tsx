import { useQuery } from '@tanstack/react-query';
import {
  X,
  FileText,
  Shield,
  CheckCircle2,
  AlertTriangle,
  Clock,
  ShieldAlert,
  Wrench,
  Link,
  Check,
  Calendar,
  User,
  Loader2,
} from 'lucide-react';
import { useState } from 'react';
import { reportService } from '@/services/report.service';

interface ReportDetailsDialogProps {
  reportId: string | null;
  isOpen: boolean;
  onClose: () => void;
}

export function ReportDetailsDialog({ reportId, isOpen, onClose }: ReportDetailsDialogProps) {
  const [copied, setCopied] = useState(false);

  const { data: report, isLoading, error } = useQuery({
    queryKey: ['report-details', reportId],
    queryFn: () => (reportId ? reportService.getReportById(reportId) : Promise.reject('No ID')),
    enabled: isOpen && !!reportId,
  });

  if (!isOpen || !reportId) return null;

  const handleCopyLink = () => {
    const url = `${window.location.origin}/reports?id=${reportId}`;
    navigator.clipboard.writeText(url);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const summary = report?.summary;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="relative w-full max-w-3xl bg-surface border border-outline-variant/30 rounded-2xl shadow-2xl p-6 overflow-hidden max-h-[90vh] overflow-y-auto">
        {/* Header */}
        <div className="flex items-start justify-between pb-4 border-b border-outline-variant/20">
          <div className="flex items-center gap-3">
            <div className="p-3 rounded-xl bg-primary/10 text-primary border border-primary/20">
              <FileText className="w-6 h-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-mono text-xs text-primary font-bold">{report?.id || reportId}</span>
                <span className="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-primary/10 text-primary border border-primary/20">
                  {report?.type || 'REPORT'}
                </span>
                <span className="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                  {report?.status || 'COMPLETED'}
                </span>
              </div>
              <h2 className="text-lg font-bold text-on-surface mt-1">{report?.title || 'Report Details'}</h2>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 text-on-surface-variant hover:text-on-surface hover:bg-surface-container-high rounded-lg transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {isLoading ? (
          <div className="flex flex-col items-center justify-center py-16 gap-3">
            <Loader2 className="w-8 h-8 text-primary animate-spin" />
            <p className="text-sm text-on-surface-variant">Loading report snapshot...</p>
          </div>
        ) : error || !report ? (
          <div className="py-12 text-center text-error text-sm">
            Failed to load report snapshot details.
          </div>
        ) : (
          <div className="space-y-6 pt-5">
            {/* Metadata bar */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20 text-xs">
              <div>
                <span className="text-on-surface-variant text-[11px] block">Period:</span>
                <span className="font-semibold text-on-surface flex items-center gap-1.5 mt-0.5">
                  <Calendar size={13} className="text-primary" /> {report.periodLabel}
                </span>
              </div>
              <div>
                <span className="text-on-surface-variant text-[11px] block">Generated At:</span>
                <span className="font-semibold text-on-surface mt-0.5 block">
                  {report.generatedAt ? report.generatedAt.split('T')[0] : 'N/A'}
                </span>
              </div>
              <div>
                <span className="text-on-surface-variant text-[11px] block">Author:</span>
                <span className="font-semibold text-on-surface flex items-center gap-1.5 mt-0.5">
                  <User size={13} className="text-secondary" /> {report.generatedByName || 'System'}
                </span>
              </div>
              <div>
                <span className="text-on-surface-variant text-[11px] block">Report Length:</span>
                <span className="font-semibold text-on-surface mt-0.5 block">
                  {report.pages} pages
                </span>
              </div>
            </div>

            {/* Preserved Stored Snapshot Notice */}
            <div className="flex items-center gap-2 p-3 bg-primary/5 border border-primary/20 rounded-xl text-xs text-primary font-medium">
              <Shield size={16} className="flex-shrink-0" />
              <span>
                Immutable Snapshot: Metrics below reflect the exact system posture captured at report generation time.
              </span>
            </div>

            {/* Snapshot Metrics Grid */}
            <div className="space-y-4">
              <h3 className="text-xs font-bold uppercase tracking-wider text-on-surface-variant">
                Stored Executive Posture Snapshot
              </h3>

              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3.5">
                {/* Security Score */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-primary mb-1">
                    <Shield size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Security Score</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {Math.round(summary?.securityScore ?? 0)}/100
                  </div>
                </div>

                {/* Compliance Score */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-tertiary mb-1">
                    <CheckCircle2 size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Compliance</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {Math.round(summary?.complianceScore ?? 0)}%
                  </div>
                </div>

                {/* Total Incidents */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-error mb-1">
                    <ShieldAlert size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Total Incidents</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {summary?.incidentsTotal ?? 0}
                  </div>
                </div>

                {/* Critical Vulnerabilities */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-error mb-1">
                    <AlertTriangle size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Critical Vulns</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {summary?.criticalVulnerabilities ?? 0}
                  </div>
                </div>

                {/* Average MTTR */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-primary mb-1">
                    <Clock size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Average MTTR</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {(summary?.avgResolutionTimeHours ?? 0).toFixed(1)}h
                  </div>
                </div>

                {/* Threats Blocked */}
                <div className="p-4 bg-surface-container-high/40 rounded-xl border border-outline-variant/20">
                  <div className="flex items-center gap-2 text-tertiary mb-1">
                    <Shield size={16} />
                    <span className="text-[11px] font-bold uppercase tracking-wider">Threats Blocked</span>
                  </div>
                  <div className="text-2xl font-bold text-on-surface">
                    {summary?.threatsBlockedTotal ?? 0}
                  </div>
                </div>
              </div>

              {/* Enriched Phase 2.4 Metrics */}
              <div className="pt-2">
                <h4 className="text-[11px] font-bold uppercase tracking-wider text-on-surface-variant mb-2.5">
                  Remediation & Closed-Loop Compliance State
                </h4>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-3.5">
                  <div className="p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20">
                    <div className="flex items-center gap-1.5 text-on-surface-variant text-[11px] mb-1">
                      <Wrench size={14} className="text-primary" /> Remediation Tasks Total
                    </div>
                    <div className="text-xl font-bold text-on-surface">
                      {summary?.remediationTasksTotal ?? 0}
                    </div>
                  </div>

                  <div className="p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20">
                    <div className="flex items-center gap-1.5 text-on-surface-variant text-[11px] mb-1">
                      <CheckCircle2 size={14} className="text-emerald-400" /> Remediation Tasks Closed
                    </div>
                    <div className="text-xl font-bold text-emerald-400">
                      {summary?.remediationTasksClosed ?? 0}
                    </div>
                  </div>

                  <div className="p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20">
                    <div className="flex items-center gap-1.5 text-on-surface-variant text-[11px] mb-1">
                      <AlertTriangle size={14} className="text-error" /> Remediation Tasks Overdue
                    </div>
                    <div className="text-xl font-bold text-error">
                      {summary?.remediationTasksOverdue ?? 0}
                    </div>
                  </div>

                  <div className="p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20">
                    <div className="flex items-center gap-1.5 text-on-surface-variant text-[11px] mb-1">
                      <CheckCircle2 size={14} className="text-amber-400" /> Compliance Gaps Total
                    </div>
                    <div className="text-xl font-bold text-on-surface">
                      {summary?.complianceGapsTotal ?? 0}
                    </div>
                  </div>

                  <div className="p-3.5 bg-surface-container-high/30 rounded-xl border border-outline-variant/20">
                    <div className="flex items-center gap-1.5 text-on-surface-variant text-[11px] mb-1">
                      <CheckCircle2 size={14} className="text-emerald-400" /> Compliance Gaps Resolved
                    </div>
                    <div className="text-xl font-bold text-emerald-400">
                      {summary?.complianceGapsResolved ?? 0}
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Actions */}
            <div className="flex items-center justify-between pt-4 border-t border-outline-variant/20">
              <button
                onClick={handleCopyLink}
                className="flex items-center gap-2 px-4 py-2 text-xs font-semibold bg-surface-container-high hover:bg-surface-container-highest text-on-surface rounded-xl transition-all border border-outline-variant/30"
              >
                {copied ? (
                  <>
                    <Check size={14} className="text-emerald-400" /> Link Copied!
                  </>
                ) : (
                  <>
                    <Link size={14} /> Copy Report Link
                  </>
                )}
              </button>

              <button
                onClick={onClose}
                className="px-5 py-2 bg-primary hover:bg-primary/90 text-white text-xs font-bold rounded-xl transition-all shadow-md shadow-primary/20"
              >
                Close Details
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
