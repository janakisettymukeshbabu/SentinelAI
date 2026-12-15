import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  Search,
  Filter,
  ExternalLink,
  Wrench,
  CheckCircle2,
  Clock,
  Shield,
  Layers,
  User,
  Plus,
  Loader2,
  X
} from 'lucide-react';
import { complianceService } from '@/services/compliance.service';
import { remediationService } from '@/services/remediation.service';
import { userService } from '@/services/user.service';
import { ComplianceGap } from '@/types/compliance.types';
import { ComplianceGapDetailsDialog } from '@/components/dialogs/ComplianceGapDetailsDialog';

export default function ComplianceGapsPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [frameworkFilter, setFrameworkFilter] = useState('all');
  const [severityFilter, setSeverityFilter] = useState('all');
  const [statusFilter, setStatusFilter] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedGap, setSelectedGap] = useState<ComplianceGap | null>(null);

  // Remediation Task Creation Modal State
  const [taskModalGap, setTaskModalGap] = useState<ComplianceGap | null>(null);
  const [assigneeId, setAssigneeId] = useState('');
  const [priority, setPriority] = useState<'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'>('MEDIUM');
  const [taskError, setTaskError] = useState<string | null>(null);

  // Fetch Gaps
  const { data: gapsData, isLoading: loadingGaps } = useQuery({
    queryKey: ['compliance-gaps', frameworkFilter, severityFilter, statusFilter, searchQuery],
    queryFn: () => complianceService.getGaps({
      framework: frameworkFilter === 'all' ? undefined : frameworkFilter,
      severity: severityFilter === 'all' ? undefined : severityFilter,
      status: statusFilter === 'all' ? undefined : statusFilter,
      search: searchQuery.trim() || undefined,
      pageSize: 100
    }),
  });

  const gaps = gapsData?.data ?? [];

  // Fetch Solvers for task creation
  const { data: solvers = [] } = useQuery({
    queryKey: ['issue-solvers'],
    queryFn: async () => {
      const res = await userService.getUsers({ role: 'ISSUE_SOLVER', status: 'ACTIVE', pageSize: 100 });
      return res.data ?? [];
    },
    enabled: !!taskModalGap
  });

  // Create Remediation Task Mutation
  const createTaskMutation = useMutation({
    mutationFn: async () => {
      if (!taskModalGap) return;
      return remediationService.createTask({
        sourceEntityType: 'COMPLIANCE_GAP',
        sourceEntityId: taskModalGap.id,
        sourceEntityName: taskModalGap.title,
        title: `Remediate Gap: ${taskModalGap.title}`,
        description: taskModalGap.description || `Address non-compliant control ${taskModalGap.controlId}`,
        priority,
        assigneeId,
      });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['compliance-gaps'] });
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      setTaskModalGap(null);
      setTaskError(null);
    },
    onError: (err: any) => {
      setTaskError(err?.response?.data?.message || 'Failed to create remediation task.');
    }
  });

  const handleOpenCreateTask = (gap: ComplianceGap) => {
    setTaskModalGap(gap);
    setPriority(
      gap.severity === 'critical' ? 'CRITICAL' :
      gap.severity === 'high' ? 'HIGH' :
      gap.severity === 'medium' ? 'MEDIUM' : 'LOW'
    );
    setTaskError(null);
  };

  return (
    <div className="space-y-6 animate-fade-in">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-white tracking-tight flex items-center gap-2">
            <AlertTriangle className="w-7 h-7 text-amber-400" />
            Compliance Gaps & Remediation
          </h1>
          <p className="text-sm text-slate-400 mt-1">
            Track regulatory deficiencies, assign Issue Solvers to remediation tasks, and synchronize control verification.
          </p>
        </div>
      </div>

      {/* Filters Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 p-4 rounded-xl bg-slate-900/60 border border-slate-800">
        <div className="relative flex-1 min-w-[280px]">
          <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search gaps by title, control ID, or description..."
            className="w-full pl-9 pr-4 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white placeholder-slate-500 focus:outline-none focus:border-indigo-500"
          />
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <Filter className="w-4 h-4 text-slate-400" />
          <select
            value={frameworkFilter}
            onChange={(e) => setFrameworkFilter(e.target.value)}
            className="px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
          >
            <option value="all">All Frameworks</option>
            <option value="ISO27001">ISO 27001</option>
            <option value="SOC2">SOC 2</option>
            <option value="NIST">NIST CSF 2.0</option>
            <option value="GDPR">GDPR</option>
            <option value="PCI_DSS">PCI DSS</option>
          </select>

          <select
            value={severityFilter}
            onChange={(e) => setSeverityFilter(e.target.value)}
            className="px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
          >
            <option value="all">All Severities</option>
            <option value="critical">Critical</option>
            <option value="high">High</option>
            <option value="medium">Medium</option>
            <option value="low">Low</option>
          </select>

          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
          >
            <option value="all">All Statuses</option>
            <option value="open">OPEN</option>
            <option value="in_progress">IN_PROGRESS</option>
            <option value="resolved">RESOLVED</option>
          </select>
        </div>
      </div>

      {/* Gaps Table */}
      <div className="rounded-xl bg-slate-900/70 border border-slate-800 overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-950/60 border-b border-slate-800 text-slate-400 font-semibold uppercase tracking-wider">
              <tr>
                <th className="px-4 py-3">Gap ID</th>
                <th className="px-4 py-3">Control / Framework</th>
                <th className="px-4 py-3">Title & Findings</th>
                <th className="px-4 py-3">Severity</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Assignee</th>
                <th className="px-4 py-3">Remediation Task</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/60">
              {loadingGaps ? (
                <tr>
                  <td colSpan={8} className="p-8 text-center text-slate-500">
                    Loading compliance gaps...
                  </td>
                </tr>
              ) : gaps.length === 0 ? (
                <tr>
                  <td colSpan={8} className="p-8 text-center text-slate-500">
                    No compliance gaps found matching current filters.
                  </td>
                </tr>
              ) : (
                gaps.map((gap) => {
                  const isResolved = gap.status === 'resolved';

                  return (
                    <tr
                      key={gap.id}
                      className="hover:bg-slate-800/40 transition-colors cursor-pointer"
                      onClick={() => setSelectedGap(gap)}
                    >
                      <td className="px-4 py-3 font-mono font-semibold text-indigo-400">
                        {gap.id}
                      </td>

                      <td className="px-4 py-3">
                        <div className="font-mono text-slate-300 font-medium">{gap.controlId}</div>
                        <div className="text-[10px] text-slate-500">{gap.framework}</div>
                      </td>

                      <td className="px-4 py-3 max-w-[280px]">
                        <div className="font-semibold text-white truncate">{gap.title}</div>
                        <div className="text-[11px] text-slate-400 truncate mt-0.5">{gap.description}</div>
                      </td>

                      <td className="px-4 py-3">
                        <span className={`px-2 py-0.5 rounded text-[10px] font-semibold uppercase ${
                          gap.severity === 'critical' ? 'bg-rose-500/10 text-rose-400 border border-rose-500/20' :
                          gap.severity === 'high' ? 'bg-amber-500/10 text-amber-400 border border-amber-500/20' :
                          gap.severity === 'medium' ? 'bg-yellow-500/10 text-yellow-400 border border-yellow-500/20' :
                          'bg-slate-800 text-slate-400'
                        }`}>
                          {gap.severity}
                        </span>
                      </td>

                      <td className="px-4 py-3">
                        <span className={`px-2 py-0.5 rounded text-[10px] font-semibold uppercase ${
                          gap.status === 'resolved'
                            ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                            : gap.status === 'in_progress'
                            ? 'bg-blue-500/10 text-blue-400 border border-blue-500/20'
                            : 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                        }`}>
                          {gap.status}
                        </span>
                      </td>

                      <td className="px-4 py-3 text-slate-300">
                        {gap.owner ? (
                          <div className="flex items-center gap-1.5">
                            <User className="w-3.5 h-3.5 text-slate-400" />
                            <span>{gap.owner}</span>
                          </div>
                        ) : (
                          <span className="text-slate-500 italic">Unassigned</span>
                        )}
                      </td>

                      <td className="px-4 py-3" onClick={(e) => e.stopPropagation()}>
                        {gap.remediationTaskId ? (
                          <button
                            onClick={() => navigate('/remediation')}
                            className="flex items-center gap-1 font-mono text-indigo-400 hover:text-indigo-300 underline text-xs"
                          >
                            <span>{gap.remediationTaskId}</span>
                            <ExternalLink className="w-3 h-3" />
                          </button>
                        ) : (
                          <span className="text-slate-500 text-[11px] italic">None</span>
                        )}
                      </td>

                      <td className="px-4 py-3 text-right" onClick={(e) => e.stopPropagation()}>
                        {gap.remediationTaskId ? (
                          <button
                            onClick={() => navigate('/remediation')}
                            className="px-2.5 py-1 bg-slate-800 hover:bg-slate-700 text-slate-300 rounded text-xs transition-colors"
                          >
                            View Task
                          </button>
                        ) : (
                          !isResolved && (
                            <button
                              onClick={() => handleOpenCreateTask(gap)}
                              className="px-2.5 py-1 bg-indigo-600 hover:bg-indigo-500 text-white rounded text-xs font-medium transition-colors shadow"
                            >
                              Create Task
                            </button>
                          )
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Gap Details Dialog */}
      <ComplianceGapDetailsDialog
        gap={selectedGap}
        isOpen={!!selectedGap}
        onClose={() => setSelectedGap(null)}
        onCreateTask={handleOpenCreateTask}
      />

      {/* Create Remediation Task Modal */}
      {taskModalGap && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
          <div className="relative w-full max-w-lg bg-slate-900 border border-slate-800 rounded-xl shadow-2xl p-6 overflow-hidden">
            <div className="flex items-center justify-between pb-4 border-b border-slate-800">
              <div className="flex items-center gap-2">
                <div className="p-2 rounded-lg bg-indigo-500/10 text-indigo-400">
                  <Wrench className="w-5 h-5" />
                </div>
                <div>
                  <h2 className="text-lg font-semibold text-white">Create Remediation Task</h2>
                  <p className="text-xs text-slate-400 font-mono">From Gap: {taskModalGap.id}</p>
                </div>
              </div>
              <button
                onClick={() => setTaskModalGap(null)}
                className="p-1 text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {taskError && (
              <div className="mt-4 p-3 rounded-lg bg-red-500/10 border border-red-500/20 text-red-400 text-sm">
                {taskError}
              </div>
            )}

            <form
              onSubmit={(e) => {
                e.preventDefault();
                setTaskError(null);
                createTaskMutation.mutate();
              }}
              className="mt-4 space-y-4"
            >
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Gap Subject</label>
                <input
                  type="text"
                  disabled
                  value={taskModalGap.title}
                  className="w-full px-3 py-2 bg-slate-950 border border-slate-800 rounded-lg text-sm text-slate-400"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Assign Issue Solver *</label>
                <select
                  required
                  value={assigneeId}
                  onChange={(e) => setAssigneeId(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="">Select an active Issue Solver...</option>
                  {solvers.map((solver: any) => (
                    <option key={solver.id} value={solver.id}>
                      {solver.name || `${solver.firstName || ''} ${solver.lastName || ''}`.trim() || solver.email} ({solver.email})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Task Priority</label>
                <select
                  value={priority}
                  onChange={(e) => setPriority(e.target.value as any)}
                  className="w-full px-3 py-2 bg-slate-800 border border-slate-700 rounded-lg text-sm text-white focus:outline-none focus:border-indigo-500"
                >
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="CRITICAL">CRITICAL</option>
                </select>
              </div>

              <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-800">
                <button
                  type="button"
                  onClick={() => setTaskModalGap(null)}
                  className="px-4 py-2 text-sm text-slate-400 hover:text-white rounded-lg hover:bg-slate-800 transition-colors"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={createTaskMutation.isPending || !assigneeId}
                  className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-500 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-50"
                >
                  {createTaskMutation.isPending && <Loader2 className="w-4 h-4 animate-spin" />}
                  Assign Task
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
