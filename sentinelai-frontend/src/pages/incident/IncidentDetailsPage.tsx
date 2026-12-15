import { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, ArrowLeft, Clock, User, Tag, Server, CheckCircle2, XCircle, FileText, Loader2, Save, Trash2 } from 'lucide-react';
import { incidentService } from '@/services/incident.service';
import { userService } from '@/services/user.service';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { ConfirmDeleteDialog } from '@/components/shared/ConfirmDeleteDialog';
import { format } from 'date-fns';

export default function IncidentDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [isAssigning, setIsAssigning] = useState(false);
  const [selectedAssignee, setSelectedAssignee] = useState<string>('');
  
  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
  const [selectedStatus, setSelectedStatus] = useState<string>('');
  const [statusNote, setStatusNote] = useState('');

  const [deleteDialog, setDeleteDialog] = useState(false);

  const { data: incident, isLoading } = useQuery({
    queryKey: ['incident', id],
    queryFn: () => incidentService.getIncidentById(id!),
    enabled: !!id,
    refetchInterval: 3000, // Lightweight polling for real-time updates
  });

  const { data: solvers } = useQuery({
    queryKey: ['users', 'ISSUE_SOLVER'],
    queryFn: () => userService.getUsers({ role: 'ISSUE_SOLVER' }),
  });

  const assignMutation = useMutation({
    mutationFn: (assigneeId: string | null) => incidentService.assignIncident(id!, assigneeId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['incident', id] });
      alert('Assignee updated successfully');
      setIsAssigning(false);
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to assign incident');
    }
  });

  const statusMutation = useMutation({
    mutationFn: (payload: { status: string; note?: string }) => incidentService.updateIncidentStatus(id!, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['incident', id] });
      alert('Status updated successfully');
      setIsUpdatingStatus(false);
      setStatusNote('');
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to update status');
    }
  });

  const deleteMutation = useMutation({
    mutationFn: () => incidentService.deleteIncident(id!),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['incidents'] });
      queryClient.invalidateQueries({ queryKey: ['incident-stats'] });
      alert('Incident deleted successfully');
      navigate('/incidents');
    },
    onError: (err: any) => {
      alert(err.response?.data?.message || 'Failed to delete incident');
      setDeleteDialog(false);
    }
  });

  const handleAssign = () => {
    assignMutation.mutate(selectedAssignee || null);
  };

  const handleStatusUpdate = () => {
    if (!selectedStatus) return;
    statusMutation.mutate({ status: selectedStatus, note: statusNote || undefined });
  };

  if (isLoading) {
    return (
      <div className="p-6 flex justify-center items-center h-64">
        <Loader2 className="animate-spin text-primary" size={32} />
      </div>
    );
  }

  if (!incident) {
    return (
      <div className="p-6 text-center text-on-surface-variant h-64 flex flex-col justify-center items-center">
        <AlertTriangle size={32} className="mb-2 text-error" />
        <p>Incident not found.</p>
        <button onClick={() => navigate('/incidents')} className="mt-4 text-primary hover:underline">Return to Incidents</button>
      </div>
    );
  }

  const getStatusOptions = (currentStatus: string) => {
    switch (currentStatus?.toLowerCase()) {
      case 'open':
        return ['open', 'in_progress'];
      case 'assigned':
        return ['assigned', 'in_progress'];
      case 'in_progress':
        return ['in_progress', 'resolved'];
      case 'resolved':
        return ['resolved', 'closed'];
      default:
        return [currentStatus];
    }
  };

  const getNextStatus = (currentStatus: string) => {
    const opts = getStatusOptions(currentStatus);
    return opts.length > 1 ? opts[1] : opts[0];
  };

  return (
    <div className="p-6 space-y-6 max-w-6xl mx-auto">
      <div className="flex items-center gap-3 text-on-surface-variant hover:text-primary cursor-pointer mb-2 w-fit transition-colors" onClick={() => navigate('/incidents')}>
        <ArrowLeft size={16} />
        <span className="text-sm font-medium">Back to Incidents</span>
      </div>
      
      <div className="flex justify-between items-start">
        <PageHeader
          title={incident.title}
          subtitle={`Incident ID: ${incident.id}`}
          icon={<AlertTriangle size={22} />}
        />
        <div className="flex gap-2">
          <StatusBadge variant={
            incident.severity === 'critical' ? 'critical' : 
            incident.severity === 'high' ? 'high' : 
            incident.severity === 'medium' ? 'medium' : 
            incident.severity === 'low' ? 'low' : 'default'
          } label={incident.severity.toUpperCase()} size="md" dot />
          
          <StatusBadge variant={
            incident.status === 'resolved' ? 'success' : 
            incident.status === 'open' ? 'warning' : 
            incident.status === 'in_progress' ? 'info' : 'default'
          } label={incident.status.replace(/_/g, ' ').toUpperCase()} size="md" />
          <button 
            onClick={() => setDeleteDialog(true)}
            className="ml-2 w-8 h-8 rounded-lg bg-surface-container hover:bg-error/10 text-on-surface-variant hover:text-error flex items-center justify-center transition-colors border border-outline-variant/30"
          >
            <Trash2 size={16} />
          </button>
        </div>
      </div>
      
      <ConfirmDeleteDialog
        isOpen={deleteDialog}
        title="Delete Incident"
        itemName={incident.title}
        description="Are you sure you want to delete this incident? This action cannot be undone."
        isDeleting={deleteMutation.isPending}
        onCancel={() => setDeleteDialog(false)}
        onConfirm={() => deleteMutation.mutate()}
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-6">
          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-6 glass-panel">
            <h3 className="text-lg font-bold text-on-surface mb-4 flex items-center gap-2"><FileText size={18}/> Description</h3>
            <div className="text-on-surface-variant text-sm whitespace-pre-wrap bg-surface-container-highest p-4 rounded-lg border border-outline-variant/20">
              {incident.description}
            </div>
          </div>

          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-6 glass-panel">
            <h3 className="text-lg font-bold text-on-surface mb-4 flex items-center gap-2"><Clock size={18}/> Timeline</h3>
            <div className="space-y-4">
              {incident.timeline?.map((event: any, i: number) => (
                <div key={i} className="flex gap-4">
                  <div className="flex flex-col items-center">
                    <div className="w-8 h-8 rounded-full bg-primary/10 text-primary flex items-center justify-center flex-shrink-0 mt-1">
                      {event.type === 'status_change' ? <AlertTriangle size={14}/> : 
                       event.type === 'assignment' ? <User size={14}/> : <FileText size={14}/>}
                    </div>
                    {i !== incident.timeline.length - 1 && <div className="w-0.5 h-full bg-outline-variant/30 mt-2"></div>}
                  </div>
                  <div className="pb-4">
                    <p className="text-sm font-semibold text-on-surface">{event.description}</p>
                    <p className="text-xs text-on-surface-variant flex items-center gap-2 mt-1">
                      <Clock size={12}/> {format(new Date(event.timestamp), 'MMM d, yyyy HH:mm:ss')} 
                      <span className="opacity-50">|</span> 
                      <User size={12}/> {event.actor?.name}
                    </p>
                  </div>
                </div>
              ))}
              {(!incident.timeline || incident.timeline.length === 0) && (
                <p className="text-sm text-on-surface-variant italic">No timeline events recorded.</p>
              )}
            </div>
          </div>
        </div>

        <div className="space-y-6">
          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 glass-panel">
            <h3 className="text-md font-bold text-on-surface mb-4">Metadata</h3>
            <div className="space-y-3 text-sm">
              <div className="flex justify-between py-2 border-b border-outline-variant/20">
                <span className="text-on-surface-variant flex items-center gap-2"><Tag size={14}/> Category</span>
                <span className="font-medium text-on-surface capitalize">{incident.category.replace(/_/g, ' ')}</span>
              </div>
              <div className="flex justify-between py-2 border-b border-outline-variant/20">
                <span className="text-on-surface-variant flex items-center gap-2"><User size={14}/> Reporter</span>
                <span className="font-medium text-on-surface">{incident.reporter ? String(incident.reporter.name) : 'System'}</span>
              </div>
              <div className="flex justify-between py-2 border-b border-outline-variant/20">
                <span className="text-on-surface-variant flex items-center gap-2"><Clock size={14}/> Created At</span>
                <span className="font-medium text-on-surface">{format(new Date(incident.createdAt), 'MMM d, yyyy HH:mm')}</span>
              </div>
              {incident.resolvedAt && (
                <div className="flex justify-between py-2 border-b border-outline-variant/20">
                  <span className="text-on-surface-variant flex items-center gap-2"><CheckCircle2 size={14}/> Resolved</span>
                  <span className="font-medium text-emerald-400">{format(new Date(incident.resolvedAt), 'MMM d, yyyy HH:mm')}</span>
                </div>
              )}
            </div>
          </div>

          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 glass-panel">
            <div className="flex justify-between items-center mb-4">
              <h3 className="text-md font-bold text-on-surface">Assignment</h3>
              {!isAssigning && (
                <button 
                  onClick={() => { setSelectedAssignee(incident.assignee?.id || ''); setIsAssigning(true); }}
                  className="text-xs text-primary hover:underline font-medium"
                >
                  Change
                </button>
              )}
            </div>
            
            {isAssigning ? (
              <div className="space-y-3">
                <select 
                  className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-3 py-2 text-sm text-on-surface focus:outline-none"
                  value={selectedAssignee}
                  onChange={e => setSelectedAssignee(e.target.value)}
                >
                  <option value="">-- Unassigned --</option>
                  {solvers?.data?.map((u: any) => (
                    <option key={u.id} value={u.id}>{u.firstName} {u.lastName} ({u.email})</option>
                  ))}
                </select>
                <div className="flex gap-2 justify-end">
                  <button onClick={() => setIsAssigning(false)} className="px-3 py-1.5 text-xs rounded border border-outline-variant/40 hover:bg-surface-container-highest">Cancel</button>
                  <button 
                    onClick={handleAssign} 
                    disabled={assignMutation.isPending}
                    className="px-3 py-1.5 text-xs rounded bg-primary hover:bg-primary/90 text-white font-bold flex items-center gap-1 transition-all disabled:opacity-50"
                  >
                    {assignMutation.isPending && <Loader2 size={12} className="animate-spin" />} Save
                  </button>
                </div>
              </div>
            ) : (
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-full bg-primary/20 flex items-center justify-center text-primary font-bold text-lg">
                  {incident.assignee ? incident.assignee.name[0] : '?'}
                </div>
                <div>
                  <p className="font-semibold text-on-surface">{incident.assignee ? String(incident.assignee.name) : 'Unassigned'}</p>
                  <p className="text-xs text-on-surface-variant">{incident.assignee ? 'Issue Solver' : 'No assignee'}</p>
                </div>
              </div>
            )}
          </div>

          <div className="bg-surface-container border border-outline-variant/20 rounded-xl p-5 glass-panel">
            <div className="flex justify-between items-center mb-4">
              <h3 className="text-md font-bold text-on-surface">Update Status</h3>
            </div>
            
            {!isUpdatingStatus ? (
              <button 
                onClick={() => { setSelectedStatus(getNextStatus(incident.status)); setIsUpdatingStatus(true); }}
                className="w-full py-2 bg-surface-container-highest hover:bg-outline-variant/20 border border-outline-variant/30 rounded-lg text-sm font-medium text-on-surface transition-colors"
              >
                Change Status
              </button>
            ) : (
              <div className="space-y-3">
                <select 
                  className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-3 py-2 text-sm text-on-surface focus:outline-none capitalize"
                  value={selectedStatus}
                  onChange={e => setSelectedStatus(e.target.value)}
                >
                  {getStatusOptions(incident.status).map(s => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
                </select>
                <textarea 
                  className="w-full bg-surface-container-highest border border-outline-variant/30 rounded-lg px-3 py-2 text-sm text-on-surface focus:outline-none min-h-[60px]"
                  placeholder="Optional note for this status change..."
                  value={statusNote}
                  onChange={e => setStatusNote(e.target.value)}
                />
                <div className="flex gap-2 justify-end">
                  <button onClick={() => { setIsUpdatingStatus(false); setStatusNote(''); }} className="px-3 py-1.5 text-xs rounded border border-outline-variant/40 hover:bg-surface-container-highest">Cancel</button>
                  <button 
                    onClick={handleStatusUpdate} 
                    disabled={statusMutation.isPending || selectedStatus === incident.status}
                    className="px-3 py-1.5 text-xs rounded bg-primary hover:bg-primary/90 text-white font-bold flex items-center gap-1 transition-all disabled:opacity-50"
                  >
                    {statusMutation.isPending && <Loader2 size={12} className="animate-spin" />} Update
                  </button>
                </div>
              </div>
            )}
          </div>

        </div>
      </div>
    </div>
  );
}
