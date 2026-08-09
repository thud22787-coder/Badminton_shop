import { apiClient } from './client';
import type {
  AddressRequest,
  AddressResponse,
  ApiResponse,
  UpdateProfileRequest,
  UserProfileResponse,
} from '../types/api';

export const userApi = {
  async getProfile(): Promise<UserProfileResponse> {
    const res = await apiClient.get<ApiResponse<UserProfileResponse>>('/users/me');
    return res.data.data!;
  },
  async updateProfile(request: UpdateProfileRequest): Promise<UserProfileResponse> {
    const res = await apiClient.put<ApiResponse<UserProfileResponse>>('/users/me', request);
    return res.data.data!;
  },
  async listAddresses(): Promise<AddressResponse[]> {
    const res = await apiClient.get<ApiResponse<AddressResponse[]>>('/users/me/addresses');
    return res.data.data!;
  },
  async createAddress(request: AddressRequest): Promise<AddressResponse> {
    const res = await apiClient.post<ApiResponse<AddressResponse>>('/users/me/addresses', request);
    return res.data.data!;
  },
  async updateAddress(id: number, request: AddressRequest): Promise<AddressResponse> {
    const res = await apiClient.put<ApiResponse<AddressResponse>>(`/users/me/addresses/${id}`, request);
    return res.data.data!;
  },
  async deleteAddress(id: number): Promise<void> {
    await apiClient.delete(`/users/me/addresses/${id}`);
  },
};
