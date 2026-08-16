import { apiClient } from './client';
import type { ApiResponse, UploadResponse } from '../types/api';

export const mediaApi = {
  async upload(file: File): Promise<UploadResponse> {
    const form = new FormData();
    form.append('file', file);
    // KHÔNG set Content-Type thủ công — thiếu "boundary" sẽ làm backend không parse được
    // multipart. Trình duyệt/axios tự thêm header đúng (kèm boundary) khi thấy body là FormData.
    const res = await apiClient.post<ApiResponse<UploadResponse>>('/admin/media/upload', form);
    return res.data.data!;
  },
  async remove(key: string): Promise<void> {
    await apiClient.delete('/admin/media', { params: { key } });
  },
};
