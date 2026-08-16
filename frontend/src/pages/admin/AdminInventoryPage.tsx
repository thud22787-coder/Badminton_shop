import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { adminInventoryApi } from '../../api/admin';
import { extractErrorMessage } from '../../api/client';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Badge } from '../../components/ui/Badge';
import { Pagination } from '../../components/ui/Pagination';

export function AdminInventoryPage() {
  const [q, setQ] = useState('');
  const [lowStock, setLowStock] = useState(false);
  const [page, setPage] = useState(0);
  const [deltaInputs, setDeltaInputs] = useState<Record<number, string>>({});
  const [error, setError] = useState<string | null>(null);
  const queryClient = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ['admin', 'inventory', q, lowStock, page],
    queryFn: () => adminInventoryApi.list(q || undefined, lowStock, page, 20),
  });

  const adjustMutation = useMutation({
    mutationFn: ({ variantId, delta }: { variantId: number; delta: number }) =>
      adminInventoryApi.adjust(variantId, { delta }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'inventory'] });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function submitDelta(variantId: number, currentStock: number) {
    const raw = deltaInputs[variantId];
    const delta = Number(raw);
    if (!raw?.trim() || Number.isNaN(delta) || !Number.isInteger(delta)) {
      setError('Số điều chỉnh phải là số nguyên (VD: +50 hoặc -3).');
      return;
    }
    if (delta === 0) {
      setError('Số điều chỉnh phải khác 0.');
      return;
    }
    if (currentStock + delta < 0) {
      setError(`Không thể trừ quá tồn kho hiện có (${currentStock}).`);
      return;
    }
    setError(null);
    adjustMutation.mutate({ variantId, delta });
    setDeltaInputs((prev) => ({ ...prev, [variantId]: '' }));
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-gray-900">Quản lý tồn kho</h1>

      <div className="flex flex-wrap items-center gap-3 rounded-xl border border-gray-200 bg-white p-4">
        <input
          placeholder="Tìm theo SKU hoặc tên sản phẩm..."
          value={q}
          onChange={(e) => {
            setQ(e.target.value);
            setPage(0);
          }}
          className="min-w-[220px] rounded-lg border border-gray-300 px-3 py-2 text-sm"
        />
        <label className="flex items-center gap-2 text-sm text-gray-700">
          <input
            type="checkbox"
            checked={lowStock}
            onChange={(e) => {
              setLowStock(e.target.checked);
              setPage(0);
            }}
          />
          Chỉ hiện sắp hết hàng
        </label>
      </div>

      {error && <ErrorMessage message={error} />}
      {isLoading && <Spinner />}

      {data && (
        <>
          <div className="overflow-x-auto rounded-xl border border-gray-200 bg-white">
            <table className="w-full text-sm">
              <thead className="border-b border-gray-200 bg-gray-50 text-left text-gray-600">
                <tr>
                  <th className="px-4 py-3">SKU</th>
                  <th className="px-4 py-3">Sản phẩm</th>
                  <th className="px-4 py-3">Tồn kho</th>
                  <th className="px-4 py-3">Điều chỉnh (+/-)</th>
                </tr>
              </thead>
              <tbody>
                {data.content.map((item) => (
                  <tr key={item.variantId} className="border-b border-gray-100 last:border-0 hover:bg-gray-50">
                    <td className="px-4 py-3 font-mono text-xs">{item.sku}</td>
                    <td className="px-4 py-3">
                      {item.productName} <span className="text-gray-500">({item.variantName})</span>
                    </td>
                    <td className="px-4 py-3">
                      <span className={item.lowStock ? 'font-semibold text-red-600' : ''}>{item.stockQuantity}</span>
                      {item.lowStock && (
                        <Badge className="ml-2 bg-red-100 text-red-700">Sắp hết</Badge>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex gap-2">
                        <input
                          type="number"
                          placeholder="VD: +50 hoặc -3"
                          value={deltaInputs[item.variantId] ?? ''}
                          onChange={(e) =>
                            setDeltaInputs((prev) => ({ ...prev, [item.variantId]: e.target.value }))
                          }
                          className="w-32 rounded-lg border border-gray-300 px-2 py-1"
                        />
                        <button
                          className="rounded-lg bg-brand-600 px-3 py-1 text-white hover:bg-brand-700"
                          onClick={() => submitDelta(item.variantId, item.stockQuantity)}
                        >
                          Áp dụng
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {data.content.length === 0 && (
                  <tr>
                    <td colSpan={4} className="px-4 py-8 text-center text-gray-500">
                      Không có biến thể nào phù hợp.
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
