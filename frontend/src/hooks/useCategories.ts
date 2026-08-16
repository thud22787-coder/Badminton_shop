import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '../api/catalog';
import type { CategoryResponse } from '../types/api';

export const CATEGORIES_QUERY_KEY = ['categories'];

export interface FlatCategory {
  id: number;
  name: string;
  slug: string;
  depth: number;
}

/** Trải cây danh mục thành danh sách phẳng, giữ thứ tự cha-trước-con để hiển thị thụt đầu dòng. */
export function flattenCategories(nodes: CategoryResponse[] = [], depth = 0): FlatCategory[] {
  return nodes.flatMap((node) => [
    { id: node.id, name: node.name, slug: node.slug, depth },
    ...flattenCategories(node.children, depth + 1),
  ]);
}

export function useCategories() {
  return useQuery({
    queryKey: CATEGORIES_QUERY_KEY,
    queryFn: catalogApi.listCategoryTree,
    // Danh mục gần như không đổi trong 1 phiên duyệt web — đỡ gọi lại ở mỗi trang dùng nó.
    staleTime: 5 * 60 * 1000,
  });
}
