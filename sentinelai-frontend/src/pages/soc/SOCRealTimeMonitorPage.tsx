import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Activity,
  Zap,
  ShieldAlert,
  AlertTriangle,
  CheckCircle2,
  Wrench,
  Clock,
  Radio,
  ExternalLink,
  Layers,
  Filter,
} from 'lucide-react';
import { useQuery } from '@tanstack/react-query';
import { format } from 'date-fns';
import { socService } from '@/services/soc.service';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelAreaChart, SentinelBarChart } from '@/components/charts/Charts';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { KPICardSkeleton, ChartSkeleton } from '@/components/shared/LoadingSkeleton';
import { ChartDataPoint } from '@/types/common.types';
import { SocActivityItem } from '@/types/soc.types';

export default function SOCRealTimeMonitorPage() {
  const navigate = useNavigate();
  const [currentTime, setCurrentTime] = useState(new Date());
  const [activeFilter, setActiveFilter] = useState<string>('all');

  useEffect(() => {
    const t = setInterval(() => setCurrentTime(new Date()), 1000);
    return () => clearInterval(t);
  }, []);

  const { data: unified, isLoading: unifiedLoading } = useQuery({
    queryKey: ['soc-unified-overview'],
    queryFn: socService.getUnifiedOverview,
    refetchInterval: 10000,
  });

  const { data: eventVolume, isLoading: volumeLoading } = useQuery({
    queryKey: ['soc-volume'],
    queryFn: socService.getEventVolume,
    refetchInterval: 15000,
  });

  const { data: ruleHits, isLoading: rulesLoading } = useQuery({
    queryKey: ['soc-rules'],
    queryFn: socService.getTopThreatTypes,
  });

  const { data: secEventsData, isLoading: secEventsLoading } = useQuery({
    queryKey: ['soc-events-recent'],
    queryFn: () => socService.getEvents({ pageSize: 10 }),
    refetchInterval: 10000,
  });

  const chartVolume: ChartDataPoint[] = eventVolume?.map((v) => ({
    name: v.name,
    value: v.events,
    events: v.events,
    anomalies: v.anomalies,
    blocked: v.blocked,
  })) ?? [];

  const chartRules: ChartDataPoint[] = ruleHits?.map((r) => ({
    name: r.name,
    value: r.value,
  })) ?? [];

  const rawActivity = unified?.recentActivity ?? [];
  const filteredActivity = rawActivity.filter((item: SocActivityItem) => {
    if (activeFilter === 'all') return true;
    return item.source.toLowerCase() === activeFilter.toLowerCase();
  });

  const handleRowClick = (item: SocActivityItem) => {
    switch (item.source) {
      case 'INCIDENT':
        navigate(`/incidents`);
        break;
      case 'VULNERABILITY':
        navigate(`/vulnerabilities`);
        break;
      case 'RISK':
        navigate(`/risks`);
        break;
      case 'REMEDIATION_TASK':
        navigate(`/remediation`);
        break;
      case 'COMPLIANCE_GAP':
        navigate(`/compliance`);
        break;
      case 'SECURITY_EVENT':
        navigate(`/soc`);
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
        title="Real-Time Threat & SOC Operations Monitor"
        subtitle="Unified cross-domain operational intelligence across Incidents, Vulnerabilities, Remediation, and Compliance"
        icon={<Radio size={22} className="text-error animate-pulse" />}
        badge={
          <div className="flex items-center gap-2 bg-tertiary/10 border border-tertiary/20 px-3 py-1 rounded-full">
            <span className="w-2 h-2 rounded-full bg-tertiary animate-pulse" />
            <span className="text-[11px] text-tertiary font-bold tracking-wider">LIVE TELEMETRY</span>
            <span className="text-[11px] font-mono text-on-surface-variant">{format(currentTime, 'HH:mm:ss')}</span>
          </div>
        }
        actions={
          <div className="flex gap-2">
            <button
              onClick={() => navigate('/soc')}
              className="flex items-center gap-2 px-3 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-xs font-semibold rounded-lg transition-all"
            >
              SOC Dashboard
            </button>
            <button
              onClick={() => navigate('/incidents/new')}
              className="flex items-center gap-2 px-4 py-2 bg-error/10 border border-error/30 hover:bg-error/20 text-error text-xs font-bold rounded-lg transition-all"
            >
              <Zap size={14} /> Raise Incident
            </button>
          </div>
        }
      />

      {/* Unified Operational KPIs */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {unifiedLoading ? (
          Array.from({ length: 6 }).map((_, i) => <KPICardSkeleton key={i} />)
        ) : (
          [
            {
              id: 'active-incidents',
              label: 'Active Incidents',
              value: String(unified?.activeIncidents ?? 0),
              color: 'error' as const,
              description: `${unified?.criticalIncidents ?? 0} critical`,
            },
            {
              id: 'crit-vulns',
              label: 'Critical Vulns',
              value: String(unified?.criticalVulnerabilities ?? 0),
              color: 'error' as const,
              description: 'Excluding remediated',
            },
            {
              id: 'open-tasks',
              label: 'Open Remediation',
              value: String(unified?.openRemediationTasks ?? 0),
              color: 'primary' as const,
              description: `${unified?.overdueRemediationTasks ?? 0} overdue`,
            },
            {
              id: 'open-gaps',
              label: 'Open Compliance Gaps',
              value: String(unified?.openComplianceGaps ?? 0),
              color: 'warning' as const,
              description: 'Non-resolved',
            },
            {
              id: 'high-risks',
              label: 'High/Critical Risks',
              value: String(unified?.highRiskItems ?? 0),
              color: 'warning' as const,
              description: 'Active posture risks',
            },
            {
              id: 'sla-compliance',
              label: 'Cross-Domain SLA',
              value: `${(unified?.slaCompliancePct ?? 100).toFixed(1)}%`,
              color: 'tertiary' as const,
              description: `MTTR: ${(unified?.mttrMinutes ?? 0).toFixed(1)}m`,
            },
          ].map((kpi, i) => <KPICard key={kpi.id} {...kpi} index={i} />)
        )}
      </div>

      {/* Cross-Domain Operational Activity Stream */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-4">
          <div>
            <h3 className="text-[14px] font-bold text-on-surface flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" /> Live Operational Queue
            </h3>
            <p className="text-[11px] text-on-surface-variant mt-0.5">
              Real-time cross-domain events from Incidents, Vulnerabilities, Risks, Remediation Tasks, Compliance Gaps, and Telemetry
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-1.5 p-1 bg-surface-container-high/60 rounded-xl border border-outline-variant/20 text-xs">
            {[
              { id: 'all', label: 'All Domains' },
              { id: 'incident', label: 'Incidents' },
              { id: 'vulnerability', label: 'Vulnerabilities' },
              { id: 'risk', label: 'Risks' },
              { id: 'remediation_task', label: 'Remediation' },
              { id: 'compliance_gap', label: 'Compliance' },
              { id: 'security_event', label: 'Security Events' },
            ].map((tab) => (
              <button
                key={tab.id}
                onClick={() => setActiveFilter(tab.id)}
                className={`px-3 py-1.5 rounded-lg text-[11px] font-semibold transition-all ${
                  activeFilter === tab.id
                    ? 'bg-primary text-white shadow-sm'
                    : 'text-on-surface-variant hover:text-on-surface hover:bg-surface-container-highest/40'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-outline-variant/20">
                {['Source', 'Identifier', 'Title / Description', 'Severity', 'Status', 'Assignee', 'Timestamp', 'Action'].map((h) => (
                  <th
                    key={h}
                    className="text-left px-3 py-2.5 text-[11px] font-bold uppercase tracking-widest text-on-surface-variant"
                  >
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {unifiedLoading ? (
                <tr>
                  <td colSpan={8} className="text-center py-8 text-sm text-on-surface-variant">
                    Aggregating cross-domain operational stream...
                  </td>
                </tr>
              ) : filteredActivity.length > 0 ? (
                filteredActivity.map((item, i) => (
                  <motion.tr
                    key={`${item.source}-${item.id}-${i}`}
                    initial={{ opacity: 0 }}
                    animate={{ opacity: 1 }}
                    transition={{ delay: i * 0.03 }}
                    onClick={() => handleRowClick(item)}
                    className="border-b border-outline-variant/10 hover:bg-surface-container-high/50 transition-colors cursor-pointer group"
                  >
                    <td className="px-3 py-3">
                      <span className="flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-on-surface-variant">
                        {getSourceIcon(item.source)}
                        {item.source.replace('_', ' ')}
                      </span>
                    </td>
                    <td className="px-3 py-3">
                      <span className="font-mono text-[12px] text-primary font-semibold">{item.id}</span>
                    </td>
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
                <tr>
                  <td colSpan={8} className="text-center py-8 text-sm text-on-surface-variant">
                    No operational items found for filter "{activeFilter}"
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Telemetry & Detection Analytics */}
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="Security Telemetry Volume (24h)" subtitle="Events and anomalies over time" className="xl:col-span-2">
          {volumeLoading ? (
            <ChartSkeleton height={220} />
          ) : chartVolume.length > 0 ? (
            <SentinelAreaChart
              data={chartVolume}
              areas={[
                { key: 'events', name: 'Total Events', color: '#b4c5ff' },
                { key: 'blocked', name: 'Blocked', color: '#34d399' },
                { key: 'anomalies', name: 'Anomalies', color: '#ffb4ab' },
              ]}
              height={220}
            />
          ) : (
            <div className="flex flex-col items-center justify-center h-[220px] text-on-surface-variant text-sm gap-2">
              <Radio size={24} className="opacity-30" />
              <span>No telemetry event volume recorded in the last 24 hours</span>
            </div>
          )}
        </ChartCard>

        <ChartCard title="Detection Rules" subtitle="Top triggered security signatures">
          {rulesLoading ? (
            <ChartSkeleton height={220} />
          ) : chartRules.length > 0 ? (
            <SentinelBarChart
              data={chartRules}
              bars={[{ key: 'value', name: 'Hits', color: '#4cd7f6' }]}
              height={220}
            />
          ) : (
            <div className="flex flex-col items-center justify-center h-[220px] text-on-surface-variant text-sm gap-2">
              <CheckCircle2 size={24} className="text-emerald-400/40" />
              <span>No detection rules currently triggered</span>
            </div>
          )}
        </ChartCard>
      </div>
    </div>
  );
}
