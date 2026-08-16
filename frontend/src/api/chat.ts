import { apiClient } from './client';
import type {
  ApiResponse,
  ChatAnswerResponse,
  ChatMessageResponse,
  ChatSessionResponse,
  CreateSessionRequest,
  PageResponse,
  SendMessageRequest,
} from '../types/api';

export const chatApi = {
  async createSession(request?: CreateSessionRequest): Promise<ChatSessionResponse> {
    const res = await apiClient.post<ApiResponse<ChatSessionResponse>>('/chat/sessions', request ?? {});
    return res.data.data!;
  },
  async sendMessage(sessionId: number, request: SendMessageRequest): Promise<ChatAnswerResponse> {
    const res = await apiClient.post<ApiResponse<ChatAnswerResponse>>(
      `/chat/sessions/${sessionId}/messages`,
      request,
    );
    return res.data.data!;
  },
  async listMessages(sessionId: number, page: number, size: number): Promise<PageResponse<ChatMessageResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ChatMessageResponse>>>(
      `/chat/sessions/${sessionId}/messages`,
      { params: { page, size } },
    );
    return res.data.data!;
  },
};
