import type { UserSummaryResponse } from '../types/api';

/**
 * Lưu token trong localStorage. Chấp nhận rủi ro XSS-đọc-token thông thường của SPA —
 * dự án chưa có CSP/sanitization riêng để đánh đổi sang cookie HttpOnly (cần backend hỗ trợ
 * set-cookie, hiện chưa có). Có thể nâng cấp sau bằng ADR riêng nếu cần.
 */
const ACCESS_TOKEN_KEY = 'badminton_access_token';
const REFRESH_TOKEN_KEY = 'badminton_refresh_token';
const USER_KEY = 'badminton_user';

export const tokenStorage = {
  getAccessToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  },
  getRefreshToken(): string | null {
    return localStorage.getItem(REFRESH_TOKEN_KEY);
  },
  setTokens(accessToken: string, refreshToken: string): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  },
  /**
   * UserProfileResponse (GET /users/me) không có field role, nên không đủ để biết quyền admin
   * sau khi tải lại trang. Lưu bản sao UserSummaryResponse (từ lúc login) làm cache hiển thị —
   * chỉ để hydrate UI ngay lập tức, không phải nguồn sự thật (mỗi request vẫn xác thực bằng JWT).
   */
  getUser(): UserSummaryResponse | null {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as UserSummaryResponse) : null;
  },
  setUser(user: UserSummaryResponse): void {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  },
  clear(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },
};
