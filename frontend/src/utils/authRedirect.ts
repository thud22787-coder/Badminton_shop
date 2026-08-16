import type { Location } from 'react-router-dom';

/**
 * State đính kèm khi chuyển hướng sang /login hoặc /register, để sau khi xác thực xong đưa
 * khách quay lại đúng chỗ đang dở (vd: đang xem sản phẩm thì bấm "Thêm vào giỏ hàng").
 */
export interface AuthRedirectState {
  from?: { pathname: string; search?: string };
  /** Câu giải thích hiện trên trang đăng nhập, cho khách biết vì sao bị chuyển hướng. */
  reason?: string;
}

/**
 * Dựng state để truyền vào `navigate(..., { state })` / `<Navigate state={...}>`.
 *
 * CHỈ trích ra `pathname` + `search` chứ không truyền cả đối tượng location. React Router lưu
 * state qua `history.pushState`, vốn structured-clone giá trị — truyền `window.location` (đối
 * tượng DOM) sẽ ném DataCloneError và chuyển hướng thất bại im lặng.
 */
export function buildAuthRedirectState(location: Location, reason?: string): AuthRedirectState {
  return {
    from: { pathname: location.pathname, search: location.search },
    reason,
  };
}

/** Đường dẫn quay lại sau khi đăng nhập/đăng ký thành công; mặc định về trang chủ. */
export function resolveRedirectTarget(location: Location): string {
  const state = location.state as AuthRedirectState | null;
  const from = state?.from;
  if (!from?.pathname) return '/';
  return from.pathname + (from.search ?? '');
}

/** Lý do bị chuyển hướng (nếu có), để hiển thị trên trang đăng nhập/đăng ký. */
export function resolveRedirectReason(location: Location): string | undefined {
  return (location.state as AuthRedirectState | null)?.reason;
}
