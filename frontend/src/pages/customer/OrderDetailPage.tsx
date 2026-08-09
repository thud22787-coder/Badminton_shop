import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ordersApi } from '../../api/orders';
import { extractErrorMessage } from '../../api/client';
import { formatCurrency, formatDateTime, ORDER_STATUS_COLOR, ORDER_STATUS_LABEL, PAYMENT_METHOD_LABEL } from '../../utils/format';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';

export function OrderDetailPage() {
  const { orderCode } = useParams<{ orderCode: string }>();
  const queryClient = useQueryClient();
  const [error, setError] = useState<string | null>(null);

  const { data: order, isLoading } = useQuery({
    queryKey: ['order', orderCode],
    queryFn: () => ordersApi.getByCode(orderCode!),
    enabled: !!orderCode,
  });

  const cancelMutation = useMutation({
    mutationFn: () => ordersApi.cancel(orderCode!),
    onSuccess: (updated) => {
      queryClient.setQueryData(['order', orderCode], updated);
      queryClient.invalidateQueries({ queryKey: ['orders'] });
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  if (isLoading) return <Spinner />;
  if (!order) return null;

  return (
    <div className="mx-auto max-w-2xl">
      <Link to="/orders" className="mb-4 inline-block text-sm text-brand-600 hover:underline">
        ← Đơn hàng của tôi
      </Link>

      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">{order.orderCode}</h1>
        <Badge className={ORDER_STATUS_COLOR[order.status]}>{ORDER_STATUS_LABEL[order.status]}</Badge>
      </div>
      <p className="mb-6 text-sm text-gray-500">Đặt lúc {formatDateTime(order.createdAt)}</p>

      {error && <ErrorMessage message={error} />}

      <div className="mb-4 rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-3 font-semibold text-gray-900">Sản phẩm</h2>
        <ul className="flex flex-col gap-3">
          {order.items.map((item, idx) => (
            <li key={idx} className="flex justify-between text-sm">
              <span>
                {item.productName} ({item.variantName}) × {item.quantity}
              </span>
              <span className="font-medium text-gray-900">{formatCurrency(item.lineTotal)}</span>
            </li>
          ))}
        </ul>
        <div className="mt-3 border-t border-gray-100 pt-3 text-sm">
          <div className="flex justify-between text-gray-600">
            <span>Tạm tính</span>
            <span>{formatCurrency(order.subtotalAmount)}</span>
          </div>
          <div className="flex justify-between text-gray-600">
            <span>Phí vận chuyển</span>
            <span>{formatCurrency(order.shippingFee)}</span>
          </div>
          <div className="mt-1 flex justify-between text-base font-semibold text-gray-900">
            <span>Tổng cộng</span>
            <span>{formatCurrency(order.totalAmount)}</span>
          </div>
        </div>
      </div>

      <div className="mb-4 rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-2 font-semibold text-gray-900">Địa chỉ giao hàng</h2>
        <p className="text-sm text-gray-700">
          {order.shippingAddress.recipientName} — {order.shippingAddress.phone}
          <br />
          {order.shippingAddress.street}, {order.shippingAddress.ward}, {order.shippingAddress.district},{' '}
          {order.shippingAddress.province}
        </p>
      </div>

      {order.payment && (
        <div className="mb-4 rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-2 font-semibold text-gray-900">Thanh toán</h2>
          <p className="text-sm text-gray-700">
            Phương thức: {PAYMENT_METHOD_LABEL[order.payment.method]}
            <br />
            Trạng thái: {order.payment.status}
          </p>
          {order.payment.paymentUrl && (
            <a href={order.payment.paymentUrl} className="mt-2 inline-block text-sm text-brand-600 hover:underline">
              Tiếp tục thanh toán VNPay →
            </a>
          )}
        </div>
      )}

      {order.status === 'PENDING' && (
        <Button variant="danger" loading={cancelMutation.isPending} onClick={() => cancelMutation.mutate()}>
          Hủy đơn hàng
        </Button>
      )}
    </div>
  );
}
