import { apiClient } from './client';
import type { ApiResponse, PageResponse, ReviewRequest, ReviewResponse } from '../types/api';

export const reviewsApi = {
  async listByProduct(slug: string, page: number, size: number): Promise<PageResponse<ReviewResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ReviewResponse>>>(`/products/${slug}/reviews`, {
      params: { page, size },
    });
    return res.data.data!;
  },
  async create(slug: string, request: ReviewRequest): Promise<ReviewResponse> {
    const res = await apiClient.post<ApiResponse<ReviewResponse>>(`/products/${slug}/reviews`, request);
    return res.data.data!;
  },
  async update(id: number, request: ReviewRequest): Promise<ReviewResponse> {
    const res = await apiClient.put<ApiResponse<ReviewResponse>>(`/reviews/${id}`, request);
    return res.data.data!;
  },
  async remove(id: number): Promise<void> {
    await apiClient.delete(`/reviews/${id}`);
  },
};
