import { apiClient } from '@/lib/apiClient';
import { ChatMessage } from '@/types/common.types';

export interface ChatSessionSummaryResponse {
  id: string;
  title: string;
  updatedAt: string;
}

export interface ChatSessionResponse {
  id: string;
  title: string;
  messages: ChatMessage[];
  updatedAt: string;
}

export const chatService = {
  async startSession(message: string): Promise<ChatSessionResponse> {
    const { data } = await apiClient.post<{ data: ChatSessionResponse }>('/api/v1/ai/sessions', { content: message });
    return data.data;
  },
  
  async sendMessage(sessionId: string, message: string): Promise<ChatSessionResponse> {
    const { data } = await apiClient.post<{ data: ChatSessionResponse }>(`/api/v1/ai/sessions/${sessionId}/messages`, { content: message });
    return data.data;
  },

  async getSession(sessionId: string): Promise<ChatSessionResponse> {
    const { data } = await apiClient.get<{ data: ChatSessionResponse }>(`/api/v1/ai/sessions/${sessionId}`);
    return data.data;
  },

  async listSessions(): Promise<ChatSessionSummaryResponse[]> {
    const { data } = await apiClient.get<{ data: ChatSessionSummaryResponse[] }>('/api/v1/ai/sessions?pageSize=15&sortField=lastMessageAt&sortDirection=desc');
    return data.data || [];
  },
};
