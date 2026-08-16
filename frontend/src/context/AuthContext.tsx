import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { authApi } from '../api/auth';
import { authEvents } from '../api/authEvents';
import { tokenStorage } from '../api/tokenStorage';
import type { LoginRequest, RegisterRequest, UserSummaryResponse } from '../types/api';

interface AuthContextValue {
  user: UserSummaryResponse | null;
  isAuthenticated: boolean;
  isAdmin: boolean;
  isStaffOrAdmin: boolean;
  login: (request: LoginRequest) => Promise<void>;
  register: (request: RegisterRequest) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserSummaryResponse | null>(() => tokenStorage.getUser());

  useEffect(() => {
    // axios interceptor gọi hàm này khi refresh token cũng hết hạn — đăng xuất và xóa state.
    authEvents.onSessionExpired(() => {
      tokenStorage.clear();
      setUser(null);
    });
  }, []);

  async function login(request: LoginRequest) {
    const response = await authApi.login(request);
    tokenStorage.setTokens(response.accessToken, response.refreshToken);
    tokenStorage.setUser(response.user);
    setUser(response.user);
  }

  async function register(request: RegisterRequest) {
    const response = await authApi.register(request);
    tokenStorage.setTokens(response.accessToken, response.refreshToken);
    tokenStorage.setUser(response.user);
    setUser(response.user);
  }

  function logout() {
    tokenStorage.clear();
    setUser(null);
    // Không cần chờ backend — JWT stateless, /auth/logout chỉ để đối xứng API, không có
    // trạng thái server cần dọn. "Đăng xuất" ở đây là hành động client-side.
    authApi.logout().catch(() => {});
  }

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: user !== null,
      isAdmin: user?.role === 'ADMIN',
      isStaffOrAdmin: user?.role === 'ADMIN' || user?.role === 'STAFF',
      login,
      register,
      logout,
    }),
    [user],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth phải dùng bên trong AuthProvider');
  }
  return ctx;
}
