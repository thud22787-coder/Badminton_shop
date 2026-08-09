import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { adminProductsApi } from '../../api/admin';
import { extractErrorMessage } from '../../api/client';
import { formatCurrency, formatDateTime } from '../../utils/format';
import type { ProductStatus } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Pagination } from '../../components/ui/Pagination';

const STATUS_BADGE: Record<ProductStatus, string> = {
  ACTIVE: 'bg-green-100 text-green-800',
  HIDDEN: 'bg-gray-200 text-gray-700',
  OUT_OF_STOCK: 'bg-amber-100 text-amber-800',
};

export function AdminProductsPage() {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState<ProductStatus | ''>('');
  const [page, setPage] = useState(0);

  const { data, isLoading, error } = useQuery({
    queryKey: ['admin', 'products', q, status, page],
    queryFn: () => adminProductsApi.list(q || undefined, status || undefined, page, 20),
  });

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">Quản lý sản phẩm</h1>
        <div className="flex gap-2">
          <Link to="/admin/taxonomy">
            <Button variant="secondary">Thương hiệu &amp; danh mục</Button>
          </Link>
          <Link to="/admin/products/new">
            <Button>+ Thêm sản phẩm</Button>
          </Link>
        </div>
      </div>

      <div className="flex flex-wrap gap-3 rounded-xl border border-gray-200 bg-white p-4">
        <input
          placeholder="Tìm sản phẩm..."
          value={q}
          onChange={(e) => {
            setQ(e.target.value);
            setPage(0);
          }}
          className="min-w-[220px] rounded-lg border border-gray-300 px-3 py-2 text-sm"
        />
        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as ProductStatus | '');
            setPage(0);
          }}
          className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">Đang bán</option>
          <option value="HIDDEN">Đã ẩn</option>
          <option value="OUT_OF_STOCK">Hết hàng</option>
        </select>
      </div>

      {isLoading && <Spinner />}
      {error && <ErrorMessage message={extractErrorMessage(error)} />}

      {data && (
        <>
          <div className="overflow-x-auto rounded-xl border border-gray-200 bg-white">
            <table className="w-full text-sm">
              <thead className="border-b border-gray-200 bg-gray-50 text-left text-gray-600">
                <tr>
                  <th className="px-4 py-3">Sản phẩm</th>
                  <th className="px-4 py-3">Thương hiệu / Danh mục</th>
                  <th className="px-4 py-3">Giá</th>
                  <th className="px-4 py-3">Tồn kho</th>
                  <th className="px-4 py-3">Trạng thái</th>
                  <th className="px-4 py-3">Cập nhật</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((p) => (
                  <tr key={p.id} className="border-b border-gray-100 last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3">
                      <Link to={`/admin/products/${p.id}`} className="font-medium text-brand-600 hover:underline">
                        {p.name}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-gray-600">
                      {p.brandName} / {p.categoryName}
                    </td>
                    <td className="px-4 py-3">
                      {formatCurrency(p.salePrice ?? p.basePrice)}
                      {p.salePrice && (
                        <span className="ml-1 text-xs text-gray-400 line-through">{formatCurrency(p.basePrice)}</span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      {p.totalStock} ({p.variantCount} loại)
                    </td>
                    <td className="px-4 py-3">
                      <Badge className={STATUS_BADGE[p.status]}>{p.status}</Badge>
                    </td>
                    <td className="px-4 py-3 text-gray-500">{formatDateTime(p.updatedAt)}</td>
                  </tr>
                ))}
                {data.content.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-4 py-8 text-center text-gray-500">
                      Không có sản phẩm nào phù hợp.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}
