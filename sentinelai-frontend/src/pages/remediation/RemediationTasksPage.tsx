import { useState, useEffect } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  Wrench, Plus, Search, Filter, ShieldCheck, CheckCircle2,
  Clock, AlertCircle, X, Check, Lock, ArrowRight, UserCheck,
  AlertTriangle, CheckCircle, Info, ExternalLink
} from 'lucide-react';
import { remediationService, CreateRemediationTaskPayload } from '@/services/remediation.service';
import { userService } from '@/services/user.service';
import { vulnerabilityService } from '@/services/vulnerability.service';
import { riskService } from '@/services/risk.service';
import { complianceService } from '@/services/compliance.service';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { RemediationTask, RemediationStatus, RemediationSourceType, RemediationPriority } from '@/types/remediation.types';
import { cn } from '@/lib/utils';
import { format } from 'date-fns';

type BadgeVariant = 'critical' | 'high' | 'medium' | 'low' | 'info' | 'success' | 'warning' | 'default';

const priorityVariant = (p: string): BadgeVariant => {
  switch (p?.toUpperCase()) {
    case 'CRITICAL': return 'critical';
    case 'HIGH': return 'high';
    case 'MEDIUM': return 'medium';
    case 'LOW': return 'low';
    default: return 'default';
  }
};

const statusVariant = (s: string): BadgeVariant => {
  switch (s?.toUpperCase()) {
    case 'ASSIGNED': return 'warning';
    case 'IN_PROGRESS': return 'info';
    case 'RESOLVED': return 'success';
    case 'VERIFIED': return 'high';
    case 'CLOSED': return 'default';
    default: return 'default';
  }
};

