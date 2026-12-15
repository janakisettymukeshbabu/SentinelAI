import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { HeartPulse, Shield } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelRadarChart } from '@/components/charts/Charts';
import { cn } from '@/lib/utils';
import { dashboardService } from '@/services/dashboard.service';
import { KPICardSkeleton, ChartSkeleton } from '@/components/shared/LoadingSkeleton';

export default function SecurityHealthPage() {
  const { data: healthScore, isLoading: isHealthLoading } = useQuery({
    queryKey: ['security-health-score'],
    queryFn: () => dashboardService.getSecurityHealthScore(),
  });

  const { data: kpis, isLoading: isKpisLoading } = useQuery({
    queryKey: ['dashboard-kpis'],
    queryFn: () => dashboardService.getKPIMetrics(),
  });

  if (isHealthLoading || isKpisLoading) {
    return (
      <div className="p-6 space-y-6">
        <PageHeader
          title="Security Health Engine"
          subtitle="Real-time security health score and benchmarking"
          icon={<HeartPulse size={22} />}
        />
        <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-5 gap-4">
          <KPICardSkeleton />
          <KPICardSkeleton />
          <KPICardSkeleton />
          <KPICardSkeleton />
          <KPICardSkeleton />
        </div>
        <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
          <ChartSkeleton height={280} />
          <div className="xl:col-span-2">
            <ChartSkeleton height={280} />
          </div>
        </div>
      </div>
    );
  }

  const overall = healthScore?.overall ?? 0;
  const categories = healthScore?.categories ?? [];

  const radarData = categories.map((c) => ({
    subject: c.name.split(' ')[0] || c.name,
    value: c.score,
  }));

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Security Health Engine"
        subtitle="Real-time security health score and benchmarking"
        icon={<HeartPulse size={22} />}
      />
      
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-5 gap-4">
        {kpis?.map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>
      
      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        {/* Health Score Ring */}
        <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-6 flex flex-col items-center justify-center">
          <h3 className="text-[14px] font-bold text-on-surface mb-6">Overall Health Score</h3>
          <div className="relative w-44 h-44">
            <svg viewBox="0 0 200 200" className="w-full h-full -rotate-90">
              <circle cx="100" cy="100" r="80" fill="none" stroke="#222a3d" strokeWidth="18" />
              <circle
                cx="100" cy="100" r="80" fill="none" stroke="#b4c5ff" strokeWidth="18"
                strokeDasharray={`${2 * Math.PI * 80 * (overall / 100)} ${2 * Math.PI * 80}`}
                strokeLinecap="round"
              />
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-5xl font-bold text-on-surface">{overall.toFixed(0)}</span>
              <span className="text-sm text-on-surface-variant">/ 100</span>
              <span className="text-[10px] text-emerald-400 font-bold mt-1 uppercase tracking-wide">
                {overall >= 80 ? 'Good' : overall >= 60 ? 'Fair' : 'Poor'}
              </span>
            </div>
          </div>
        </div>

        <ChartCard title="Security Radar" subtitle="Category breakdown" className="xl:col-span-2">
          {radarData.length > 0 ? (
            <SentinelRadarChart data={radarData} height={280} />
          ) : (
            <div className="flex items-center justify-center h-[280px] text-on-surface-variant text-sm">
              No radar data available
            </div>
          )}
        </ChartCard>
      </div>

      <div className="grid grid-cols-1 gap-6">
        <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
          <h3 className="text-[14px] font-bold text-on-surface mb-4">Category Scores</h3>
          
          {categories.length > 0 ? (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-x-8 gap-y-4">
              {categories.map((cat, i) => (
                <motion.div
                  key={cat.name}
                  initial={{ opacity: 0, x: -10 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: i * 0.05 }}
                >
                  <div className="flex items-center justify-between text-[13px] mb-1.5">
                    <span className="flex items-center gap-2 text-on-surface">
                      <span><Shield size={16} /></span>
                      {cat.name}
                    </span>
                    <div className="flex items-center gap-2">
                      <span className="text-[11px] font-bold text-on-surface-variant">
                        -
                      </span>
                      <span className="font-bold text-on-surface w-12 text-right">{cat.score.toFixed(0)}/100</span>
                    </div>
                  </div>
                  <div className="h-2 bg-surface-container-highest rounded-full overflow-hidden">
                    <motion.div
                      className={cn(
                        'h-full rounded-full',
                        cat.score >= 90 ? 'bg-emerald-400' :
                        cat.score >= 80 ? 'bg-primary' :
                        cat.score >= 70 ? 'bg-amber-400' : 'bg-error'
                      )}
                      initial={{ width: 0 }}
                      animate={{ width: `${cat.score}%` }}
                      transition={{ duration: 0.8, delay: i * 0.05 + 0.2 }}
                    />
                  </div>
                </motion.div>
              ))}
            </div>
          ) : (
             <div className="p-4 text-center text-sm text-on-surface-variant">
               No category scores available
             </div>
          )}
        </div>
      </div>
    </div>
  );
}
