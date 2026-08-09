import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { buildAuthRedirectState } from '../utils/authRedirect';

/** Bắt buộc đăng nhập; nhớ đường dẫn cũ để quay lại sau khi login. */
export function ProtectedRoute() {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        state={buildAuthRedirectState(location, 'Vui lòng đăng nhập để tiếp tục.')}
        replace
      />
    );
  }
  return <Outlet />;
}

/** Bắt buộc STAFF hoặc ADMIN — khớp ma trận phân quyền ADR-015 phía backend. */
export function StaffRoute() {
  const { isAuthenticated, isStaffOrAdmin } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        state={buildAuthRedirectState(location, 'Khu vực quản trị yêu cầu đăng nhập.')}
        replace
      />
    );
  }
  if (!isStaffOrAdmin) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
}

/** Bắt buộc ADMIN — dùng cho CRUD sản phẩm, quản lý user, dashboard. */
export function AdminRoute() {
  const { isAuthenticated, isAdmin } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        state={buildAuthRedirectState(location, 'Khu vực quản trị yêu cầu đăng nhập.')}
        replace
      />
    );
  }
  if (!isAdmin) {
    return <Navigate to="/admin" replace />;
  }
  return <Outlet />;
}
