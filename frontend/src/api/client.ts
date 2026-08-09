import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios';
import type { ApiResponse, TokenPairResponse } from '../types/api';
import { tokenStorage } from './tokenStorage';
import { authEvents } from './authEvents';

const baseURL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1';

export const apiClient = axios.create({ baseURL });

apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

/**
 * Hàng đợi request bị 401 trong lúc đang refresh, để không bắn nhiều request refresh
 * song song khi nhiều lời gọi API cùng hết hạn token gần như đồng thời.
 */
let refreshPromise: Promise<string> | null = null;

async function refreshAccessToken(): Promise<string> {
  const refreshToken = tokenStorage.getRefreshToken();
  if (!refreshToken) {
    throw new Error('Không có refresh token');
  }
  // Gọi trực tiếp axios (không qua apiClient) để tránh đệ quy vào interceptor này.
  const response = await axios.post<ApiResponse<TokenPairResponse>>(
    `${baseURL}/auth/refresh`,
    { refreshToken },
  );
  const data = response.data.data;
  if (!data) {
    throw new Error('Refresh token thất bại');
  }
  tokenStorage.setTokens(data.accessToken, data.refreshToken);
  return data.accessToken;
}

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const isRefreshCall = originalRequest?.url?.includes('/auth/refresh');

    if (error.response?.status === 401 && originalRequest && !originalRequest._retry && !isRefreshCall) {
      originalRequest._retry = true;
      try {
        refreshPromise ??= refreshAccessToken().finally(() => {
          refreshPromise = null;
        });
        const newAccessToken = await refreshPromise;
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
        return apiClient(originalRequest);
      } catch {
        tokenStorage.clear();
        authEvents.emitSessionExpired();
        return Promise.reject(error);
      }
    }

    return Promise.reject(error);
  },
);

/** Rút message tiếng Việt từ envelope lỗi backend, có fallback khi request không tới được server. */
export function extractErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as ApiResponse<unknown> | undefined;
    if (body?.error?.message) {
      return body.error.message;
    }
    if (error.code === 'ERR_NETWORK') {
      return 'Không kết nối được tới máy chủ. Vui lòng kiểm tra kết nối mạng.';
    }
  }
  return 'Đã xảy ra lỗi không xác định. Vui lòng thử lại.';
}
