import { useQuery } from '@tanstack/react-query';
import { cartApi } from '../api/cart';
import { useAuth } from '../context/AuthContext';

export const CART_QUERY_KEY = ['cart'] as const;

/** Chỉ fetch khi đã đăng nhập — giỏ hàng backend yêu cầu 🔐 (xem API.md § 4. Cart). */
export function useCart() {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: CART_QUERY_KEY,
    queryFn: cartApi.getCart,
    enabled: isAuthenticated,
    staleTime: 10_000,
  });
}