export default function RemediationTasksPage() {
  const queryClient = useQueryClient();

  // Filters
  const [statusFilter, setStatusFilter] = useState('all');
  const [sourceTypeFilter, setSourceTypeFilter] = useState('all');
  const [priorityFilter, setPriorityFilter] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');

  // Modals
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [detailsTask, setDetailsTask] = useState<RemediationTask | null>(null);
  const [verifyTask, setVerifyTask] = useState<RemediationTask | null>(null);
  const [verificationNotes, setVerificationNotes] = useState('');
  const [verificationApproved, setVerificationApproved] = useState(true);
  const [resolveTask, setResolveTask] = useState<RemediationTask | null>(null);
  const [resolutionSummary, setResolutionSummary] = useState('');

  // New task form state
  const [newTask, setNewTask] = useState<CreateRemediationTaskPayload>({
    sourceEntityType: 'VULNERABILITY',
    sourceEntityId: '',
    sourceEntityName: '',
    title: '',
    description: '',
    priority: 'HIGH',
    assigneeId: '',
    dueDate: '',
  });

  const [searchParams] = useSearchParams();

  useEffect(() => {
    const searchParam = searchParams.get('search');
    if (searchParam) {
      setSearchQuery(searchParam);
    }

    const source = searchParams.get('source');
    const sourceId = searchParams.get('sourceId');
    if (source && sourceId) {
      setCreateModalOpen(true);
      if (source === 'VULNERABILITY') {
        setNewTask((prev) => ({
          ...prev,
          sourceEntityType: 'VULNERABILITY',
          sourceEntityId: sourceId,
          title: `Remediate: ${sourceId}`,
        }));
        vulnerabilityService.getVulnerabilityById(sourceId).then((v) => {
          if (v) {
            setNewTask((prev) => ({
              ...prev,
              sourceEntityId: v.id,
              sourceEntityName: v.title,
              title: `Remediate: ${v.title}`,
              description: v.description || (v.remediation?.description ?? ''),
              priority: (v.severity?.toUpperCase() as any) || 'HIGH',
            }));
          }
        }).catch(() => {});
      }
    }
  }, [searchParams]);

  // Queries
  const { data: stats } = useQuery({
    queryKey: ['remediationStats'],
    queryFn: () => remediationService.getStats(),
    refetchInterval: 5000,
  });

  const { data: taskData, isLoading } = useQuery({
    queryKey: ['remediationTasks', statusFilter, sourceTypeFilter, priorityFilter, searchQuery],
    queryFn: () => remediationService.getTasks({
      status: statusFilter,
      sourceEntityType: sourceTypeFilter,
      priority: priorityFilter,
      search: searchQuery || undefined,
    }),
    refetchInterval: 4000,
  });

  const { data: solversData } = useQuery({
    queryKey: ['issueSolvers'],
    queryFn: () => remediationService.getSolvers(),
  });

  // Real Source Entity Queries for Create Remediation Modal
  const { data: vulnerabilitiesData, isLoading: isLoadingVulns } = useQuery({
    queryKey: ['remediationSources', 'vulnerabilities'],
    queryFn: () => vulnerabilityService.getVulnerabilities({ pageSize: 100 }),
    enabled: createModalOpen && newTask.sourceEntityType === 'VULNERABILITY',
  });

  const { data: risksData, isLoading: isLoadingRisks } = useQuery({
    queryKey: ['remediationSources', 'risks'],
    queryFn: () => riskService.getRisks({ pageSize: 100 }),
    enabled: createModalOpen && newTask.sourceEntityType === 'RISK',
  });

  const { data: complianceGapsData, isLoading: isLoadingGaps } = useQuery({
    queryKey: ['remediationSources', 'gaps'],
    queryFn: () => complianceService.getGaps({ pageSize: 100 }),
    enabled: createModalOpen && newTask.sourceEntityType === 'COMPLIANCE_GAP',
  });

  // Source entity selection handlers
  const handleSourceTypeChange = (type: string) => {
    setNewTask((prev) => ({
      ...prev,
      sourceEntityType: type,
      sourceEntityId: '',
      sourceEntityName: '',
      title: '',
      description: '',
      priority: 'HIGH',
    }));
  };

  const handleSelectVulnerability = (id: string) => {
    if (!id) {
      setNewTask((prev) => ({ ...prev, sourceEntityId: '', sourceEntityName: '', title: '', description: '' }));
      return;
    }
    const item = vulnerabilitiesData?.data?.find((v) => v.id === id);
    if (item) {
      const priorityMap: Record<string, string> = {
        CRITICAL: 'CRITICAL',
        HIGH: 'HIGH',
        MEDIUM: 'MEDIUM',
        LOW: 'LOW',
      };
      setNewTask((prev) => ({
        ...prev,
        sourceEntityId: item.id,
        sourceEntityName: item.title,
        title: `Remediate: ${item.title}`,
        description: item.description || (item.remediation?.description ?? ''),
        priority: priorityMap[item.severity?.toUpperCase()] || 'HIGH',
      }));
    }
  };

  const handleSelectRisk = (id: string) => {
    if (!id) {
      setNewTask((prev) => ({ ...prev, sourceEntityId: '', sourceEntityName: '', title: '', description: '' }));
      return;
    }
    const item = risksData?.data?.find((r) => r.id === id);
    if (item) {
      const priorityMap: Record<string, string> = {
        CRITICAL: 'CRITICAL',
        HIGH: 'HIGH',
        MEDIUM: 'MEDIUM',
        LOW: 'LOW',
      };
      setNewTask((prev) => ({
        ...prev,
        sourceEntityId: item.id,
        sourceEntityName: item.title,
        title: `Mitigate Risk: ${item.title}`,
        description: item.description || '',
        priority: priorityMap[item.level?.toUpperCase()] || 'HIGH',
      }));
    }
  };

  const handleSelectComplianceGap = (id: string) => {
    if (!id) {
      setNewTask((prev) => ({ ...prev, sourceEntityId: '', sourceEntityName: '', title: '', description: '' }));
      return;
    }
    const item = complianceGapsData?.data?.find((g) => g.id === id);
    if (item) {
      const priorityMap: Record<string, string> = {
        CRITICAL: 'CRITICAL',
        HIGH: 'HIGH',
        MEDIUM: 'MEDIUM',
        LOW: 'LOW',
      };
      setNewTask((prev) => ({
        ...prev,
        sourceEntityId: item.id,
        sourceEntityName: item.title,
        title: `Address Gap: ${item.title}`,
        description: item.description || item.remediation || '',
        priority: priorityMap[item.severity?.toUpperCase()] || 'HIGH',
      }));
    }
  };

  // Check if an active (non-closed) task already exists for this source entity
  const activeExistingTask = newTask.sourceEntityId
    ? (taskData?.data || []).find(
        (t) =>
          t.sourceEntityType === newTask.sourceEntityType &&
          t.sourceEntityId === newTask.sourceEntityId &&
          t.status !== 'CLOSED'
      )
    : null;

  // Mutations
  const createMutation = useMutation({
    mutationFn: (payload: CreateRemediationTaskPayload) => remediationService.createTask(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      queryClient.invalidateQueries({ queryKey: ['remediationStats'] });
      setCreateModalOpen(false);
      setNewTask({
        sourceEntityType: 'VULNERABILITY',
        sourceEntityId: '',
        sourceEntityName: '',
        title: '',
        description: '',
        priority: 'HIGH',
        assigneeId: '',
        dueDate: '',
      });
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || err.message || 'Failed to create remediation task');
    },
  });

  const startWorkMutation = useMutation({
    mutationFn: (id: string) => remediationService.updateStatus(id, { status: 'IN_PROGRESS', note: 'Work started by assignee' }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      queryClient.invalidateQueries({ queryKey: ['remediationStats'] });
      if (detailsTask) {
        setDetailsTask((prev) => (prev ? { ...prev, status: 'IN_PROGRESS' } : null));
      }
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || err.message || 'Failed to start work');
    },
  });

  const resolveMutation = useMutation({
    mutationFn: ({ id, summary }: { id: string; summary: string }) =>
      remediationService.resolveTask(id, summary),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      queryClient.invalidateQueries({ queryKey: ['remediationStats'] });
      setResolveTask(null);
      setResolutionSummary('');
      if (detailsTask) {
        setDetailsTask(null);
      }
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || err.message || 'Failed to submit resolution');
    },
  });

  const verifyMutation = useMutation({
    mutationFn: ({ id, approved, notes }: { id: string; approved: boolean; notes: string }) =>
      remediationService.verifyTask(id, { approved, verificationNotes: notes }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      queryClient.invalidateQueries({ queryKey: ['remediationStats'] });
      setVerifyTask(null);
      setVerificationNotes('');
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || err.message || 'Failed to verify task');
    },
  });

  const closeMutation = useMutation({
    mutationFn: (id: string) => remediationService.closeTask(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['remediationTasks'] });
      queryClient.invalidateQueries({ queryKey: ['remediationStats'] });
      if (detailsTask) setDetailsTask(null);
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || err.message || 'Failed to close task');
    },
  });

  const handleCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTask.sourceEntityId.trim() || !newTask.title.trim() || !newTask.assigneeId) {
      alert('Please select a source record and assign an issue solver.');
      return;
    }
    if (activeExistingTask) {
      alert(`A remediation task (${activeExistingTask.taskId}) already exists for this ${newTask.sourceEntityType.toLowerCase().replace('_', ' ')}.`);
      return;
    }
    createMutation.mutate(newTask);
  };

  const tasks = taskData?.data || [];

  return (
    <div className="p-6 max-w-[1600px] mx-auto space-y-6">
      <PageHeader
        title="Remediation Engine"
        subtitle="Core remediation task work queue, assignment, verification, and lifecycle management"
        icon={<Wrench className="w-6 h-6" />}
        actions={
          <button
            onClick={() => setCreateModalOpen(true)}
            className="flex items-center gap-2 px-4 py-2 bg-primary hover:bg-primary/90 text-white rounded-lg text-sm font-semibold transition-colors shadow-sm"
          >
            <Plus className="w-4 h-4" />
            Create Remediation Task
          </button>
        }
      />

      {/* KPI Stats Strip */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-on-surface-variant">Total Tasks</span>
          <div className="text-2xl font-bold text-on-surface mt-2">{stats?.total ?? 0}</div>
          <span className="text-xs text-on-surface-variant/80 mt-1">Across all GRC domains</span>
        </div>

        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-amber-500">Assigned</span>
          <div className="text-2xl font-bold text-amber-500 mt-2">{stats?.assigned ?? 0}</div>
          <span className="text-xs text-on-surface-variant/80 mt-1">Pending start of work</span>
        </div>

        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-sky-400">In Progress</span>
          <div className="text-2xl font-bold text-sky-400 mt-2">{stats?.inProgress ?? 0}</div>
          <span className="text-xs text-on-surface-variant/80 mt-1">Active solver fixes</span>
        </div>

        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-emerald-400">Resolved</span>
          <div className="text-2xl font-bold text-emerald-400 mt-2">{stats?.resolved ?? 0}</div>
          <span className="text-xs text-emerald-500/90 mt-1">Awaiting verification</span>
        </div>

        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-purple-400">Verified</span>
          <div className="text-2xl font-bold text-purple-400 mt-2">{stats?.verified ?? 0}</div>
          <span className="text-xs text-on-surface-variant/80 mt-1">Ready for terminal close</span>
        </div>

        <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-col justify-between">
          <span className="text-xs font-semibold uppercase tracking-wider text-on-surface-variant">Closed</span>
          <div className="text-2xl font-bold text-on-surface-variant mt-2">{stats?.closed ?? 0}</div>
          <span className="text-xs text-on-surface-variant/80 mt-1">Terminal audit state</span>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl p-4 flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-3">
          {/* Status filter tabs */}
          <div className="flex items-center bg-surface-container-highest rounded-lg p-1 text-xs font-semibold">
            {['all', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'VERIFIED', 'CLOSED'].map((s) => (
              <button
                key={s}
                onClick={() => setStatusFilter(s)}
                className={cn(
                  'px-3 py-1.5 rounded-md transition-colors',
                  statusFilter === s
                    ? 'bg-primary text-white shadow-sm'
                    : 'text-on-surface-variant hover:text-on-surface'
                )}
              >
                {s === 'all' ? 'All' : s.replace('_', ' ')}
              </button>
            ))}
          </div>

          {/* Source Type Filter */}
          <select
            value={sourceTypeFilter}
            onChange={(e) => setSourceTypeFilter(e.target.value)}
            className="bg-surface-container-highest border border-outline-variant/30 rounded-lg px-3 py-1.5 text-xs text-on-surface focus:outline-none focus:border-primary"
          >
            <option value="all">All Sources</option>
            <option value="VULNERABILITY">Vulnerability</option>
            <option value="RISK">Risk</option>
            <option value="COMPLIANCE_GAP">Compliance Gap</option>
          </select>

          {/* Priority Filter */}
          <select
            value={priorityFilter}
            onChange={(e) => setPriorityFilter(e.target.value)}
            className="bg-surface-container-highest border border-outline-variant/30 rounded-lg px-3 py-1.5 text-xs text-on-surface focus:outline-none focus:border-primary"
          >
            <option value="all">All Priorities</option>
            <option value="CRITICAL">Critical</option>
            <option value="HIGH">High</option>
            <option value="MEDIUM">Medium</option>
            <option value="LOW">Low</option>
          </select>
        </div>

        {/* Search */}
        <div className="relative min-w-[260px]">
          <Search className="w-4 h-4 text-on-surface-variant absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            placeholder="Search by title, ID, entity..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full pl-9 pr-3 py-1.5 bg-surface-container-highest border border-outline-variant/30 rounded-lg text-xs text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary"
          />
        </div>
      </div>

      {/* Remediation Tasks Table */}
      <div className="bg-surface-container-low border border-outline-variant/20 rounded-xl overflow-hidden shadow-sm">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm text-on-surface">
            <thead className="bg-surface-container-highest/60 border-b border-outline-variant/20 text-xs font-semibold uppercase text-on-surface-variant">
              <tr>
                <th className="px-4 py-3">Task ID</th>
                <th className="px-4 py-3">Source Entity</th>
                <th className="px-4 py-3">Title</th>
                <th className="px-4 py-3">Priority</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Assignee</th>
                <th className="px-4 py-3">Due Date</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-outline-variant/15">
              {isLoading ? (
                <tr>
                  <td colSpan={8} className="px-4 py-12 text-center text-on-surface-variant">
                    <div className="flex justify-center items-center gap-2">
                      <div className="w-4 h-4 border-2 border-primary border-t-transparent rounded-full animate-spin" />
                      <span>Loading remediation tasks...</span>
                    </div>
                  </td>
                </tr>
              ) : tasks.length === 0 ? (
                <tr>
                  <td colSpan={8} className="px-4 py-12 text-center text-on-surface-variant">
                    No remediation tasks found matching the criteria.
                  </td>
                </tr>
              ) : (
                tasks.map((task) => (
                  <tr key={task.id} className="hover:bg-surface-container-highest/30 transition-colors">
                    <td className="px-4 py-3.5 font-mono text-xs font-bold text-primary">
                      {task.taskId || task.id}
                    </td>
                    <td className="px-4 py-3.5">
                      <div className="space-y-1">
                        <div className="flex items-center gap-2">
                          <span className={cn(
                            'px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wide',
                            task.sourceEntityType === 'VULNERABILITY' && 'bg-red-500/15 text-red-400 border border-red-500/25',
                            task.sourceEntityType === 'RISK' && 'bg-amber-500/15 text-amber-400 border border-amber-500/25',
                            task.sourceEntityType === 'COMPLIANCE_GAP' && 'bg-purple-500/15 text-purple-400 border border-purple-500/25'
                          )}>
                            {task.sourceEntityType?.replace('_', ' ')}
                          </span>
                          <span className="text-xs text-primary font-mono font-medium">{task.sourceEntityId}</span>
                        </div>
                        {task.sourceEntityName && (
                          <p className="text-xs text-on-surface-variant font-medium line-clamp-1 max-w-[240px]" title={task.sourceEntityName}>
                            {task.sourceEntityName}
                          </p>
                        )}
                      </div>
                    </td>
                    <td className="px-4 py-3.5 font-medium max-w-[280px] truncate" title={task.title}>
                      {task.title}
                    </td>
                    <td className="px-4 py-3.5">
                      <StatusBadge variant={priorityVariant(task.priority)} label={task.priority} size="sm" />
                    </td>
                    <td className="px-4 py-3.5">
                      <StatusBadge variant={statusVariant(task.status)} label={task.status} size="sm" dot />
                    </td>
                    <td className="px-4 py-3.5 text-xs text-on-surface-variant">
                      {task.assignee?.name || task.assigneeId || 'Unassigned'}
                    </td>
                    <td className="px-4 py-3.5 text-xs text-on-surface-variant whitespace-nowrap">
                      {task.dueDate ? format(new Date(task.dueDate), 'MMM dd, yyyy') : '—'}
                    </td>
                    <td className="px-4 py-3.5 text-right space-x-2 whitespace-nowrap">
                      <button
                        onClick={() => setDetailsTask(task)}
                        className="px-2.5 py-1 text-xs rounded border border-outline-variant/30 hover:bg-surface-container-highest transition-colors"
                      >
                        Details
                      </button>

                      {task.status === 'ASSIGNED' && (
                        <button
                          onClick={() => startWorkMutation.mutate(task.id)}
                          disabled={startWorkMutation.isPending}
                          className="px-2.5 py-1 text-xs rounded bg-blue-500/20 text-blue-300 border border-blue-500/30 hover:bg-blue-500/30 font-semibold transition-colors disabled:opacity-50"
                        >
                          Start Work
                        </button>
                      )}

                      {task.status === 'IN_PROGRESS' && (
                        <button
                          onClick={() => {
                            setResolveTask(task);
                            setResolutionSummary('');
                          }}
                          className="px-2.5 py-1 text-xs rounded bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 hover:bg-emerald-500/30 font-semibold transition-colors"
                        >
                          Resolve
                        </button>
                      )}

                      {task.status === 'RESOLVED' && (
                        <button
                          onClick={() => {
                            setVerifyTask(task);
                            setVerificationNotes('');
                            setVerificationApproved(true);
                          }}
                          className="px-2.5 py-1 text-xs rounded bg-purple-500/20 text-purple-300 border border-purple-500/30 hover:bg-purple-500/30 font-semibold transition-colors"
                        >
                          Verify
                        </button>
                      )}

                      {task.status === 'VERIFIED' && (
                        <button
                          onClick={() => {
                            if (confirm(`Are you sure you want to permanently close remediation task ${task.taskId}?`)) {
                              closeMutation.mutate(task.id);
                            }
                          }}
                          className="px-2.5 py-1 text-xs rounded bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 hover:bg-emerald-500/30 font-semibold transition-colors"
                        >
                          Close
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create Remediation Task Modal */}
      {createModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="bg-surface-container-low border border-outline-variant/30 rounded-2xl max-w-xl w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <div className="flex items-center gap-2">
                <Wrench className="w-5 h-5 text-primary" />
                <h2 className="text-lg font-bold text-on-surface">Assign Remediation Task</h2>
              </div>
              <button onClick={() => setCreateModalOpen(false)} className="text-on-surface-variant hover:text-on-surface">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateSubmit} className="space-y-4">
              {/* Source Entity Type & Selector */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                    Source Entity Type *
                  </label>
                  <select
                    value={newTask.sourceEntityType}
                    onChange={(e) => handleSourceTypeChange(e.target.value)}
                    className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                  >
                    <option value="VULNERABILITY">Vulnerability</option>
                    <option value="RISK">Risk</option>
                    <option value="COMPLIANCE_GAP">Compliance Gap</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                    Select Existing {newTask.sourceEntityType === 'VULNERABILITY' ? 'Vulnerability' : newTask.sourceEntityType === 'RISK' ? 'Risk' : 'Compliance Gap'} *
                  </label>
                  
                  {newTask.sourceEntityType === 'VULNERABILITY' && (
                    <select
                      value={newTask.sourceEntityId}
                      onChange={(e) => handleSelectVulnerability(e.target.value)}
                      className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                      required
                    >
                      <option value="">-- Choose Vulnerability --</option>
                      {isLoadingVulns ? (
                        <option disabled>Loading vulnerabilities...</option>
                      ) : (vulnerabilitiesData?.data || []).length === 0 ? (
                        <option disabled>No vulnerabilities found</option>
                      ) : (
                        (vulnerabilitiesData?.data || []).map((v) => (
                          <option key={v.id} value={v.id}>
                            {v.id} — {v.title} ({v.severity})
                          </option>
                        ))
                      )}
                    </select>
                  )}

                  {newTask.sourceEntityType === 'RISK' && (
                    <select
                      value={newTask.sourceEntityId}
                      onChange={(e) => handleSelectRisk(e.target.value)}
                      className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                      required
                    >
                      <option value="">-- Choose Risk --</option>
                      {isLoadingRisks ? (
                        <option disabled>Loading risks...</option>
                      ) : (risksData?.data || []).length === 0 ? (
                        <option disabled>No risks found</option>
                      ) : (
                        (risksData?.data || []).map((r) => (
                          <option key={r.id} value={r.id}>
                            {r.id} — {r.title} ({r.level})
                          </option>
                        ))
                      )}
                    </select>
                  )}

                  {newTask.sourceEntityType === 'COMPLIANCE_GAP' && (
                    <select
                      value={newTask.sourceEntityId}
                      onChange={(e) => handleSelectComplianceGap(e.target.value)}
                      disabled={(complianceGapsData?.data || []).length === 0}
                      className={cn(
                        'w-full rounded-lg px-3 py-2 text-sm transition-colors',
                        (complianceGapsData?.data || []).length === 0
                          ? 'bg-surface-container-highest/50 border border-outline-variant/30 text-on-surface-variant/50 cursor-not-allowed'
                          : 'bg-surface border border-outline-variant/40 text-on-surface focus:border-primary focus:outline-none cursor-pointer'
                      )}
                      required
                    >
                      <option value="">
                        {(complianceGapsData?.data || []).length === 0
                          ? 'No compliance gaps available'
                          : '-- Choose Compliance Gap --'}
                      </option>
                      {(complianceGapsData?.data || []).map((g) => (
                        <option key={g.id} value={g.id}>
                          {g.id} — {g.title} ({g.severity})
                        </option>
                      ))}
                    </select>
                  )}
                </div>
              </div>

              {/* Compliance Gap empty state informational banner */}
              {newTask.sourceEntityType === 'COMPLIANCE_GAP' && (complianceGapsData?.data || []).length === 0 && (
                <div className="p-3 bg-surface-container-highest/40 border border-outline-variant/30 rounded-lg flex items-start gap-2.5 text-xs text-on-surface-variant">
                  <Info className="w-4 h-4 text-primary flex-shrink-0 mt-0.5" />
                  <div>
                    <p className="font-semibold text-on-surface">No Compliance Gaps Available</p>
                    <p className="mt-0.5 leading-relaxed">
                      Compliance Gap remediation integration is ready, but there are currently no persisted Compliance Gap records in the database.
                    </p>
                  </div>
                </div>
              )}

              {/* Duplicate Remediation Task Warning */}
              {activeExistingTask && (
                <div className="p-3 bg-amber-500/10 border border-amber-500/30 rounded-lg flex items-start gap-2.5 text-xs text-amber-300">
                  <AlertCircle className="w-4 h-4 text-amber-400 flex-shrink-0 mt-0.5" />
                  <div>
                    <p className="font-semibold text-amber-200">
                      Remediation task already exists for this {newTask.sourceEntityType.toLowerCase().replace('_', ' ')}.
                    </p>
                    <p className="mt-0.5 text-amber-300/90 leading-relaxed">
                      Task <span className="font-mono font-bold text-amber-200">{activeExistingTask.taskId}</span> is currently in status <span className="font-bold">{activeExistingTask.status}</span>. Duplicate active remediation tasks cannot be created until this task is closed.
                    </p>
                  </div>
                </div>
              )}

              {/* Auto-populated Read-Only Source ID & Source Name */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <div className="flex items-center justify-between mb-1">
                    <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant">
                      Source Entity ID
                    </label>
                    <span className="text-[10px] text-primary/80 font-bold uppercase tracking-wider bg-primary/10 px-1.5 py-0.5 rounded">
                      Read-only
                    </span>
                  </div>
                  <input
                    type="text"
                    value={newTask.sourceEntityId}
                    readOnly
                    placeholder="Selected via dropdown above"
                    className="w-full bg-surface-container-highest/40 border border-outline-variant/30 rounded-lg px-3 py-2 text-sm text-primary font-mono cursor-not-allowed select-none"
                  />
                </div>

                <div>
                  <div className="flex items-center justify-between mb-1">
                    <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant">
                      Source Entity Name
                    </label>
                    <span className="text-[10px] text-primary/80 font-bold uppercase tracking-wider bg-primary/10 px-1.5 py-0.5 rounded">
                      Read-only
                    </span>
                  </div>
                  <input
                    type="text"
                    value={newTask.sourceEntityName}
                    readOnly
                    placeholder="Auto-populated from source"
                    className="w-full bg-surface-container-highest/40 border border-outline-variant/30 rounded-lg px-3 py-2 text-sm text-on-surface-variant cursor-not-allowed select-none truncate"
                  />
                </div>
              </div>

              {/* Editable Task Title */}
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                  Task Title *
                </label>
                <input
                  type="text"
                  placeholder="Remediation action summary"
                  value={newTask.title}
                  onChange={(e) => setNewTask({ ...newTask, title: e.target.value })}
                  className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:border-primary focus:outline-none transition-colors"
                  required
                />
              </div>

              {/* Editable Description / Technical Guidance */}
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                  Remediation Instructions / Description
                </label>
                <textarea
                  rows={3}
                  placeholder="Provide explicit technical guidance for the issue solver..."
                  value={newTask.description}
                  onChange={(e) => setNewTask({ ...newTask, description: e.target.value })}
                  className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:border-primary focus:outline-none transition-colors"
                />
              </div>

              {/* Priority, Assignee, Due Date */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                    Priority *
                  </label>
                  <select
                    value={newTask.priority}
                    onChange={(e) => setNewTask({ ...newTask, priority: e.target.value })}
                    className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                  >
                    <option value="CRITICAL">Critical</option>
                    <option value="HIGH">High</option>
                    <option value="MEDIUM">Medium</option>
                    <option value="LOW">Low</option>
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                    Assignee (Issue Solver) *
                  </label>
                  <select
                    value={newTask.assigneeId}
                    onChange={(e) => setNewTask({ ...newTask, assigneeId: e.target.value })}
                    className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                    required
                  >
                    <option value="">Select Solver...</option>
                    {(solversData || []).map((solver: any) => (
                      <option key={solver.id} value={solver.id}>
                        {solver.name || (solver.firstName ? `${solver.firstName} ${solver.lastName}` : solver.email)} ({solver.email})
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                    Due Date
                  </label>
                  <input
                    type="date"
                    value={newTask.dueDate ? newTask.dueDate.split('T')[0] : ''}
                    onChange={(e) => setNewTask({ ...newTask, dueDate: e.target.value ? new Date(e.target.value).toISOString() : '' })}
                    className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface focus:border-primary focus:outline-none transition-colors cursor-pointer"
                  />
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex justify-end gap-3 pt-3 border-t border-outline-variant/20">
                <button
                  type="button"
                  onClick={() => setCreateModalOpen(false)}
                  className="px-4 py-2 rounded-lg text-sm text-on-surface-variant hover:bg-surface-container-highest transition-colors"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={
                    createMutation.isPending ||
                    !newTask.sourceEntityId ||
                    !newTask.title.trim() ||
                    !newTask.assigneeId ||
                    !!activeExistingTask
                  }
                  className="px-5 py-2.5 bg-primary hover:bg-primary/90 text-white rounded-lg text-sm font-bold transition-all shadow-sm disabled:opacity-40 disabled:cursor-not-allowed"
                >
                  {createMutation.isPending ? 'Assigning...' : 'Assign Task'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Verify Task Modal */}
      {verifyTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="bg-surface-container-low border border-outline-variant/30 rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <div className="flex items-center gap-2">
                <ShieldCheck className="w-5 h-5 text-purple-400" />
                <h2 className="text-lg font-bold text-on-surface">Verify Remediation Fix</h2>
              </div>
              <button onClick={() => setVerifyTask(null)} className="text-on-surface-variant hover:text-on-surface">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-3 text-sm">
              <div>
                <span className="text-xs text-on-surface-variant uppercase font-semibold">Task:</span>
                <p className="font-medium text-on-surface">{verifyTask.taskId} — {verifyTask.title}</p>
              </div>

              <div className="p-3 bg-surface-container-highest/40 rounded-lg border border-outline-variant/20">
                <span className="text-xs text-on-surface-variant uppercase font-semibold">Submitted Resolution Summary:</span>
                <p className="text-sm text-on-surface mt-1">{verifyTask.resolutionSummary || 'None provided.'}</p>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                  Verification Decision
                </label>
                <div className="flex gap-4 mt-1">
                  <label className="flex items-center gap-2 cursor-pointer text-sm">
                    <input
                      type="radio"
                      checked={verificationApproved}
                      onChange={() => setVerificationApproved(true)}
                      className="text-primary focus:ring-0"
                    />
                    <span>Approve & Verify</span>
                  </label>
                  <label className="flex items-center gap-2 cursor-pointer text-sm">
                    <input
                      type="radio"
                      checked={!verificationApproved}
                      onChange={() => setVerificationApproved(false)}
                      className="text-red-500 focus:ring-0"
                    />
                    <span>Reject (Reopen to In Progress)</span>
                  </label>
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                  Verification Notes *
                </label>
                <textarea
                  rows={3}
                  placeholder="State review findings, automated scanner results, or reasons for rejection..."
                  value={verificationNotes}
                  onChange={(e) => setVerificationNotes(e.target.value)}
                  className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:border-primary focus:outline-none transition-colors"
                  required
                />
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-3 border-t border-outline-variant/20">
              <button
                onClick={() => setVerifyTask(null)}
                className="px-4 py-2 rounded-lg text-sm text-on-surface-variant hover:bg-surface-container-highest transition-colors"
              >
                Cancel
              </button>
              <button
                onClick={() => {
                  if (!verificationNotes.trim()) {
                    alert('Please enter verification notes.');
                    return;
                  }
                  verifyMutation.mutate({
                    id: verifyTask.id,
                    approved: verificationApproved,
                    notes: verificationNotes.trim(),
                  });
                }}
                disabled={verifyMutation.isPending}
                className="px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white rounded-lg text-sm font-semibold transition-colors disabled:opacity-50"
              >
                {verifyMutation.isPending ? 'Verifying...' : 'Submit Verification'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Resolve Task Modal */}
      {resolveTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="bg-surface-container-low border border-outline-variant/30 rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <div>
                <span className="text-xs font-mono font-bold text-primary">{resolveTask.taskId}</span>
                <h2 className="text-lg font-bold text-on-surface mt-1">Submit Task Resolution</h2>
              </div>
              <button onClick={() => setResolveTask(null)} className="text-on-surface-variant hover:text-on-surface">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-4">
              <div className="p-3 bg-surface-container-highest/40 rounded-lg">
                <p className="text-xs text-on-surface-variant uppercase font-semibold">Task</p>
                <p className="text-sm font-medium text-on-surface mt-0.5">{resolveTask.title}</p>
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-on-surface-variant mb-1">
                  Resolution Summary *
                </label>
                <textarea
                  rows={4}
                  placeholder="Detail the technical fix, configuration update, patch deployed, or test results that resolved this issue..."
                  value={resolutionSummary}
                  onChange={(e) => setResolutionSummary(e.target.value)}
                  className="w-full bg-surface border border-outline-variant/40 rounded-lg px-3 py-2 text-sm text-on-surface placeholder:text-on-surface-variant/40 focus:border-primary focus:outline-none transition-colors"
                  required
                />
              </div>
            </div>

            <div className="flex justify-end gap-3 pt-3 border-t border-outline-variant/20">
              <button
                onClick={() => setResolveTask(null)}
                className="px-4 py-2 rounded-lg text-sm text-on-surface-variant hover:bg-surface-container-highest transition-colors"
              >
                Cancel
              </button>
              <button
                onClick={() => {
                  if (!resolutionSummary.trim()) {
                    alert('Please enter a resolution summary.');
                    return;
                  }
                  resolveMutation.mutate({
                    id: resolveTask.id,
                    summary: resolutionSummary.trim(),
                  });
                }}
                disabled={resolveMutation.isPending}
                className="px-4 py-2 bg-emerald-600 hover:bg-emerald-500 text-white rounded-lg text-sm font-semibold transition-colors disabled:opacity-50"
              >
                {resolveMutation.isPending ? 'Resolving...' : 'Complete & Submit Resolution'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Task Details & Audit Timeline Modal */}
      {detailsTask && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          <div className="bg-surface-container-low border border-outline-variant/30 rounded-2xl max-w-2xl w-full p-6 space-y-4 shadow-xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-outline-variant/20 pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-xs font-mono font-bold text-primary">{detailsTask.taskId}</span>
                  <StatusBadge variant={statusVariant(detailsTask.status)} label={detailsTask.status} size="sm" />
                  <StatusBadge variant={priorityVariant(detailsTask.priority)} label={detailsTask.priority} size="sm" />
                </div>
                <h2 className="text-lg font-bold text-on-surface mt-1">{detailsTask.title}</h2>
              </div>
              <button onClick={() => setDetailsTask(null)} className="text-on-surface-variant hover:text-on-surface">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-4 text-sm">
              <div className="p-3 bg-surface-container-highest/30 rounded-lg space-y-2">
                <p className="text-xs text-on-surface-variant uppercase font-semibold">Remediation Guidance</p>
                <p className="text-on-surface leading-relaxed">{detailsTask.description || 'No detailed instructions.'}</p>
              </div>

              <div className="grid grid-cols-2 gap-4 text-xs">
                <div>
                  <span className="text-on-surface-variant font-semibold">Source Domain:</span>
                  <div className="text-on-surface mt-0.5 font-medium flex items-center gap-1.5">
                    <span>{detailsTask.sourceEntityType}</span>
                    {detailsTask.sourceEntityType === 'VULNERABILITY' ? (
                      <Link
                        to={`/vulnerabilities/${detailsTask.sourceEntityId}`}
                        className="font-mono text-primary hover:underline font-bold inline-flex items-center gap-1"
                        onClick={() => setDetailsTask(null)}
                      >
                        ({detailsTask.sourceEntityId})
                        <ExternalLink size={11} />
                      </Link>
                    ) : (
                      <span className="font-mono">({detailsTask.sourceEntityId})</span>
                    )}
                  </div>
                </div>
                {detailsTask.primaryAssetId && (
                  <div>
                    <span className="text-on-surface-variant font-semibold">Affected Asset:</span>
                    <div className="text-on-surface mt-0.5 font-medium">
                      <Link
                        to={`/assets/${detailsTask.primaryAssetId}`}
                        className="font-mono text-primary hover:underline font-bold inline-flex items-center gap-1"
                        onClick={() => setDetailsTask(null)}
                      >
                        {detailsTask.primaryAssetId}
                        <ExternalLink size={11} />
                      </Link>
                    </div>
                  </div>
                )}
                <div>
                  <span className="text-on-surface-variant font-semibold">Assignee:</span>
                  <p className="text-on-surface mt-0.5 font-medium">{detailsTask.assignee?.name || detailsTask.assigneeId}</p>
                </div>
                <div>
                  <span className="text-on-surface-variant font-semibold">Assigned By:</span>
                  <p className="text-on-surface mt-0.5 font-medium">{detailsTask.assignedBy?.name || detailsTask.assignedByUserId || 'Admin'}</p>
                </div>
                <div>
                  <span className="text-on-surface-variant font-semibold">Due Date:</span>
                  <p className="text-on-surface mt-0.5 font-medium">
                    {detailsTask.dueDate ? format(new Date(detailsTask.dueDate), 'PPP') : 'No deadline'}
                  </p>
                </div>
              </div>

              {detailsTask.resolutionSummary && (
                <div className="p-3 bg-emerald-500/10 border border-emerald-500/20 rounded-lg">
                  <span className="text-xs font-semibold text-emerald-400 uppercase">Resolution Summary</span>
                  <p className="text-sm text-on-surface mt-1">{detailsTask.resolutionSummary}</p>
                  {detailsTask.resolvedAt && (
                    <span className="text-[11px] text-on-surface-variant/70 mt-1 block">
                      Resolved on: {format(new Date(detailsTask.resolvedAt), 'PPpp')}
                    </span>
                  )}
                </div>
              )}

              {detailsTask.verificationNotes && (
                <div className="p-3 bg-purple-500/10 border border-purple-500/20 rounded-lg">
                  <span className="text-xs font-semibold text-purple-400 uppercase">Verification Notes</span>
                  <p className="text-sm text-on-surface mt-1">{detailsTask.verificationNotes}</p>
                  {detailsTask.verifiedAt && (
                    <span className="text-[11px] text-on-surface-variant/70 mt-1 block">
                      Verified by {detailsTask.verifiedBy?.name || 'Verifier'} on {format(new Date(detailsTask.verifiedAt), 'PPpp')}
                    </span>
                  )}
                </div>
              )}

              {/* Audit Timeline */}
              {detailsTask.timeline && detailsTask.timeline.length > 0 && (
                <div>
                  <h3 className="text-xs font-semibold text-on-surface-variant uppercase tracking-wider mb-2">
                    Audit Timeline
                  </h3>
                  <div className="space-y-3 pl-2 border-l-2 border-outline-variant/30">
                    {detailsTask.timeline.map((event, idx) => (
                      <div key={event.id || idx} className="relative pl-3">
                        <div className="absolute -left-[17px] top-1 w-2.5 h-2.5 rounded-full bg-primary" />
                        <span className="text-xs font-bold text-on-surface">{event.action || event.title || 'Event'}</span>
                        <p className="text-xs text-on-surface-variant mt-0.5">{event.note || event.description}</p>
                        <span className="text-[10px] text-on-surface-variant/70 mt-0.5 block">
                          {format(new Date(event.timestamp), 'PPpp')} {event.actorName ? `• ${event.actorName}` : ''}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="flex justify-end gap-2 pt-3 border-t border-outline-variant/20">
              <button
                onClick={() => setDetailsTask(null)}
                className="px-4 py-2 rounded-lg text-sm text-on-surface-variant hover:bg-surface-container-highest transition-colors"
              >
                Close
              </button>

              {detailsTask.status === 'ASSIGNED' && (
                <button
                  onClick={() => startWorkMutation.mutate(detailsTask.id)}
                  disabled={startWorkMutation.isPending}
                  className="px-4 py-2 bg-blue-600 hover:bg-blue-500 text-white rounded-lg text-sm font-semibold transition-colors disabled:opacity-50"
                >
                  Start Work
                </button>
              )}

              {detailsTask.status === 'IN_PROGRESS' && (
                <button
                  onClick={() => {
                    setResolveTask(detailsTask);
                    setResolutionSummary('');
                  }}
                  className="px-4 py-2 bg-emerald-600 hover:bg-emerald-500 text-white rounded-lg text-sm font-semibold transition-colors"
                >
                  Resolve Task
                </button>
              )}

              {detailsTask.status === 'RESOLVED' && (
                <button
                  onClick={() => {
                    setVerifyTask(detailsTask);
                    setVerificationNotes('');
                    setVerificationApproved(true);
                  }}
                  className="px-4 py-2 bg-purple-600 hover:bg-purple-500 text-white rounded-lg text-sm font-semibold transition-colors"
                >
                  Verify Task
                </button>
              )}

              {detailsTask.status === 'VERIFIED' && (
                <button
                  onClick={() => {
                    if (confirm(`Are you sure you want to permanently close remediation task ${detailsTask.taskId}?`)) {
                      closeMutation.mutate(detailsTask.id);
                      setDetailsTask(null);
                    }
                  }}
                  disabled={closeMutation.isPending}
                  className="px-4 py-2 bg-emerald-600 hover:bg-emerald-500 text-white rounded-lg text-sm font-semibold transition-colors disabled:opacity-50"
                >
                  Close Task
                </button>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
