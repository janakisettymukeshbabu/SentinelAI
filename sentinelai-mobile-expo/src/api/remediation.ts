import api from '../lib/api';
import { RemediationTask } from '../types';

export interface RemediationListResponse {
  data: RemediationTask[];
  page?: number;
  pageSize?: number;
  totalElements?: number;
}

export const remediationService = {
  /**
   * Fetch tasks assigned to the authenticated Issue Solver.
   * Scoped strictly on the backend by caller's identity.
   */
  getAssignedRemediationTasks: async (page = 0, pageSize = 20): Promise<RemediationTask[]> => {
    const res = await api.get('/remediation/tasks/assigned', {
      params: { page, pageSize },
    });
    if (res.data && res.data.data) {
      return res.data.data;
    }
    return [];
  },

  /**
   * Fetch single remediation task by ID.
   */
  getRemediationTask: async (id: string): Promise<RemediationTask> => {
    const res = await api.get(`/remediation/tasks/${id}`);
    return res.data.data;
  },

  /**
   * Start work (ASSIGNED -> IN_PROGRESS).
   */
  startWork: async (id: string, note?: string): Promise<RemediationTask> => {
    const res = await api.patch(`/remediation/tasks/${id}/status`, {
      status: 'IN_PROGRESS',
      note: note || 'Started remediation work',
    });
    return res.data.data;
  },

  /**
   * Resolve task (IN_PROGRESS -> RESOLVED).
   */
  resolveTask: async (id: string, resolutionSummary: string): Promise<RemediationTask> => {
    const res = await api.patch(`/remediation/tasks/${id}/resolve`, {
      resolutionSummary,
    });
    return res.data.data;
  },

  /**
   * Verify task (RESOLVED -> VERIFIED).
   */
  verifyTask: async (id: string, approved: boolean, verificationNotes?: string): Promise<RemediationTask> => {
    const res = await api.patch(`/remediation/tasks/${id}/verify`, {
      approved,
      verificationNotes,
    });
    return res.data.data;
  },

  /**
   * Close task (VERIFIED -> CLOSED).
   */
  closeTask: async (id: string): Promise<RemediationTask> => {
    const res = await api.patch(`/remediation/tasks/${id}/close`);
    return res.data.data;
  },
};

export default remediationService;
