import api from '../lib/api';
import { CreateIocInvestigationPayload, IocInvestigation } from '../types';

export const iocService = {
  /**
   * Submit and run an IOC investigation for an incident.
   */
  createInvestigation: async (payload: CreateIocInvestigationPayload): Promise<IocInvestigation> => {
    const res = await api.post('/ioc/investigations', payload);
    if (res.data && res.data.data) {
      return res.data.data;
    }
    return res.data;
  },

  /**
   * Fetch an IOC investigation by its ID.
   */
  getInvestigation: async (id: string): Promise<IocInvestigation> => {
    const res = await api.get(`/ioc/investigations/${id}`);
    if (res.data && res.data.data) {
      return res.data.data;
    }
    return res.data;
  },

  /**
   * Fetch all historical IOC investigations for a specific incident.
   */
  getIncidentInvestigations: async (incidentId: string): Promise<IocInvestigation[]> => {
    const res = await api.get(`/ioc/investigations/incident/${incidentId}`);
    if (res.data && res.data.data) {
      return res.data.data;
    }
    return [];
  },
};

export default iocService;
