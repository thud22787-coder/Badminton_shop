import { apiClient } from './client';
import type {
  ApiResponse,
  BrandResponse,
  CategoryResponse,
  PageResponse,
  ProductDetailResponse,
  ProductSummaryResponse,
} from '../types/api';

export interface ProductSearchParams {
  q?: string;
  brand?: string;
  category?: string;
  attr?: string;
  priceMin?: number;
  priceMax?: number;
  sort?: string;
  page?: number;
  size?: number;
}

export const catalogApi = {
  async searchProducts(params: ProductSearchParams): Promise<PageResponse<ProductSummaryResponse>> {
    const res = await apiClient.get<ApiResponse<PageResponse<ProductSummaryResponse>>>('/products', {
      params,
    });
    return res.data.data!;
  },
  async getProductBySlug(slug: string): Promise<ProductDetailResponse> {
    const res = await apiClient.get<ApiResponse<ProductDetailResponse>>(`/products/${slug}`);
    return res.data.data!;
  },
  async listBrands(): Promise<BrandResponse[]> {
    const res = await apiClient.get<ApiResponse<BrandResponse[]>>('/brands');
    return res.data.data!;
  },
  async listCategoryTree(): Promise<CategoryResponse[]> {
    const res = await apiClient.get<ApiResponse<CategoryResponse[]>>('/categories');
    return res.data.data!;
  },
};
