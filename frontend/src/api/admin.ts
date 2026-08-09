import { apiClient } from './client';
import type {
  AdjustStockRequest,
  AdminAttributesRequest,
  AdminBrandRequest,
  AdminCategoryRequest,
  AdminOrderDetailResponse,
  AdminOrderSummaryResponse,
  AdminProductImageRequest,
  AdminProductRequest,
  AdminProductSummaryResponse,
  AdminUserResponse,
  AdminVariantRequest,
  ApiResponse,
  BrandResponse,
  CategoryRef,
  DashboardSummaryResponse,
  InventoryItemResponse,
  OrderStatus,
  PageResponse,
  ProductDetailResponse,
  ProductStatus,
  TopProductResponse,
  UpdateOrderStatusRequest,
  UpdateUserRoleRequest,
  UpdateUserStatusRequest,
} from '../types/api';

export interface AdminOrderFilter {
  status?: OrderStatus;
  orderCode?: string;
  email?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export const adminOrdersApi = {
  async list(filter: AdminOrderFilter): Promise<PageResponse<AdminOrderSummaryResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<AdminOrderSummaryResponse>>>('/admin/orders', {
      params: filter,
    });
    return res.data.data!;
  },
  async getByCode(orderCode: string): Promise<AdminOrderDetailResponse> {
    const res = await apiClient.get<ApiResponse<AdminOrderDetailResponse>>(`/admin/orders/${orderCode}`);
    return res.data.data!;
  },
  async updateStatus(orderCode: string, request: UpdateOrderStatusRequest): Promise<AdminOrderDetailResponse> {
    const res = await apiClient.patch<ApiResponse<AdminOrderDetailResponse>>(
      `/admin/orders/${orderCode}/status`,
      request,
    );
    return res.data.data!;
  },
};

export const adminInventoryApi = {
  async list(q: string | undefined, lowStock: boolean, page: number, size: number): Promise<PageResponse<InventoryItemResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<InventoryItemResponse>>>('/admin/inventory', {
      params: { q, lowStock, page, size },
    });
    return res.data.data!;
  },
  async adjust(variantId: number, request: AdjustStockRequest): Promise<InventoryItemResponse> {
    const res = await apiClient.patch<ApiResponse<InventoryItemResponse>>(`/admin/inventory/${variantId}`, request);
    return res.data.data!;
  },
};

export const adminProductsApi = {
  async list(q: string | undefined, status: ProductStatus | undefined, page: number, size: number): Promise<PageResponse<AdminProductSummaryResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<AdminProductSummaryResponse>>>('/admin/products', {
      params: { q, status, page, size },
    });
    return res.data.data!;
  },
  async getById(id: number): Promise<ProductDetailResponse> {
    const res = await apiClient.get<ApiResponse<ProductDetailResponse>>(`/admin/products/${id}`);
    return res.data.data!;
  },
  async create(request: AdminProductRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.post<ApiResponse<ProductDetailResponse>>('/admin/products', request);
    return res.data.data!;
  },
  async update(id: number, request: AdminProductRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.put<ApiResponse<ProductDetailResponse>>(`/admin/products/${id}`, request);
    return res.data.data!;
  },
  async softDelete(id: number): Promise<void> {
    await apiClient.delete(`/admin/products/${id}`);
  },
  async addVariant(productId: number, request: AdminVariantRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.post<ApiResponse<ProductDetailResponse>>(`/admin/products/${productId}/variants`, request);
    return res.data.data!;
  },
  async updateVariant(productId: number, variantId: number, request: AdminVariantRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.put<ApiResponse<ProductDetailResponse>>(
      `/admin/products/${productId}/variants/${variantId}`,
      request,
    );
    return res.data.data!;
  },
  async deleteVariant(productId: number, variantId: number): Promise<ProductDetailResponse> {
    const res = await apiClient.delete<ApiResponse<ProductDetailResponse>>(
      `/admin/products/${productId}/variants/${variantId}`,
    );
    return res.data.data!;
  },
  async replaceAttributes(productId: number, request: AdminAttributesRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.put<ApiResponse<ProductDetailResponse>>(`/admin/products/${productId}/attributes`, request);
    return res.data.data!;
  },
  async addImage(productId: number, request: AdminProductImageRequest): Promise<ProductDetailResponse> {
    const res = await apiClient.post<ApiResponse<ProductDetailResponse>>(`/admin/products/${productId}/images`, request);
    return res.data.data!;
  },
  async deleteImage(productId: number, imageId: number): Promise<ProductDetailResponse> {
    const res = await apiClient.delete<ApiResponse<ProductDetailResponse>>(
      `/admin/products/${productId}/images/${imageId}`,
    );
    return res.data.data!;
  },
  async setPrimaryImage(productId: number, imageId: number): Promise<ProductDetailResponse> {
    const res = await apiClient.patch<ApiResponse<ProductDetailResponse>>(
      `/admin/products/${productId}/images/${imageId}/primary`,
    );
    return res.data.data!;
  },
};

