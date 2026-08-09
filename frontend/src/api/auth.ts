import { apiClient } from './client';
import type { ApiResponse, AuthResponse, LoginRequest, RegisterRequest } from '../types/api';

export const authApi = {
  async register(request: RegisterRequest): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/auth/register', request);
    return res.data.data!;
  },
  async login(request: LoginRequest): Promise<AuthResponse> {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/auth/login', request);
    return res.data.data!;
  },
  async logout(): Promise<void> {
    await apiClient.post('/auth/logout');
  },
};
