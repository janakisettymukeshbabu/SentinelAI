import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { motion } from 'framer-motion';
import { BarChart3, Download, Share2, FileText, Trash2, Check } from 'lucide-react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KPICard } from '@/components/cards/KPICard';
import { ChartCard, SentinelAreaChart, SentinelDonutChart } from '@/components/charts/Charts';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { GenerateReportModal } from '@/components/modals/GenerateReportModal';
import { ReportDetailsDialog } from '@/components/dialogs/ReportDetailsDialog';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { reportService } from '@/services/report.service';
import { ChartDataPoint } from '@/types/common.types';
import { KPICardSkeleton, ChartSkeleton } from '@/components/shared/LoadingSkeleton';
import { exportToCsv } from '@/utils/exportCsv';

export default function ExecutiveReportsPage() {
  const queryClient = useQueryClient();
  const [searchParams, setSearchParams] = useSearchParams();
  const [deleteDialog, setDeleteDialog] = useState<{ isOpen: boolean; id: string; title: string }>({ isOpen: false, id: '', title: '' });
  const [isGenerateModalOpen, setIsGenerateModalOpen] = useState(false);
  const [selectedReportId, setSelectedReportId] = useState<string | null>(null);
  const [shareFeedback, setShareFeedback] = useState(false);

  useEffect(() => {
    const idParam = searchParams.get('id');
    if (idParam) {
      setSelectedReportId(idParam);
    }
  }, [searchParams]);

  const handleShare = () => {
    const url = window.location.href;
    navigator.clipboard.writeText(url).then(() => {
      setShareFeedback(true);
      setTimeout(() => setShareFeedback(false), 2500);
    }).catch(() => {
      alert('Failed to copy share link to clipboard');
    });
  };

  const { data: kpis, isLoading: kpisLoading } = useQuery({ queryKey: ['report-kpis'], queryFn: reportService.getKpis });
  const { data: postureTrend, isLoading: trendLoading } = useQuery({ queryKey: ['report-trend'], queryFn: reportService.getPostureTrend });
  const { data: riskDistribution, isLoading: riskLoading } = useQuery({ queryKey: ['report-risk'], queryFn: reportService.getRiskDistribution });
  const { data: reportsData, isLoading: reportsLoading } = useQuery({ queryKey: ['report-list'], queryFn: () => reportService.getReports({ pageSize: 6 }) });

  const chartTrend: ChartDataPoint[] = postureTrend?.map(p => ({ name: p.name, score: p.score, compliance: p.compliance, value: p.score })) ?? [];
  const chartRisk: ChartDataPoint[] = riskDistribution?.map(r => ({ name: r.name, value: r.value, color: r.color })) ?? [];
  const reports = reportsData?.data ?? [];

  const deleteMutation = useMutation({
    mutationFn: (id: string) => reportService.deleteReport(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['report-list'] });
      setDeleteDialog({ isOpen: false, id: '', title: '' });
      alert('Report deleted successfully');
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete report');
      setDeleteDialog(prev => ({ ...prev, isOpen: false }));
    }
  });

  const exportData = (dataToExport: any[]) => {
    exportToCsv('SentinelAI_Reports', [
      { header: 'ID', key: 'id' },
      { header: 'Title', key: 'title' },
      { header: 'Type', key: 'type' },
      { header: 'Generated At', key: 'generatedAt' },
      { header: 'Period', key: 'periodLabel' },
      { header: 'Pages', key: 'pages' },
      { header: 'Status', key: 'status' }
    ], dataToExport);
  };

  const handleExport = async () => {
    try {
      await reportService.exportReportsCsv();
    } catch (err: any) {
      alert(err.message || 'Failed to export reports');
    }
  };

  return (
    <div className="p-6 space-y-6">
      <PageHeader
        title="Board & Executive Reporting"
        subtitle="Strategic security insights for executive leadership and board governance"
        icon={<BarChart3 size={22} />}
        actions={
          <div className="flex gap-2">
            <button onClick={handleShare} className="flex items-center gap-2 px-4 py-2 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant text-sm rounded-lg transition-all">
              {shareFeedback ? <Check size={15} className="text-emerald-400" /> : <Share2 size={15} />}
              {shareFeedback ? 'Link Copied!' : 'Share'}
            </button>
            <button onClick={handleExport} className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-sm font-bold rounded-lg transition-all shadow-sm">
              <Download size={15} /> Export CSV
            </button>
          </div>
        }
      />

      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpisLoading ? Array.from({length: 6}).map((_, i) => <KPICardSkeleton key={i} />) : 
          (kpis ?? []).map((k, i) => <KPICard key={k.id} {...k} index={i} />)}
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-6">
        <ChartCard title="Security Posture Trend" subtitle="Quarterly improvement" className="xl:col-span-2">
          {trendLoading ? <ChartSkeleton height={220} /> : (chartTrend.length > 0 ? (
            <SentinelAreaChart
              data={chartTrend}
              areas={[
                { key: 'score', name: 'Security Score', color: '#b4c5ff' },
                { key: 'compliance', name: 'Compliance %', color: '#4cd7f6' },
              ]}
              height={220}
            />
          ) : <div className="flex items-center justify-center h-[220px] text-on-surface-variant text-sm">No historical data available</div>)}
        </ChartCard>
        <ChartCard title="Risk Distribution" subtitle="Active risks by category">
          {riskLoading ? <ChartSkeleton height={220} /> : (chartRisk.length > 0 ? (
            <SentinelDonutChart data={chartRisk} height={220} centerLabel="Risks" centerValue={String(chartRisk.reduce((a, b) => a + b.value, 0))} />
          ) : <div className="flex items-center justify-center h-[220px] text-on-surface-variant text-sm">No risk data</div>)}
        </ChartCard>
      </div>

      {/* Report Library */}
      <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5">
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-[14px] font-bold text-on-surface">Report Library</h3>
          <button
            onClick={() => setIsGenerateModalOpen(true)}
            className="flex items-center gap-2 px-3 py-2 bg-primary hover:bg-primary/90 text-white text-[12px] font-bold rounded-lg transition-all shadow-sm"
          >
            <FileText size={13} /> Generate New Report
          </button>
        </div>
        <div className="space-y-3">
          {reportsLoading ? (
            <div className="text-center py-6 text-on-surface-variant text-sm">Loading reports...</div>
          ) : (reports.length > 0 ? reports.map((r, i) => (
            <motion.div
              key={r.id}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: i * 0.05 }}
              onClick={() => setSelectedReportId(r.id)}
              className="flex items-center gap-4 p-4 bg-surface-container-high/40 rounded-lg border border-outline-variant/10 hover:border-primary/20 hover:bg-surface-container-high/70 transition-all cursor-pointer group"
            >
              <div className="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center text-primary flex-shrink-0">
                <FileText size={18} />
              </div>
              <div className="flex-1 min-w-0">
                <p className="font-semibold text-on-surface text-[13px] group-hover:text-primary transition-colors">{r.title}</p>
                <p className="text-[11px] text-on-surface-variant">
                  {r.type} · Generated {r.generatedAt ? r.generatedAt.split('T')[0] : r.periodLabel} · {r.pages} pages
                </p>
              </div>
              <button 
                onClick={(e) => { e.stopPropagation(); exportData([r]); }}
                className="flex items-center gap-1.5 text-[12px] text-primary hover:underline font-semibold flex-shrink-0 opacity-0 group-hover:opacity-100 transition-opacity"
              >
                <Download size={13} /> Download CSV
              </button>
              <button 
                onClick={(e) => { e.stopPropagation(); setDeleteDialog({ isOpen: true, id: r.id, title: r.title }); }}
                className="flex items-center gap-1.5 text-[12px] text-error hover:underline font-semibold flex-shrink-0 opacity-0 group-hover:opacity-100 transition-opacity ml-2"
              >
                <Trash2 size={13} /> Delete
              </button>
            </motion.div>
          )) : (
            <div className="text-center py-12 border border-dashed border-outline-variant/30 rounded-xl bg-surface-container/30">
              <FileText size={32} className="mx-auto text-on-surface-variant/40 mb-3" />
              <p className="text-sm font-semibold text-on-surface mb-1">No reports generated yet.</p>
              <p className="text-xs text-on-surface-variant mb-4 max-w-sm mx-auto">
                Generate an executive security report to snapshot live compliance scores, remediation posture, and active incidents.
              </p>
              <button
                onClick={() => setIsGenerateModalOpen(true)}
                className="inline-flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white text-xs font-bold rounded-lg transition-all shadow-sm"
              >
                <FileText size={14} /> Generate First Report
              </button>
            </div>
          ))}
        </div>
      </div>

      <GenerateReportModal
        isOpen={isGenerateModalOpen}
        onClose={() => setIsGenerateModalOpen(false)}
        onSuccess={(newReport) => setSelectedReportId(newReport.id)}
      />

      <ReportDetailsDialog
        reportId={selectedReportId}
        isOpen={!!selectedReportId}
        onClose={() => {
          setSelectedReportId(null);
          if (searchParams.get('id')) {
            const newParams = new URLSearchParams(searchParams);
            newParams.delete('id');
            setSearchParams(newParams);
          }
        }}
      />

      <ConfirmDeleteDialog
        isOpen={deleteDialog.isOpen}
        title="Delete Report"
        itemName={deleteDialog.title}
        description="Are you sure you want to delete this report? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog({ isOpen: false, id: '', title: '' })}
        onConfirm={() => deleteMutation.mutate(deleteDialog.id)}
      />
    </div>
  );
}
