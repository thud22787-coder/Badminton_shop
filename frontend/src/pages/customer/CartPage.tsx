import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { cartApi } from '../../api/cart';
import { extractErrorMessage } from '../../api/client';
import { useCart, CART_QUERY_KEY } from '../../hooks/useCart';
import { useAuth } from '../../context/AuthContext';
import { buildAuthRedirectState } from '../../utils/authRedirect';
import { formatCurrency } from '../../utils/format';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Button } from '../../components/ui/Button';
import { ProductImage } from '../../components/ProductImage';
import { useState } from 'react';

export function CartPage() {
  const { data: cart, isLoading, error } = useCart();
  const { isAuthenticated } = useAuth();
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const location = useLocation();
  const [itemError, setItemError] = useState<string | null>(null);

  const updateMutation = useMutation({
    mutationFn: ({ itemId, quantity }: { itemId: number; quantity: number }) =>
      cartApi.updateItem(itemId, { quantity }),
    onSuccess: (data) => {
      queryClient.setQueryData(CART_QUERY_KEY, data);
      setItemError(null);
    },
    onError: (err) => setItemError(extractErrorMessage(err)),
  });

  const removeMutation = useMutation({
    mutationFn: (itemId: number) => cartApi.removeItem(itemId),
    onSuccess: (data) => queryClient.setQueryData(CART_QUERY_KEY, data),
  });

  // Giỏ hàng nằm ở server nên chỉ có khi đã đăng nhập. Trước đây nhánh này rơi vào `!cart`
  // và trả về null -> khách chưa đăng nhập bấm vào giỏ hàng thấy trang trắng.
  if (!isAuthenticated) {
    return (
      <div className="py-16 text-center">
        <p className="text-4xl">🛒</p>
        <p className="mt-3 font-medium text-gray-700">Đăng nhập để xem giỏ hàng</p>
        <p className="mt-1 text-sm text-gray-500">
          Giỏ hàng được lưu theo tài khoản nên bạn có thể mua tiếp trên thiết bị khác.
        </p>
        <div className="mt-6 flex justify-center gap-3">
          <Link
            to="/login"
            state={buildAuthRedirectState(location, 'Đăng nhập để xem và quản lý giỏ hàng của bạn.')}
            className="rounded-lg bg-brand-600 px-5 py-2 text-sm font-medium text-white hover:bg-brand-700"
          >
            Đăng nhập
          </Link>
          <Link
            to="/register"
            state={buildAuthRedirectState(location, 'Tạo tài khoản để bắt đầu mua sắm.')}
            className="rounded-lg border border-gray-300 px-5 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
          >
            Đăng ký
          </Link>
        </div>
      </div>
    );
  }

  if (isLoading) return <Spinner />;
  if (error) return <ErrorMessage message={extractErrorMessage(error)} />;
  if (!cart) return null;

  if (cart.items.length === 0) {
    return (
      <div className="py-16 text-center">
        <p className="text-gray-500">Giỏ hàng của bạn đang trống.</p>
        <Link to="/products" className="mt-4 inline-block font-medium text-brand-600 hover:underline">
          Tiếp tục mua sắm →
        </Link>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-gray-900">Giỏ hàng ({cart.itemCount})</h1>
      {itemError && <ErrorMessage message={itemError} />}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="flex flex-col gap-3 lg:col-span-2">
          {cart.items.map((item) => (
            <div key={item.id} className="flex gap-4 rounded-xl border border-gray-200 bg-white p-4">
              <div className="h-20 w-20 shrink-0 overflow-hidden rounded-lg bg-gray-100">
                <ProductImage src={item.image} alt={item.productName} />
              </div>
              <div className="flex flex-1 flex-col justify-between">
                <div>
                  <p className="font-medium text-gray-900">{item.productName}</p>
                  <p className="text-sm text-gray-500">{item.variantName}</p>
                  <p className="text-sm font-semibold text-brand-600">{formatCurrency(item.unitPrice)}</p>
                </div>
                <div className="flex items-center gap-3">
                  <input
                    type="number"
                    min={0}
                    max={item.stockQuantity}
                    value={item.quantity}
                    onChange={(e) => {
                      const q = Number(e.target.value);
                      if (!Number.isNaN(q) && q >= 0 && q <= item.stockQuantity) {
                        setItemError(null);
                        updateMutation.mutate({ itemId: item.id, quantity: q });
                      } else if (q > item.stockQuantity) {
                        setItemError(`Chỉ còn ${item.stockQuantity} sản phẩm trong kho.`);
                      }
                    }}
                    className="w-20 rounded-lg border border-gray-300 px-2 py-1 text-sm"
                  />
                  <button
                    className="text-sm text-red-600 hover:underline"
                    onClick={() => removeMutation.mutate(item.id)}
                  >
                    Xóa
                  </button>
                </div>
              </div>
              <div className="text-right font-semibold text-gray-900">{formatCurrency(item.lineTotal)}</div>
            </div>
          ))}
        </div>

        <div className="h-fit rounded-xl border border-gray-200 bg-white p-5">
          <div className="flex justify-between text-sm text-gray-600">
            <span>Tạm tính</span>
            <span className="font-medium text-gray-900">{formatCurrency(cart.subtotal)}</span>
          </div>
          <p className="mt-1 text-xs text-gray-400">Phí vận chuyển tính ở bước thanh toán.</p>
          <Button className="mt-4 w-full" onClick={() => navigate('/checkout')}>
            Tiến hành thanh toán
          </Button>
        </div>
      </div>
    </div>
  );
}
