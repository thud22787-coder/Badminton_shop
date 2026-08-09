import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { userApi } from '../../api/user';
import { ordersApi } from '../../api/orders';
import { extractErrorMessage } from '../../api/client';
import { useCart, CART_QUERY_KEY } from '../../hooks/useCart';
import { formatCurrency, PAYMENT_METHOD_LABEL } from '../../utils/format';
import type { PaymentMethod } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Button } from '../../components/ui/Button';

const PAYMENT_METHODS: PaymentMethod[] = ['COD', 'VNPAY'];

export function CheckoutPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { data: cart, isLoading: cartLoading } = useCart();
  const { data: addresses, isLoading: addressLoading } = useQuery({
    queryKey: ['addresses'],
    queryFn: userApi.listAddresses,
  });

  const [addressId, setAddressId] = useState<number | null>(null);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD');
  const [note, setNote] = useState('');
  const [error, setError] = useState<string | null>(null);

  const defaultAddressId = addresses?.find((a) => a.isDefault)?.id ?? addresses?.[0]?.id ?? null;
  const selectedAddressId = addressId ?? defaultAddressId;

  const checkoutMutation = useMutation({
    mutationFn: () =>
      ordersApi.checkout({
        addressId: selectedAddressId!,
        paymentMethod,
        note: note || undefined,
      }),
    onSuccess: (order) => {
      queryClient.invalidateQueries({ queryKey: CART_QUERY_KEY });
      if (order.payment?.paymentUrl) {
        window.location.href = order.payment.paymentUrl;
        return;
      }
      navigate(`/orders/${order.orderCode}`, { replace: true });
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  if (cartLoading || addressLoading) return <Spinner />;

  if (!cart || cart.items.length === 0) {
    return (
      <div className="py-16 text-center">
        <p className="text-gray-500">Giỏ hàng trống, không có gì để thanh toán.</p>
        <Link to="/products" className="mt-4 inline-block font-medium text-brand-600 hover:underline">
          Quay lại mua sắm
        </Link>
      </div>
    );
  }

  if (!addresses || addresses.length === 0) {
    return (
      <div className="py-16 text-center">
        <p className="text-gray-500">Bạn chưa có địa chỉ giao hàng nào.</p>
        <Link to="/profile" className="mt-4 inline-block font-medium text-brand-600 hover:underline">
          Thêm địa chỉ giao hàng →
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-2xl">
      <h1 className="mb-6 text-2xl font-bold text-gray-900">Thanh toán</h1>

      {error && <ErrorMessage message={error} />}

      <div className="flex flex-col gap-6">
        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-3 font-semibold text-gray-900">Địa chỉ giao hàng</h2>
          <div className="flex flex-col gap-2">
            {addresses.map((addr) => (
              <label
                key={addr.id}
                className={`flex cursor-pointer items-start gap-3 rounded-lg border p-3 text-sm ${
                  selectedAddressId === addr.id ? 'border-brand-600 bg-brand-50' : 'border-gray-200'
                }`}
              >
                <input
                  type="radio"
                  name="address"
                  checked={selectedAddressId === addr.id}
                  onChange={() => setAddressId(addr.id)}
                  className="mt-1"
                />
                <span>
                  <span className="font-medium text-gray-900">{addr.recipientName}</span> — {addr.phone}
                  <br />
                  {addr.street}, {addr.ward}, {addr.district}, {addr.province}
                  {addr.isDefault && <span className="ml-2 text-xs text-brand-600">(Mặc định)</span>}
                </span>
              </label>
            ))}
          </div>
        </div>

        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <h2 className="mb-3 font-semibold text-gray-900">Phương thức thanh toán</h2>
          <div className="flex flex-col gap-2">
            {PAYMENT_METHODS.map((method) => (
              <label
                key={method}
                className={`flex cursor-pointer items-center gap-3 rounded-lg border p-3 text-sm ${
                  paymentMethod === method ? 'border-brand-600 bg-brand-50' : 'border-gray-200'
                }`}
              >
                <input
                  type="radio"
                  name="payment"
                  checked={paymentMethod === method}
                  onChange={() => setPaymentMethod(method)}
                />
                {PAYMENT_METHOD_LABEL[method]}
              </label>
            ))}
          </div>
        </div>

        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <label className="mb-1 block text-sm font-medium text-gray-700" htmlFor="note">
            Ghi chú (tùy chọn)
          </label>
          <textarea
            id="note"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={500}
            rows={2}
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>

        <div className="rounded-xl border border-gray-200 bg-white p-5">
          <div className="flex justify-between text-sm text-gray-600">
            <span>Tạm tính</span>
            <span>{formatCurrency(cart.subtotal)}</span>
          </div>
          <p className="mt-1 text-xs text-gray-400">Phí vận chuyển sẽ hiển thị sau khi đặt hàng.</p>
        </div>

        <Button
          loading={checkoutMutation.isPending}
          disabled={!selectedAddressId}
          onClick={() => checkoutMutation.mutate()}
        >
          Đặt hàng
        </Button>
      </div>
    </div>
  );
}
