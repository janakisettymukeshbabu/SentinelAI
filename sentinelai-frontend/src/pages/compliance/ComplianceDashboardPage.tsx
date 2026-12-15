import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { CheckSquare, Download, Plus, ExternalLink, AlertCircle, Calendar, UserCheck } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelRadarChart, SentinelBarChart } from '@/components/charts/Charts';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { cn } from '@/lib/utils';
import { complianceService } from '@/services/compliance.service';
import { format } from 'date-fns';
import { exportToCsv } from '@/utils/exportCsv';
import { NewAssessmentModal } from '@/components/modals/NewAssessmentModal';

export default function ComplianceDashboardPage() {
  const [isAssessmentModalOpen, setIsAssessmentModalOpen] = useState(false);

  const { data: stats, isLoading: isLoadingStats } = useQuery({
    queryKey: ['compliance-stats'],
    queryFn: () => complianceService.getStats(),
  });

  const { data: frameworksData, isLoading: isLoadingFrameworks } = useQuery({
    queryKey: ['compliance-frameworks'],
    queryFn: () => complianceService.getAllSummaries(),
  });

  const { data: gapsData, isLoading: isLoadingGaps } = useQuery({
    queryKey: ['compliance-gaps-recent'],
    queryFn: () => complianceService.getRecentGaps(4),
  });

  const { data: assessmentsData, isLoading: isLoadingAssessments } = useQuery({
    queryKey: ['compliance-assessments'],
    queryFn: () => complianceService.getAssessments(),
  });

  const frameworks = frameworksData ?? [];
  const recentGaps = gapsData ?? [];
  const assessments = assessmentsData ?? [];

  const handleExport = () => {
    if (!frameworksData) return;
    exportToCsv('SentinelAI_Compliance_Frameworks', [
      { header: 'Framework', key: 'framework' },
      { header: 'Display Name', key: 'displayName' },
      { header: 'Total Controls', key: 'totalControls' },
      { header: 'Implemented', key: 'implementedControls' },
      { header: 'Gaps', key: (row) => (row as any).gapCount || 0 },
      { header: 'Score', key: 'score' },
      { header: 'Status', key: 'status' },
      { header: 'Last Assessed', key: (row) => row.lastAssessed ? format(new Date(String(row.lastAssessed)), 'yyyy-MM-dd') : 'N/A' },
    ], frameworksData);
  };

  const radarData = frameworks.map(fw => ({
    subject: fw.displayName,
    value: fw.score
  }));

  const barData = frameworks.map(fw => ({
    name: fw.displayName,
    value: fw.score // Fixed TS error: ChartDataPoint requires `value`, not `score`
  }));

  const kpis = [
    { id: 'overall', label: 'Overall Score', value: `${stats?.overallScore ?? 0}%`, color: 'primary' as const },
    { id: 'frameworks', label: 'Frameworks', value: stats?.frameworks ?? 0, color: 'tertiary' as const },
    { id: 'controls', label: 'Total Controls', value: stats?.totalControls ?? 0, color: 'primary' as const },
    { id: 'compliant', label: 'Compliant', value: stats?.compliantControls ?? 0, color: 'tertiary' as const },
    { id: 'gaps', label: 'Critical Gaps', value: stats?.criticalGaps ?? 0, color: 'error' as const },
    { id: 'evidence', label: 'Evidence Pending', value: stats?.evidencePending ?? 0, color: 'warning' as const },
  ];

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Compliance Management"
        subtitle="Monitor compliance across all regulatory frameworks"
        icon={<CheckSquare size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              <Download size={15} /> Export Report
            </button>
            <button
              onClick={() => setIsAssessmentModalOpen(true)}
              className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm"
            >
              <Plus size={15} /> New Assessment
            </button>
          </div>
        }
      />

      {/* KPIs */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpis.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="Framework Radar" subtitle="Overall compliance posture">
          <SentinelRadarChart data={radarData} height={250} />
        </ChartCard>
        <ChartCard title="Compliance by Framework" subtitle="Current scores" className="xl:col-span-2">
          <SentinelBarChart data={barData} bars={[{ key: 'score', name: 'Compliance Score %', color: '#b4c5ff' }]} height={220} />
        </ChartCard>
      </div>

      {/* Framework Cards */}
      <div>
        <h2 className="text-[14px] font-bold text-on-surface mb-4">Active Frameworks</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {isLoadingFrameworks ? (
            <div className="col-span-full py-8 flex flex-col items-center justify-center text-on-surface-variant">
              <span className="animate-spin text-primary mb-2">⟳</span>
              <p className="text-sm">Loading frameworks...</p>
            </div>
          ) : frameworks.length === 0 ? (
            <div className="col-span-full py-8 flex flex-col items-center justify-center text-on-surface-variant border border-dashed border-outline-variant/30 rounded-xl bg-surface-container/50">
              <CheckSquare size={32} className="opacity-50 mb-2" />
              <p className="font-semibold text-on-surface">No compliance frameworks found</p>
              <p className="text-sm">Add a new assessment to get started.</p>
            </div>
          ) : frameworks.map((fw, i) => (
            <motion.div key={fw.framework} initial={{ opacity:0, y:16 }} animate={{ opacity:1, y:0 }} transition={{ delay: i*0.06 }}
              className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 hover:border-primary/30 transition-all cursor-pointer card-hover">
              <div className="flex items-start justify-between mb-4">
                <div className="flex items-center gap-3">
                  <span className="text-2xl">{fw.icon || '🛡️'}</span>
                  <div>
                    <h3 className="font-bold text-on-surface text-[14px]">{fw.displayName}</h3>
                    <p className="text-[11px] font-mono text-on-surface-variant">{fw.framework}</p>
                  </div>
                </div>
                <StatusBadge variant={fw.status === 'compliant' ? 'success' : fw.status === 'partial' ? 'warning' : 'default'} label={fw.status.replace(/_/g, ' ')} size="sm" />
              </div>
              <div className="space-y-2 text-xs text-on-surface-variant">
                <div className="flex justify-between"><span>Score</span><span className="font-bold text-on-surface">{Math.round(fw.score)}%</span></div>
                <div className="flex justify-between"><span>Controls</span><span className="font-mono text-on-surface">{fw.implementedControls}/{fw.totalControls}</span></div>
                <div className="flex justify-between"><span>Critical Gaps</span><span className="font-bold text-error">{(fw as any).gapControls || 0}</span></div>
              </div>
            </motion.div>
          ))}
        </div>
      </div>

      {/* Compliance Assessments */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-[14px] font-bold text-on-surface">Active Compliance Assessments</h2>
            <p className="text-[11px] text-on-surface-variant">Real assessments tracked and persisted in SentinelAI</p>
          </div>
          <button
            onClick={() => setIsAssessmentModalOpen(true)}
            className="flex items-center gap-1.5 text-xs text-primary font-bold hover:underline"
          >
            <Plus size={14} /> New Assessment
          </button>
        </div>

        {isLoadingAssessments ? (
          <div className="py-8 flex flex-col items-center justify-center text-on-surface-variant">
            <span className="animate-spin text-primary mb-2">⟳</span>
            <p className="text-xs">Loading assessments...</p>
          </div>
        ) : assessments.length === 0 ? (
          <div className="py-8 flex flex-col items-center justify-center text-on-surface-variant border border-dashed border-outline-variant/30 rounded-xl bg-surface-container-high/20">
            <CheckSquare size={28} className="opacity-40 mb-2" />
            <p className="text-[13px] font-semibold text-on-surface">No compliance assessments conducted</p>
            <p className="text-[11px] text-on-surface-variant mt-0.5">Click "New Assessment" to initiate a framework evaluation.</p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {assessments.map((a) => (
              <div
                key={a.id}
                className="bg-surface-container-high/40 border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between hover:border-primary/30 transition-all"
              >
                <div>
                  <div className="flex items-start justify-between gap-2 mb-2">
                    <span className="text-[10px] font-mono px-2 py-0.5 rounded bg-primary/10 text-primary font-semibold uppercase">
                      {a.frameworkDisplayName || a.framework}
                    </span>
                    <StatusBadge
                      variant={a.status === 'compliant' ? 'success' : a.status === 'in_progress' ? 'info' : a.status === 'partial' ? 'warning' : a.status === 'non_compliant' ? 'critical' : 'default'}
                      label={a.status.replace(/_/g, ' ')}
                      size="sm"
                    />
                  </div>
                  <h3 className="text-[13px] font-bold text-on-surface mb-1">{a.name}</h3>
                  {a.description && (
                    <p className="text-[11px] text-on-surface-variant line-clamp-2 mb-3">{a.description}</p>
                  )}
                </div>

                <div className="pt-3 border-t border-outline-variant/10 flex items-center justify-between text-[11px] text-on-surface-variant">
                  <div className="flex items-center gap-1.5">
                    <UserCheck size={13} className="text-on-surface-variant/70" />
                    <span>{a.leadAssessor || 'Unassigned'}</span>
                  </div>
                  {a.targetDate && (
                    <div className="flex items-center gap-1.5">
                      <Calendar size={13} className="text-on-surface-variant/70" />
                      <span>
                        {(() => {
                          try {
                            const d = new Date(a.targetDate);
                            return isNaN(d.getTime()) ? a.targetDate : format(d, 'MMM d, yyyy');
                          } catch {
                            return a.targetDate;
                          }
                        })()}
                      </span>
                    </div>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Recent Gaps */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-[14px] font-bold text-on-surface">Recent Compliance Gaps</h2>
          <a href="/compliance/gap-analysis" className="text-[11px] text-primary font-bold hover:underline">View All Gaps →</a>
        </div>
        <div className="space-y-3">
          {isLoadingGaps ? (
            <div className="py-6 flex justify-center text-on-surface-variant">
              <span className="animate-spin text-primary">⟳</span>
            </div>
          ) : recentGaps.length === 0 ? (
            <div className="py-6 flex flex-col items-center justify-center text-on-surface-variant border border-dashed border-outline-variant/30 rounded-xl bg-surface-container-high/20">
              <AlertCircle size={24} className="opacity-40 mb-2" />
              <p className="text-[13px] font-semibold text-on-surface">No recent compliance gaps</p>
              <p className="text-[11px]">All controls are currently compliant.</p>
            </div>
          ) : recentGaps.map((gap) => (
            <div key={gap.id} className="flex items-center gap-4 p-3 bg-surface-container-high/40 rounded-lg border border-outline-variant/10 hover:border-primary/20 transition-all">
              <div className={cn('w-8 h-8 rounded-lg flex items-center justify-center flex-shrink-0',
                gap.severity==='high'?'bg-amber-400/10 text-amber-400':'bg-yellow-400/10 text-yellow-400'
              )}>
                <AlertCircle size={14} />
              </div>
              <div className="flex-1 min-w-0">
                <p className="text-[13px] font-semibold text-on-surface">{gap.title}</p>
                <p className="text-[11px] font-mono text-on-surface-variant">{gap.controlId}</p>
              </div>
              <div className="flex items-center gap-2 flex-shrink-0">
                <StatusBadge variant={gap.severity as 'critical' | 'high' | 'medium' | 'low'} label={gap.severity} size="sm" />
                <span className="text-[11px] text-on-surface-variant/60">{gap.dueDate ? format(new Date(gap.dueDate), 'MMM d, yyyy') : 'No Date'}</span>
              </div>
            </div>
          ))}
        </div>
      </div>

      <NewAssessmentModal
        isOpen={isAssessmentModalOpen}
        onClose={() => setIsAssessmentModalOpen(false)}
        frameworkOptions={frameworks.map(f => ({ framework: f.framework, displayName: f.displayName }))}
      />
    </div>
  );
}
