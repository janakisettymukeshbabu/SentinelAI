import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  ShieldCheck,
  Plus,
  RefreshCw,
  Search,
  Filter,
  CheckCircle,
  XCircle,
  AlertCircle,
  Clock,
  Layers,
  ChevronRight,
  ClipboardList,
  BarChart3,
  Calendar,
  User,
  ExternalLink
} from 'lucide-react';
import { complianceService } from '@/services/compliance.service';
import { ComplianceAssessment, ComplianceControl, ComplianceFramework } from '@/types/compliance.types';
import { NewAssessmentModal } from '@/components/modals/NewAssessmentModal';
import { EvaluateControlModal } from '@/components/modals/EvaluateControlModal';

export default function ComplianceAssessmentPage() {
  const queryClient = useQueryClient();
  const [selectedFramework, setSelectedFramework] = useState<string>('all');
  const [selectedAssessment, setSelectedAssessment] = useState<ComplianceAssessment | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [isNewAssessmentOpen, setIsNewAssessmentOpen] = useState(false);
  const [evaluatingControl, setEvaluatingControl] = useState<ComplianceControl | null>(null);

  // Fetch assessments
  const { data: assessments = [], isLoading: loadingAssessments } = useQuery({
    queryKey: ['compliance-assessments', selectedFramework],
    queryFn: () => complianceService.getAssessments(selectedFramework === 'all' ? undefined : selectedFramework),
  });

  // Fetch controls
  const { data: controlsData, isLoading: loadingControls } = useQuery({
    queryKey: ['compliance-controls', selectedAssessment?.framework, selectedAssessment?.id],
    queryFn: () => complianceService.getControls({
      framework: selectedAssessment?.framework,
      pageSize: 50
    }),
  });

  const controls = controlsData?.data ?? [];

  // Filter controls if assessment selected
  const assessmentControls = selectedAssessment
    ? controls.filter(c => !c.assessmentId || c.assessmentId === selectedAssessment.id)
    : controls;

  // Recalculate Score Mutation
  const recalculateMutation = useMutation({
    mutationFn: (assessmentId: string) => complianceService.recalculateAssessmentScore(assessmentId),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['compliance-assessments'] });
      queryClient.invalidateQueries({ queryKey: ['compliance-stats'] });
      if (selectedAssessment?.id === updated.id) {
        setSelectedAssessment(updated);
      }
    },
  });

  const filteredAssessments = assessments.filter(a =>
    a.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
    (a.leadAssessor && a.leadAssessor.toLowerCase().includes(searchQuery.toLowerCase())) ||
    a.framework.toLowerCase().includes(searchQuery.toLowerCase())
  );

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
            <ShieldCheck className="w-7 h-7 text-indigo-400" />
            Compliance Assessments & Controls
          </h1>
          <p className="text-sm text-slate-400 mt-1">
            Conduct formal evaluations of regulatory frameworks, evaluate controls, identify gaps, and calculate authoritative compliance scores.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={() => setIsNewAssessmentOpen(true)}
            className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors shadow-lg shadow-indigo-600/20"
          >
            <Plus className="w-4 h-4" />
            New Assessment
          </button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 p-4 rounded-xl bg-slate-900/60 border border-slate-800">
        <div className="flex items-center gap-3 flex-1 min-w-[280px]">
          <div className="relative flex-1">
            <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search assessments by name, framework, or assessor..."
              className="w-full pl-9 pr-4 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
            />
          </div>
        </div>

        <div className="flex items-center gap-3">
          <Filter className="w-4 h-4 text-slate-400" />
          <select
            value={selectedFramework}
            onChange={(e) => setSelectedFramework(e.target.value)}
            className="px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
          >
            <option value="all">All Frameworks</option>
            <option value="ISO27001">ISO 27001</option>
            <option value="SOC2">SOC 2</option>
            <option value="NIST">NIST CSF 2.0</option>
            <option value="GDPR">GDPR</option>
            <option value="PCI_DSS">PCI DSS</option>
            <option value="HIPAA">HIPAA</option>
          </select>
        </div>
      </div>

      {/* Grid: Assessments Table & Controls Detail */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left / Top: Assessments List */}
        <div className={`${selectedAssessment ? 'lg:col-span-5' : 'lg:col-span-12'} space-y-4`}>
          <div className="rounded-xl bg-slate-900/70 border border-slate-800 overflow-hidden">
            <div className="p-4 border-b border-slate-800 flex items-center justify-between">
              <h2 className="text-base font-semibold text-white flex items-center gap-2">
                <ClipboardList className="w-5 h-5 text-indigo-400" />
                Assessments Register ({filteredAssessments.length})
              </h2>
            </div>

            {loadingAssessments ? (
              <div className="p-8 text-center text-slate-500">Loading assessments...</div>
            ) : filteredAssessments.length === 0 ? (
              <div className="p-8 text-center text-slate-500">
                No compliance assessments found matching criteria.
              </div>
            ) : (
              <div className="divide-y divide-slate-800">
                {filteredAssessments.map((assessment) => {
                  const isSelected = selectedAssessment?.id === assessment.id;
                  const score = assessment.complianceScore ?? 0;

                  return (
                    <div
                      key={assessment.id}
                      onClick={() => setSelectedAssessment(assessment)}
                      className={`p-4 transition-all cursor-pointer hover:bg-slate-800/50 ${
                        isSelected ? 'bg-indigo-950/20 border-l-4 border-indigo-500' : ''
                      }`}
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="px-2 py-0.5 rounded text-xs font-medium bg-slate-800 text-indigo-300 border border-slate-700">
                              {assessment.frameworkDisplayName || assessment.framework}
                            </span>
                            <span className={`px-2 py-0.5 rounded text-xs font-medium ${
                              assessment.status === 'compliant'
                                ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                                : assessment.status === 'non_compliant'
                                ? 'bg-red-500/10 text-red-400 border border-red-500/20'
                                : 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                            }`}>
                              {assessment.status.toUpperCase()}
                            </span>
                          </div>
                          <h3 className="text-sm font-semibold text-white mt-1.5">{assessment.name}</h3>
                          {assessment.description && (
                            <p className="text-xs text-slate-400 line-clamp-1 mt-0.5">{assessment.description}</p>
                          )}
                        </div>

                        {/* Compliance Score Gauge */}
                        <div className="text-right">
                          <div className="text-lg font-bold text-white">{score.toFixed(1)}%</div>
                          <div className="text-[10px] text-slate-500 uppercase tracking-wider">Score</div>
                        </div>
                      </div>

                      {/* Assessment Metrics Bar */}
                      <div className="grid grid-cols-4 gap-2 mt-3 pt-3 border-t border-slate-800/60 text-xs">
                        <div>
                          <span className="text-slate-500 block text-[10px]">Evaluated</span>
                          <span className="font-medium text-slate-300">{assessment.evaluatedControlCount ?? 0}</span>
                        </div>
                        <div>
                          <span className="text-slate-500 block text-[10px]">Passed</span>
                          <span className="font-medium text-emerald-400">{assessment.passedControlCount ?? 0}</span>
                        </div>
                        <div>
                          <span className="text-slate-500 block text-[10px]">Failed</span>
                          <span className="font-medium text-red-400">{assessment.failedControlCount ?? 0}</span>
                        </div>
                        <div>
                          <span className="text-slate-500 block text-[10px]">Gaps</span>
                          <span className="font-medium text-amber-400">{assessment.identifiedGapCount ?? 0}</span>
                        </div>
                      </div>

                      <div className="flex items-center justify-between text-[11px] text-slate-500 mt-2">
                        <span className="flex items-center gap-1">
                          <User className="w-3 h-3" /> {assessment.leadAssessor || 'Unassigned'}
                        </span>
                        {assessment.targetDate && (
                          <span className="flex items-center gap-1">
                            <Calendar className="w-3 h-3" /> {new Date(assessment.targetDate).toLocaleDateString()}
                          </span>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>

        {/* Right: Controls & Closed-Loop Evaluation */}
        {selectedAssessment && (
          <div className="lg:col-span-7 space-y-4">
            <div className="rounded-xl bg-slate-900/70 border border-slate-800 p-5 space-y-4">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-slate-800">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-semibold px-2 py-0.5 rounded bg-indigo-500/10 text-indigo-400 border border-indigo-500/20">
                      {selectedAssessment.framework}
                    </span>
                    <h2 className="text-lg font-bold text-white">{selectedAssessment.name}</h2>
                  </div>
                  <p className="text-xs text-slate-400 mt-1">{selectedAssessment.description}</p>
                </div>

                <button
                  onClick={() => recalculateMutation.mutate(selectedAssessment.id)}
                  disabled={recalculateMutation.isPending}
                  className="flex items-center gap-2 px-3 py-1.5 bg-slate-800 hover:bg-slate-700 text-slate-300 hover:text-white text-xs font-medium rounded-lg border border-slate-700 transition-colors disabled:opacity-50"
                  title="Recalculate Authoritative Score"
                >
                  <RefreshCw className={`w-3.5 h-3.5 ${recalculateMutation.isPending ? 'animate-spin' : ''}`} />
                  Recalculate Score
                </button>
              </div>

              {/* Assessment Summary Stats Banner */}
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-3 p-4 rounded-xl bg-slate-950/60 border border-slate-800">
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold">Compliance Score</span>
                  <div className="text-xl font-black text-indigo-400">
                    {(selectedAssessment.complianceScore ?? 0).toFixed(1)}%
                  </div>
                  <span className="text-[10px] text-slate-500">Passed / Evaluated</span>
                </div>
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold">Evaluated</span>
                  <div className="text-xl font-bold text-white">{selectedAssessment.evaluatedControlCount ?? 0}</div>
                  <span className="text-[10px] text-slate-500">Active Controls</span>
                </div>
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold">Passed</span>
                  <div className="text-xl font-bold text-emerald-400">{selectedAssessment.passedControlCount ?? 0}</div>
                  <span className="text-[10px] text-slate-500">Implemented</span>
                </div>
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold">Failed</span>
                  <div className="text-xl font-bold text-red-400">{selectedAssessment.failedControlCount ?? 0}</div>
                  <span className="text-[10px] text-slate-500">Action Required</span>
                </div>
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold">Gaps</span>
                  <div className="text-xl font-bold text-amber-400">{selectedAssessment.identifiedGapCount ?? 0}</div>
                  <span className="text-[10px] text-slate-500">Traceable Tasks</span>
                </div>
              </div>

              {/* Controls List for Selected Assessment */}
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                    <Layers className="w-4 h-4 text-indigo-400" />
                    Controls ({assessmentControls.length})
                  </h3>
                </div>

                {loadingControls ? (
                  <div className="p-6 text-center text-slate-500 text-sm">Loading controls...</div>
                ) : assessmentControls.length === 0 ? (
                  <div className="p-8 text-center text-slate-500 rounded-lg bg-slate-950/40 border border-dashed border-slate-800">
                    <p className="text-sm">No controls linked to this assessment yet.</p>
                    <p className="text-xs text-slate-500 mt-1">Controls created for {selectedAssessment.framework} will appear here.</p>
                  </div>
                ) : (
                  <div className="space-y-2 max-h-[500px] overflow-y-auto pr-1">
                    {assessmentControls.map((ctrl) => {
                      const isImplemented = ctrl.status === 'implemented';
                      const isNotImplemented = ctrl.status === 'not_implemented';
                      const isPartial = ctrl.status === 'partial';

                      return (
                        <div
                          key={ctrl.id}
                          className="p-3 rounded-lg bg-slate-950/60 border border-slate-800 hover:border-slate-700 transition-colors flex items-center justify-between gap-3"
                        >
                          <div className="space-y-1 flex-1 min-w-0">
                            <div className="flex items-center gap-2">
                              <span className="px-1.5 py-0.5 rounded text-[11px] font-mono font-medium bg-slate-800 text-indigo-300 border border-slate-700">
                                {ctrl.controlId}
                              </span>
                              <span className={`px-1.5 py-0.5 rounded text-[10px] font-semibold uppercase ${
                                isImplemented
                                  ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                                  : isNotImplemented
                                  ? 'bg-red-500/10 text-red-400 border border-red-500/20'
                                  : isPartial
                                  ? 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                                  : 'bg-slate-800 text-slate-400'
                              }`}>
                                {ctrl.status}
                              </span>
                              {ctrl.linkedPolicyTitle && (
                                <span className="text-[10px] text-slate-500 truncate">
                                  Policy: {ctrl.linkedPolicyTitle}
                                </span>
                              )}
                            </div>
                            <h4 className="text-xs font-semibold text-white truncate">{ctrl.title}</h4>
                            <p className="text-[11px] text-slate-400 line-clamp-1">{ctrl.description}</p>
                          </div>

                          <div className="flex items-center gap-3 shrink-0">
                            <div className="text-right">
                              <span className="text-xs font-bold text-white">{ctrl.score ?? 0}</span>
                              <span className="block text-[9px] text-slate-500 uppercase">Score</span>
                            </div>

                            <button
                              onClick={() => setEvaluatingControl(ctrl)}
                              className="px-2.5 py-1.5 bg-indigo-600/20 hover:bg-indigo-600/30 text-indigo-300 border border-indigo-500/30 rounded text-xs font-medium transition-colors"
                            >
                              Evaluate
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </div>

      {/* New Assessment Modal */}
      <NewAssessmentModal
        isOpen={isNewAssessmentOpen}
        onClose={() => setIsNewAssessmentOpen(false)}
      />

      {/* Evaluate Control Modal */}
      <EvaluateControlModal
        isOpen={!!evaluatingControl}
        onClose={() => setEvaluatingControl(null)}
        control={evaluatingControl}
        assessmentId={selectedAssessment?.id}
      />
    </div>
  );
}
