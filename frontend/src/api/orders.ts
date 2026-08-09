import { apiClient } from './client';
import type {
  ApiResponse,
  CheckoutRequest,
  OrderDetailResponse,
  OrderStatus,
  OrderSummaryResponse,
  PageResponse,
} from '../types/api';

export const ordersApi = {
  async checkout(request: CheckoutRequest): Promise<OrderDetailResponse> {
    const res = await apiClient.post<ApiResponse<OrderDetailResponse>>('/orders', request);
    return res.data.data!;
  },
  async listOrders(status: OrderStatus | undefined, page: number, size: number): Promise<PageResponse<OrderSummaryResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<OrderSummaryResponse>>>('/orders', {
      params: { status, page, size },
    });
    return res.data.data!;
  },
  async getByCode(orderCode: string): Promise<OrderDetailResponse> {
    const res = await apiClient.get<ApiResponse<OrderDetailResponse>>(`/orders/${orderCode}`);
    return res.data.data!;
  },
  async cancel(orderCode: string): Promise<OrderDetailResponse> {
    const res = await apiClient.post<ApiResponse<OrderDetailResponse>>(`/orders/${orderCode}/cancel`);
    return res.data.data!;
  },
};