export const adminTaxonomyApi = {
  async createBrand(request: AdminBrandRequest): Promise<BrandResponse> {
    const res = await apiClient.post<ApiResponse<BrandResponse>>('/admin/brands', request);
    return res.data.data!;
  },
  async updateBrand(id: number, request: AdminBrandRequest): Promise<BrandResponse> {
    const res = await apiClient.put<ApiResponse<BrandResponse>>(`/admin/brands/${id}`, request);
    return res.data.data!;
  },
  async deleteBrand(id: number): Promise<void> {
    await apiClient.delete(`/admin/brands/${id}`);
  },
  async createCategory(request: AdminCategoryRequest): Promise<CategoryRef> {
    const res = await apiClient.post<ApiResponse<CategoryRef>>('/admin/categories', request);
    return res.data.data!;
  },
  async updateCategory(id: number, request: AdminCategoryRequest): Promise<CategoryRef> {
    const res = await apiClient.put<ApiResponse<CategoryRef>>(`/admin/categories/${id}`, request);
    return res.data.data!;
  },
  async deleteCategory(id: number): Promise<void> {
    await apiClient.delete(`/admin/categories/${id}`);
  },
};

export const adminUsersApi = {
  async list(q: string | undefined, page: number, size: number): Promise<PageResponse<AdminUserResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<AdminUserResponse>>>('/admin/users', {
      params: { q, page, size },
    });
    return res.data.data!;
  },
  async getById(id: number): Promise<AdminUserResponse> {
    const res = await apiClient.get<ApiResponse<AdminUserResponse>>(`/admin/users/${id}`);
    return res.data.data!;
  },
  async updateRole(id: number, request: UpdateUserRoleRequest): Promise<AdminUserResponse> {
    const res = await apiClient.patch<ApiResponse<AdminUserResponse>>(`/admin/users/${id}/role`, request);
    return res.data.data!;
  },
  async updateStatus(id: number, request: UpdateUserStatusRequest): Promise<AdminUserResponse> {
    const res = await apiClient.patch<ApiResponse<AdminUserResponse>>(`/admin/users/${id}/status`, request);
    return res.data.data!;
  },
};

export const adminReviewsApi = {
  async remove(id: number): Promise<void> {
    await apiClient.delete(`/admin/reviews/${id}`);
  },
};

export const adminDashboardApi = {
  async summary(from?: string, to?: string): Promise<DashboardSummaryResponse> {
    const res = await apiClient.get<ApiResponse<DashboardSummaryResponse>>('/admin/dashboard/summary', {
      params: { from, to },
    });
    return res.data.data!;
  },
  async topProducts(from: string | undefined, to: string | undefined, limit: number): Promise<TopProductResponse[]> {
    const res = await apiClient.get<ApiResponse<TopProductResponse[]>>('/admin/dashboard/top-products', {
      params: { from, to, limit },
    });
    return res.data.data!;
  },
};
