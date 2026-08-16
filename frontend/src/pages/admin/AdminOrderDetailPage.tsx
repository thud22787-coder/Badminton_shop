import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { adminOrdersApi } from '../../api/admin';
import { extractErrorMessage } from '../../api/client';
import { formatCurrency, formatDateTime, ORDER_STATUS_COLOR, ORDER_STATUS_LABEL, PAYMENT_METHOD_LABEL } from '../../utils/format';
import type { OrderStatus } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';

/**
 * Khớp state machine trong AdminOrderService.ALLOWED_TRANSITIONS (backend) — chỉ để UI gợi ý
 * nút bấm hợp lý, KHÔNG thay thế validate phía backend (backend vẫn là nguồn sự thật).
 */
const ALLOWED_TRANSITIONS: Record<OrderStatus, OrderStatus[]> = {
  PENDING: ['PAID', 'CANCELLED'],
  PAID: ['SHIPPING', 'REFUNDED'],
  SHIPPING: ['DELIVERED'],
  DELIVERED: ['COMPLETED'],
  COMPLETED: [],
  CANCELLED: [],
  REFUNDED: [],
};

export function AdminOrderDetailPage() {
  const { orderCode } = useParams<{ orderCode: string }>();
  const queryClient = useQueryClient();
  const [error, setError] = useState<string | null>(null);

  const { data: order, isLoading } = useQuery({
    queryKey: ['admin', 'order', orderCode],
    queryFn: () => adminOrdersApi.getByCode(orderCode!),
    enabled: !!orderCode,
  });

  const statusMutation = useMutation({
    mutationFn: (status: OrderStatus) => adminOrdersApi.updateStatus(orderCode!, { status }),
    onSuccess: (updated) => {
      queryClient.setQueryData(['admin', 'order', orderCode], updated);
      queryClient.invalidateQueries({ queryKey: ['admin', 'orders'] });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  if (isLoading) return <Spinner />;
  if (!order) return null;

  const nextStatuses = ALLOWED_TRANSITIONS[order.status];

  return (
    <div className="mx-auto max-w-2xl">
      <Link to="/admin" className="mb-4 inline-block text-sm text-brand-600 hover:underline">
        ← Danh sách đơn hàng
      </Link>

      <div className="mb-2 flex items-center justify-between">
        <h1 className="text-2xl font-bold text-gray-900">{order.orderCode}</h1>
        <Badge className={ORDER_STATUS_COLOR[order.status]}>{ORDER_STATUS_LABEL[order.status]}</Badge>
      </div>
      <p className="mb-6 text-sm text-gray-500">
        {order.customerName} ({order.customerEmail}) · Đặt lúc {formatDateTime(order.createdAt)}
      </p>

      {error && <ErrorMessage message={error} />}

      {nextStatuses.length > 0 && (
        <div className="mb-4 flex flex-wrap gap-2 rounded-xl border border-gray-200 bg-white p-4">
          <span className="self-center text-sm text-gray-600">Chuyển trạng thái:</span>
          {nextStatuses.map((s) => (
            <Button
              key={s}
              variant={s === 'CANCELLED' || s === 'REFUNDED' ? 'danger' : 'secondary'}
              loading={statusMutation.isPending}
              onClick={() => statusMutation.mutate(s)}
            >
              {ORDER_STATUS_LABEL[s]}
            </Button>
          ))}
        </div>
      )}
      {order.status === 'PAID' && (
        <p className="mb-4 text-xs text-amber-600">
          ⚠️ Chuyển sang "Đã hoàn tiền" chỉ đổi trạng thái trong hệ thống — KHÔNG tự động gọi API hoàn
          tiền VNPay. Phải hoàn tiền thủ công qua cổng VNPay.
        </p>
      )}

      <div className="mb-4 rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-3 font-semibold text-gray-900">Sản phẩm</h2>
        <ul className="flex flex-col gap-3">
          {order.items.map((item, idx) => (
            <li key={idx} className="flex justify-between text-sm">
              <span>
                {item.productName} ({item.variantName}) · SKU {item.sku} × {item.quantity}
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
        {order.note && <p className="mt-2 text-sm text-gray-500">Ghi chú: {order.note}</p>}
      </div>

      <div className="rounded-xl border border-gray-200 bg-white p-5">
        <h2 className="mb-2 font-semibold text-gray-900">Lịch sử thanh toán</h2>
        {order.payments.length === 0 && <p className="text-sm text-gray-500">Chưa có giao dịch nào.</p>}
        <ul className="flex flex-col gap-2 text-sm">
          {order.payments.map((p) => (
            <li key={p.id} className="flex justify-between border-b border-gray-100 pb-2 last:border-0">
              <span>
                {PAYMENT_METHOD_LABEL[p.method]} · {p.status}
                {p.transactionId && ` · ${p.transactionId}`}
              </span>
              <span className="text-gray-500">{formatDateTime(p.createdAt)}</span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
