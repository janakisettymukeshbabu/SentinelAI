import { motion } from 'framer-motion';
import {
  Activity,
  Zap,
  ShieldAlert,
  AlertTriangle,
  CheckCircle2,
  Wrench,
  Radio,
  ExternalLink,
} from 'lucide-react';
import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelAreaChart, SentinelBarChart } from '@/components/charts/Charts';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { format } from 'date-fns';

import { ChartDataPoint } from '@/types/common.types';
import { SocActivityItem } from '@/types/soc.types';
import { useQuery } from '@tanstack/react-query';
import { socService } from '@/services/soc.service';

import { KPICardSkeleton, ChartSkeleton } from '@/components/shared/LoadingSkeleton';

function StatusCell({ status }: { status: string }) {
  if (status === 'blocked') return <StatusBadge variant="success" label="Blocked" size="sm" />;
  if (status === 'investigating') return <StatusBadge variant="warning" label="Investigating" size="sm" />;
  return <StatusBadge variant="info" label="Monitoring" size="sm" />;
}

export default function SOCDashboardPage() {
  const navigate = useNavigate();
  const [currentTime, setCurrentTime] = useState(new Date());

  useEffect(() => {
    const t = setInterval(() => setCurrentTime(new Date()), 1000);
    return () => clearInterval(t);
  }, []);

  const { data: unified, isLoading: unifiedLoading } = useQuery({
    queryKey: ['soc-unified-overview'],
    queryFn: socService.getUnifiedOverview,
    refetchInterval: 10000,
  });
  const { data: eventVolume, isLoading: volumeLoading } = useQuery({ queryKey: ['soc-volume'], queryFn: socService.getEventVolume });
  const { data: ruleHits, isLoading: rulesLoading } = useQuery({ queryKey: ['soc-rules'], queryFn: socService.getTopThreatTypes });
  const { data: events, isLoading: eventsLoading } = useQuery({ queryKey: ['soc-events'], queryFn: () => socService.getEvents({ pageSize: 10 }) });

  const chartVolume: ChartDataPoint[] = eventVolume?.map(v => ({ name: v.name, value: v.events, events: v.events, anomalies: v.anomalies, blocked: v.blocked })) ?? [];
  const chartRules: ChartDataPoint[] = ruleHits?.map(r => ({ name: r.name, value: r.value })) ?? [];

  const handleQueueClick = (item: SocActivityItem) => {
    switch (item.source) {
      case 'INCIDENT':
        navigate('/incidents');
        break;
      case 'VULNERABILITY':
        navigate('/vulnerabilities');
        break;
      case 'RISK':
        navigate('/risks');
        break;
      case 'REMEDIATION_TASK':
        navigate('/remediation');
        break;
      case 'COMPLIANCE_GAP':
        navigate('/compliance');
        break;
      case 'SECURITY_EVENT':
        navigate('/soc/real-time');
        break;
      default:
        break;
    }
  };

  const getSourceIcon = (source: string) => {
    switch (source) {
      case 'INCIDENT':
        return <ShieldAlert size={14} className="text-error" />;
      case 'VULNERABILITY':
        return <AlertTriangle size={14} className="text-amber-500" />;
      case 'RISK':
        return <Zap size={14} className="text-orange-400" />;
      case 'REMEDIATION_TASK':
        return <Wrench size={14} className="text-primary" />;
      case 'COMPLIANCE_GAP':
        return <CheckCircle2 size={14} className="text-amber-400" />;
      case 'SECURITY_EVENT':
        return <Radio size={14} className="text-tertiary" />;
      default:
        return <Activity size={14} className="text-on-surface-variant" />;
    }
  };

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Security Operations Center"
        subtitle="Unified cross-domain threat monitoring, remediation queue, and incident response"
        icon={<Activity size={22} />}
        badge={
          <div className="flex items-center gap-2 bg-tertiary/10 border border-tertiary/20 px-3 py-1 rounded-full">
            <span className="w-2 h-2 rounded-full bg-tertiary animate-pulse" />
            <span className="text-[11px] text-tertiary font-bold">LIVE</span>
            <span className="text-[11px] font-mono text-on-surface-variant">{format(currentTime, 'HH:mm:ss')}</span>
          </div>
        }
        actions={
          <div className="flex gap-2">
            <button
              onClick={() => navigate('/soc/real-time')}
              className="flex items-center gap-2 px-3 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm font-semibold rounded-lg transition-all"
            >
              Real-Time Monitor
            </button>
            <button
              onClick={() => navigate('/incidents/new')}
              className="flex items-center gap-2 px-4 py-2 bg-error/10 border border-error/30 hover:bg-error/20 text-error text-sm font-bold rounded-lg transition-all"
            >
              <Zap size={15} /> Raise Incident
            </button>
          </div>
        }
      />

      {/* Unified Real Data KPIs */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-9 gap-3">
        {unifiedLoading ? Array.from({ length: 9 }).map((_, i) => <KPICardSkeleton key={i} />) : [
          { id: 'active-incidents', label: 'Active Incidents', value: String(unified?.activeIncidents ?? 0), color: 'error' as const, description: `${unified?.criticalIncidents ?? 0} crit` },
          { id: 'crit-vulns', label: 'Critical Vulns', value: String(unified?.criticalVulnerabilities ?? 0), color: 'error' as const, description: 'Excl. remediated' },
          { id: 'high-risks', label: 'High/Crit Risks', value: String(unified?.highRiskItems ?? 0), color: 'warning' as const, description: 'Active risks' },
          { id: 'open-tasks', label: 'Open Remediation', value: String(unified?.openRemediationTasks ?? 0), color: 'primary' as const, description: 'Active tasks' },
          { id: 'overdue-tasks', label: 'Overdue Tasks', value: String(unified?.overdueRemediationTasks ?? 0), color: 'error' as const, description: 'Past SLA' },
          { id: 'open-gaps', label: 'Compliance Gaps', value: String(unified?.openComplianceGaps ?? 0), color: 'warning' as const, description: 'Non-resolved' },
          { id: 'mttr', label: 'Avg MTTR', value: `${(unified?.mttrMinutes ?? 0).toFixed(1)}m`, color: 'primary' as const, description: 'Resolution time' },
          { id: 'sla', label: 'SLA Compliance', value: `${(unified?.slaCompliancePct ?? 100).toFixed(1)}%`, color: 'tertiary' as const, description: 'Target met' },
          { id: 'threats', label: 'Threats Blocked', value: String(unified?.threatsBlocked24h ?? 0), color: 'tertiary' as const, description: '24h blocked' },
        ].map((kpi, i) => <KPICard key={kpi.id} {...kpi} index={i} />)}
      </div>

      {/* Unified SOC Operational Queue */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h3 className="font-semibold text-on-surface text-base flex items-center gap-2">
              <Activity size={17} className="text-primary" />
              Unified Operational Queue
            </h3>
            <p className="text-xs text-on-surface-variant">Live activity across Incidents, Vulnerabilities, Risks, Remediations, and Compliance Gaps</p>
          </div>
          <button
            onClick={() => navigate('/soc/real-time')}
            className="text-xs text-primary hover:underline font-semibold flex items-center gap-1"
          >
            View Live Stream <ExternalLink size={12} />
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-outline-variant/20">
                {['Domain', 'ID', 'Title / Summary', 'Severity', 'Status', 'Assignee', 'Timestamp', 'Action'].map((h) => (
                  <th key={h} className="text-left px-3 py-2.5 text-[11px] font-bold uppercase tracking-widest text-on-surface-variant">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {unifiedLoading ? (
                <tr><td colSpan={8} className="text-center py-6 text-sm text-on-surface-variant">Loading unified operational queue...</td></tr>
              ) : ((unified?.recentActivity ?? []).length > 0 ? (
                (unified?.recentActivity ?? []).slice(0, 8).map((item, i) => (
                  <motion.tr
                    key={`${item.source}-${item.id}-${i}`}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: i * 0.04 }}
                    onClick={() => handleQueueClick(item)}
                    className="border-b border-outline-variant/10 hover:bg-surface-container-high/50 transition-colors cursor-pointer group"
                  >
                    <td className="px-3 py-3">
                      <span className="flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-on-surface-variant">
                        {getSourceIcon(item.source)}
                        {item.source.replace('_', ' ')}
                      </span>
                    </td>
                    <td className="px-3 py-3"><span className="font-mono text-[12px] text-primary font-semibold">{item.id}</span></td>
                    <td className="px-3 py-3 max-w-xs sm:max-w-md truncate">
                      <span className="font-semibold text-on-surface text-[13px] group-hover:text-primary transition-colors block truncate">
                        {item.title}
                      </span>
                      {item.description && (
                        <span className="text-[11px] text-on-surface-variant truncate block">
                          {item.description}
                        </span>
                      )}
                    </td>
                    <td className="px-3 py-3">
                      <StatusBadge
                        variant={
                          item.severity === 'critical'
                            ? 'critical'
                            : item.severity === 'high'
                            ? 'high'
                            : item.severity === 'low'
                            ? 'low'
                            : 'medium'
                        }
                        label={item.severity}
                        size="sm"
                        dot
                      />
                    </td>
                    <td className="px-3 py-3">
                      <span className="px-2 py-0.5 rounded text-[11px] font-semibold uppercase bg-surface-container-high text-on-surface-variant border border-outline-variant/20">
                        {item.status}
                      </span>
                    </td>
                    <td className="px-3 py-3">
                      <span className="text-[12px] text-on-surface-variant truncate block max-w-[120px]">
                        {item.assignee || '-'}
                      </span>
                    </td>
                    <td className="px-3 py-3">
                      <span className="font-mono text-[11px] text-on-surface-variant">
                        {item.timestamp ? format(new Date(item.timestamp), 'yyyy-MM-dd HH:mm') : '-'}
                      </span>
                    </td>
                    <td className="px-3 py-3 text-right">
                      <span className="text-[11px] text-primary hover:underline font-semibold flex items-center gap-1 opacity-0 group-hover:opacity-100 transition-opacity">
                        View <ExternalLink size={11} />
                      </span>
                    </td>
                  </motion.tr>
                ))
              ) : (
                <tr><td colSpan={8} className="text-center py-6 text-sm text-on-surface-variant">No active operational items in queue</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="Event Volume (24h)" subtitle="Security events over time" className="xl:col-span-2">
          {volumeLoading ? <ChartSkeleton height={220} /> : (chartVolume.length > 0 ? (
            <SentinelAreaChart
              data={chartVolume}
              areas={[
                { key: 'events', name: 'Total Events', color: '#b4c5ff' },
                { key: 'blocked', name: 'Blocked', color: '#34d399' },
                { key: 'anomalies', name: 'Anomalies', color: '#ffb4ab' },
              ]}
              height={220}
            />
          ) : <div className="flex items-center justify-center h-[220px] text-on-surface-variant text-sm">No security event volume recorded in the last 24 hours</div>)}
        </ChartCard>
        <ChartCard title="Detection Rules" subtitle="Top triggered rules">
          {rulesLoading ? <ChartSkeleton height={220} /> : (chartRules.length > 0 ? (
            <SentinelBarChart
              data={chartRules}
              bars={[{ key: 'value', name: 'Hits', color: '#4cd7f6' }]}
              height={220}
            />
          ) : <div className="flex items-center justify-center h-[220px] text-on-surface-variant text-sm">No detection rules currently triggered</div>)}
        </ChartCard>
      </div>

      {/* Live Threat Feed */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-[14px] font-bold text-on-surface flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-error animate-pulse" /> Live Threat Feed
          </h3>
          <a href="/soc/real-time" className="text-[11px] text-primary font-bold hover:underline">Full Monitor →</a>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-outline-variant/20">
                {['ID', 'Source IP', 'Threat Type', 'Target', 'Severity', 'Time Ago', 'Status'].map((h) => (
                  <th key={h} className="text-left px-3 py-2.5 text-[11px] font-bold uppercase tracking-widest text-on-surface-variant">{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {eventsLoading ? (
                <tr><td colSpan={7} className="text-center py-4 text-sm text-on-surface-variant">Loading events...</td></tr>
              ) : ((events?.data ?? []).length > 0 ? (
                (events?.data ?? []).map((threat, i) => (
                  <motion.tr
                    key={threat.id}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: i * 0.05 }}
                    className="border-b border-outline-variant/10 hover:bg-surface-container-high/50 transition-colors cursor-pointer"
                  >
                    <td className="px-3 py-3"><span className="font-mono text-[12px] text-primary">{threat.id.slice(-6)}</span></td>
                    <td className="px-3 py-3"><span className="font-mono text-[12px]">{threat.sourceIp}</span></td>
                    <td className="px-3 py-3"><span className="text-[13px] font-semibold">{threat.threatType}</span></td>
                    <td className="px-3 py-3"><span className="font-mono text-[12px] text-on-surface-variant">{threat.target}</span></td>
                    <td className="px-3 py-3"><StatusBadge variant={threat.severity as 'critical' | 'high' | 'medium' | 'low' | 'default'} label={threat.severity} size="sm" dot /></td>
                    <td className="px-3 py-3"><span className="font-mono text-[12px] text-on-surface-variant">{threat.detectedAt ? format(new Date(threat.detectedAt), 'HH:mm:ss') : '-'}</span></td>
                    <td className="px-3 py-3"><StatusCell status={threat.status.toLowerCase()} /></td>
                  </motion.tr>
                ))
              ) : (
                <tr><td colSpan={7} className="text-center py-8 text-sm text-on-surface-variant">No security events detected</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
