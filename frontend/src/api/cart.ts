import { apiClient } from './client';
import type { AddCartItemRequest, ApiResponse, CartResponse, UpdateCartItemRequest } from '../types/api';

export const cartApi = {
  async getCart(): Promise<CartResponse> {
    const res = await apiClient.get<ApiResponse<CartResponse>>('/cart');
    return res.data.data!;
  },
  async addItem(request: AddCartItemRequest): Promise<CartResponse> {
    const res = await apiClient.post<ApiResponse<CartResponse>>('/cart/items', request);
    return res.data.data!;
  },
  async updateItem(itemId: number, request: UpdateCartItemRequest): Promise<CartResponse> {
    const res = await apiClient.put<ApiResponse<CartResponse>>(`/cart/items/${itemId}`, request);
    return res.data.data!;
  },
  async removeItem(itemId: number): Promise<CartResponse> {
    const res = await apiClient.delete<ApiResponse<CartResponse>>(`/cart/items/${itemId}`);
    return res.data.data!;
  },
  async clearCart(): Promise<void> {
    await apiClient.delete('/cart');
  },
};
