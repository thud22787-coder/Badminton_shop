import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ordersApi } from '../../api/orders';
import { extractErrorMessage } from '../../api/client';
import { formatCurrency, formatDateTime, ORDER_STATUS_COLOR, ORDER_STATUS_LABEL } from '../../utils/format';
import type { OrderStatus } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Badge } from '../../components/ui/Badge';
import { Pagination } from '../../components/ui/Pagination';

const STATUS_FILTERS: (OrderStatus | '')[] = ['', 'PENDING', 'PAID', 'SHIPPING', 'DELIVERED', 'COMPLETED', 'CANCELLED'];

export function OrdersPage() {
  const [status, setStatus] = useState<OrderStatus | ''>('');
  const [page, setPage] = useState(0);

  const { data, isLoading, error } = useQuery({
    queryKey: ['orders', status, page],
    queryFn: () => ordersApi.listOrders(status || undefined, page, 10),
  });

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-gray-900">Đơn hàng của tôi</h1>

      <div className="flex flex-wrap gap-2">
        {STATUS_FILTERS.map((s) => (
          <button
            key={s || 'all'}
            onClick={() => {
              setStatus(s);
              setPage(0);
            }}
            className={`rounded-full px-3 py-1.5 text-xs font-medium ${
              status === s ? 'bg-brand-600 text-white' : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
            }`}
          >
            {s ? ORDER_STATUS_LABEL[s] : 'Tất cả'}
          </button>
        ))}
      </div>

      {isLoading && <Spinner />}
      {error && <ErrorMessage message={extractErrorMessage(error)} />}

      {data && data.content.length === 0 && (
        <p className="py-10 text-center text-gray-500">Chưa có đơn hàng nào.</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="flex flex-col gap-3">
            {data.content.map((order) => (
              <Link
                key={order.id}
                to={`/orders/${order.orderCode}`}
                className="flex items-center justify-between rounded-xl border border-gray-200 bg-white p-4 hover:shadow-sm"
              >
                <div>
                  <p className="font-medium text-gray-900">{order.orderCode}</p>
                  <p className="text-sm text-gray-500">
                    {order.itemCount} sản phẩm · {formatDateTime(order.createdAt)}
                  </p>
                </div>
                <div className="flex items-center gap-4">
                  <span className="font-semibold text-gray-900">{formatCurrency(order.totalAmount)}</span>
                  <Badge className={ORDER_STATUS_COLOR[order.status]}>{ORDER_STATUS_LABEL[order.status]}</Badge>
                </div>
              </Link>
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </div>
  );
}
