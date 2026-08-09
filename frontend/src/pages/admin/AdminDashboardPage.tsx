import { useQuery } from '@tanstack/react-query';
import { adminDashboardApi } from '../../api/admin';
import { extractErrorMessage } from '../../api/client';
import { formatCurrency, ORDER_STATUS_LABEL } from '../../utils/format';
import type { OrderStatus } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';

export function AdminDashboardPage() {
  const { data: summary, isLoading: summaryLoading, error: summaryError } = useQuery({
    queryKey: ['admin', 'dashboard', 'summary'],
    queryFn: () => adminDashboardApi.summary(),
  });
  const { data: topProducts, isLoading: topLoading } = useQuery({
    queryKey: ['admin', 'dashboard', 'top-products'],
    queryFn: () => adminDashboardApi.topProducts(undefined, undefined, 10),
  });

  return (
    <div className="flex flex-col gap-8">
      <h1 className="text-2xl font-bold text-gray-900">Dashboard</h1>
      <p className="-mt-6 text-sm text-gray-500">30 ngày gần nhất</p>

      {summaryError && <ErrorMessage message={extractErrorMessage(summaryError)} />}
      {summaryLoading && <Spinner />}

      {summary && (
        <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
          <StatCard label="Doanh thu" value={formatCurrency(summary.revenue)} />
          <StatCard label="Đơn đã thanh toán" value={String(summary.paidOrderCount)} />
          <StatCard label="Sản phẩm sắp hết hàng" value={String(summary.lowStockVariantCount)} accent="text-red-600" />
          <StatCard label="Đơn đang chờ" value={String(summary.orderCountByStatus.PENDING ?? 0)} accent="text-amber-600" />
        </div>
      )}

      {summary && (
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-3 font-semibold text-gray-900">Đơn hàng theo trạng thái</h2>
          <div className="flex flex-wrap gap-4">
            {(Object.entries(summary.orderCountByStatus) as [OrderStatus, number][]).map(([status, count]) => (
              <div key={status} className="text-sm">
                <span className="text-gray-500">{ORDER_STATUS_LABEL[status]}:</span>{' '}
                <span className="font-semibold text-gray-900">{count}</span>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-3 font-semibold text-gray-900">Top sản phẩm bán chạy</h2>
        {topLoading && <Spinner />}
        {topProducts && topProducts.length === 0 && <p className="text-sm text-gray-500">Chưa có dữ liệu bán hàng.</p>}
        {topProducts && topProducts.length > 0 && (
          <table className="w-full text-sm">
            <thead className="text-left text-gray-500">
              <tr>
                <th className="py-2">Sản phẩm</th>
                <th className="py-2">Số lượng bán</th>
                <th className="py-2">Doanh thu</th>
              </tr>
            </thead>
            <tbody>
              {topProducts.map((p) => (
                <tr key={p.productId} className="border-t border-gray-100">
                  <td className="py-2">{p.productName}</td>
                  <td className="py-2">{p.quantitySold}</td>
                  <td className="py-2 font-medium">{formatCurrency(p.revenue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}

function StatCard({ label, value, accent = 'text-gray-900' }: { label: string; value: string; accent?: string }) {
  return (
    <div className="rounded-xl border border-gray-200 bg-white p-4">
      <p className="text-xs text-gray-500">{label}</p>
      <p className={`mt-1 text-xl font-bold ${accent}`}>{value}</p>
    </div>
  );
}
