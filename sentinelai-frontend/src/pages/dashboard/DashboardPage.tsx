import { useState } from 'react';
import { createPortal } from 'react-dom';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Shield, AlertTriangle, Bug, CheckSquare, Activity, Brain, Server
} from 'lucide-react';
import { dashboardService } from '@/services/dashboard.service';
import { incidentService } from '@/services/incident.service';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelAreaChart, SentinelDonutChart, SentinelBarChart } from '@/components/charts/Charts';
import { AIInsightPanel } from '@/components/shared/AIInsightPanel';
import { Button } from '@/components/shared/Button';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { KPICardSkeleton } from '@/components/shared/LoadingSkeleton';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';

const kpiIcons: Record<string, React.ReactNode> = {
  'security-score': <Shield size={18} />,
  'open-incidents': <AlertTriangle size={18} />,
  'critical-vulns': <Bug size={18} />,
  'compliance-score': <CheckSquare size={18} />,
  'assets-monitored': <Server size={18} />,
  'threats-blocked': <Activity size={18} />,
  'mfa-adoption': <Shield size={18} />,
};

export default function DashboardPage() {
  const navigate = useNavigate();
  const [isAiCopilotOpen, setIsAiCopilotOpen] = useState(false);

  const { data: kpis, isLoading: kpisLoading } = useQuery({
    queryKey: ['dashboard-kpis'],
    queryFn: dashboardService.getKPIMetrics,
  });

  const { data: threatData } = useQuery({
    queryKey: ['dashboard-threat-trend'],
    queryFn: dashboardService.getThreatTrendData,
  });

  const { data: severityData } = useQuery({
    queryKey: ['dashboard-severity'],
    queryFn: dashboardService.getSeverityDistribution,
  });

  const { data: complianceData } = useQuery({
    queryKey: ['dashboard-compliance'],
    queryFn: dashboardService.getComplianceByFramework,
  });

  const { data: healthData } = useQuery({
    queryKey: ['dashboard-health'],
    queryFn: dashboardService.getSecurityHealthScore,
  });

  const { data: activityData } = useQuery({
    queryKey: ['dashboard-activity'],
    queryFn: dashboardService.getRecentActivity,
  });

  const { data: recentIncidentsData } = useQuery({
    queryKey: ['dashboard-recent-incidents'],
    queryFn: () => incidentService.getIncidents({ pageSize: 5 }),
  });

  const getActivityColor = (type: string) => {
    if (type === 'error') return 'text-error';
    if (type === 'warning') return 'text-amber-400';
    if (type === 'success') return 'text-emerald-400';
    return 'text-primary';
  };

  return (
    <div className="flex h-full">
      {/* Main Content */}
      <div className="flex-1 overflow-y-auto p-6 pb-24 space-y-6">
        {/* KPI Cards */}
        <div className="grid grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
          {kpisLoading
            ? Array.from({ length: 6 }).map((_, i) => <KPICardSkeleton key={i} />)
            : kpis?.map((kpi, i) => (
                <KPICard key={kpi.id} {...kpi} icon={kpiIcons[kpi.id]} index={i} />
              ))}
        </div>

        {/* Main Charts Row */}
        <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
          {/* Threat Trend - 2/3 width */}
          <ChartCard
            title="Threat Trend Analysis"
            subtitle="Last 7 months — threats detected vs blocked"
            className="xl:col-span-2"
          >
            {threatData && (
              <SentinelAreaChart
                data={threatData}
                areas={[
                  { key: 'threats', name: 'Threats Detected', color: '#ffb4ab' },
                  { key: 'blocked', name: 'Threats Blocked', color: '#4cd7f6' },
                  { key: 'incidents', name: 'Incidents Created', color: '#b4c5ff' },
                ]}
                height={220}
              />
            )}
          </ChartCard>

          {/* Severity Donut - 1/3 */}
          <ChartCard
            title="Vulnerability Severity"
            subtitle="Active vulnerability distribution"
          >
            {severityData && (
              <SentinelDonutChart
                data={severityData}
                height={220}
                centerLabel="Total"
                centerValue={String(severityData.reduce((acc, curr) => acc + (curr.value as number), 0))}
              />
            )}
          </ChartCard>
        </div>

        {/* Second Row */}
        <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
          {/* Compliance by Framework */}
          <ChartCard
            title="Compliance by Framework"
            subtitle="Score across all active frameworks"
            className="xl:col-span-2"
          >
            {complianceData && (
              <SentinelBarChart
                data={complianceData}
                bars={[{ key: 'score', name: 'Compliance Score %', color: '#b4c5ff' }]}
                height={200}
              />
            )}
          </ChartCard>

          {/* Security Health Score */}
          <ChartCard title="Security Health Score" subtitle="Category breakdown">
            {healthData && (
              <div className="space-y-3 mt-2">
                <div className="flex items-center justify-center mb-4">
                  <div className="relative w-24 h-24">
                    <svg viewBox="0 0 100 100" className="w-full h-full -rotate-90">
                      <circle cx="50" cy="50" r="40" fill="none" stroke="#222a3d" strokeWidth="10" />
                      <circle
                        cx="50" cy="50" r="40" fill="none"
                        stroke="#b4c5ff" strokeWidth="10"
                        strokeDasharray={`${2 * Math.PI * 40 * (healthData.overall / 100)} ${2 * Math.PI * 40}`}
                        strokeLinecap="round"
                      />
                    </svg>
                    <div className="absolute inset-0 flex flex-col items-center justify-center">
                      <span className="text-2xl font-bold text-on-surface">{healthData.overall}</span>
                      <span className="text-xs text-on-surface-variant">Score</span>
                    </div>
                  </div>
                </div>
                {healthData.categories.slice(0, 5).map((cat) => (
                  <div key={cat.name} className="space-y-1">
                    <div className="flex justify-between items-center gap-2 text-xs">
                      <span className="text-on-surface-variant">{cat.name}</span>
                      <span className="text-on-surface font-semibold tabular-nums">{cat.score}</span>
                    </div>
                    <div className="h-1.5 bg-surface-container-highest rounded-full overflow-hidden">
                      <motion.div
                        className={cn(
                          'h-full rounded-full',
                          cat.score >= 90 ? 'bg-emerald-400' : cat.score >= 75 ? 'bg-primary' : 'bg-amber-400'
                        )}
                        initial={{ width: 0 }}
                        animate={{ width: `${cat.score}%` }}
                        transition={{ duration: 0.8, delay: 0.2 }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </ChartCard>
        </div>

        {/* Bottom Row: Recent Incidents + Live Feed */}
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
          {/* Recent Alerts */}
          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-[14px] font-bold text-on-surface">Recent Alerts</h3>
              <Link to="/incidents" className="text-xs text-primary font-bold uppercase tracking-wider hover:underline rounded">
                View All →
              </Link>
            </div>
            <div className="space-y-3">
              {recentIncidentsData?.data && recentIncidentsData.data.length > 0 ? (
                recentIncidentsData.data.map((incident) => (
                  <div
                    key={incident.id}
                    onClick={() => navigate(`/incidents/${incident.id}`)}
                    className="flex items-center gap-3 p-3 bg-surface-container-high/40 rounded-lg border border-outline-variant/10 hover:border-primary/20 hover:bg-surface-container-high/60 transition-all cursor-pointer"
                  >
                    <div className={cn(
                      'w-8 h-8 rounded-lg flex items-center justify-center flex-shrink-0',
                      incident.severity === 'critical' ? 'bg-error/10 text-error' :
                      incident.severity === 'high' ? 'bg-amber-400/10 text-amber-400' :
                      'bg-primary/10 text-primary'
                    )}>
                      <AlertTriangle size={14} />
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-[13px] font-semibold text-on-surface truncate">{incident.title}</p>
                      <p className="text-[11px] text-on-surface-variant font-mono">{incident.id}</p>
                    </div>
                    <div className="flex flex-col items-end gap-1 flex-shrink-0">
                      <StatusBadge variant={incident.severity as 'critical' | 'high' | 'medium' | 'low'} label={incident.severity} size="sm" />
                      <span className="text-[10px] text-on-surface-variant/60">
                        {format(new Date(incident.updatedAt), 'MMM d, HH:mm')}
                      </span>
                    </div>
                  </div>
                ))
              ) : (
                <div className="flex items-center justify-center py-6 text-on-surface-variant/50 text-sm italic">
                  No recent alerts available
                </div>
              )}
            </div>
          </div>

          {/* Live Activity Feed */}
          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 flex flex-col">
            <div className="flex flex-wrap items-center justify-between gap-3 mb-4 pb-3 border-b border-outline-variant/15">
              <h3 className="text-[14px] font-bold text-on-surface flex items-center gap-2 min-w-0">
                <span className="w-2 h-2 rounded-full bg-tertiary animate-pulse flex-shrink-0" aria-hidden="true" />
                <span>Live Activity Feed</span>
              </h3>
              <time
                dateTime={new Date().toISOString()}
                aria-label={`Feed last updated at ${format(new Date(), 'HH:mm:ss')}`}
                className="inline-flex items-center gap-1.5 text-xs font-mono tabular-nums text-on-surface-variant bg-surface-container-high/60 border border-outline-variant/20 px-2.5 py-0.5 rounded-md flex-shrink-0"
              >
                <span className="text-on-surface-variant/75">Updated</span>
                <span className="font-semibold text-on-surface">{format(new Date(), 'HH:mm:ss')}</span>
              </time>
            </div>
            <div className="flex-1 overflow-y-auto space-y-3 font-mono no-scrollbar">
              {activityData?.map((event, i) => (
                <motion.div
                  key={i}
                  initial={{ opacity: 0, x: -10 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: i * 0.04 }}
                  className="flex gap-3 text-[12px]"
                >
                  <span className="text-on-surface-variant/60 flex-shrink-0 w-14">
                    {format(new Date(event.timestamp), 'HH:mm')}
                  </span>
                  <span className={getActivityColor(event.type)}>{event.event}</span>
                </motion.div>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Floating AI Copilot Button & Panel (portaled to body to avoid transform containing-block issues) */}
      {typeof document !== 'undefined' && createPortal(
        <div className="fixed bottom-12 right-4 sm:bottom-12 sm:right-6 z-50 flex flex-col items-end pointer-events-none">
          <AnimatePresence>
            {isAiCopilotOpen && (
              <motion.div
                initial={{ opacity: 0, y: 20, scale: 0.95 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: 20, scale: 0.95 }}
                transition={{ duration: 0.2 }}
                role="dialog"
                aria-label="Sentinel AI Copilot"
                className="pointer-events-auto mb-3 w-[calc(100vw-2rem)] sm:w-[360px] h-[500px] max-h-[calc(100vh-120px)] bg-surface-container border border-outline-variant/30 rounded-2xl shadow-glass overflow-hidden flex flex-col"
              >
                <AIInsightPanel onClose={() => setIsAiCopilotOpen(false)} />
              </motion.div>
            )}
          </AnimatePresence>

          {!isAiCopilotOpen && (
            <Button
              type="button"
              variant="primary"
              onClick={() => setIsAiCopilotOpen(true)}
              className="pointer-events-auto w-14 h-14 p-0 rounded-full shadow-glow-primary hover:scale-105"
              title="Open Sentinel AI Copilot"
              aria-label="Open Sentinel AI Copilot"
            >
              <Brain size={24} aria-hidden="true" />
            </Button>
          )}
        </div>,
        document.body
      )}
    </div>
  );
}
