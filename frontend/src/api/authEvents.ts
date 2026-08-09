/**
 * Kênh báo hiệu đơn giản giữa axios interceptor (không có quyền truy cập React context)
 * và AuthContext (cần biết khi nào phiên đăng nhập hết hạn thật sự, sau khi refresh thất bại).
 */
type Listener = () => void;

let listener: Listener | null = null;

export const authEvents = {
  onSessionExpired(fn: Listener): void {
    listener = fn;
  },
  emitSessionExpired(): void {
    listener?.();
  },
};
