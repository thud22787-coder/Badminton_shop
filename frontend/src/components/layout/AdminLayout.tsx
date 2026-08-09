import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

const linkClass = ({ isActive }: { isActive: boolean }) =>
  `block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
    isActive ? 'bg-brand-50 text-brand-700' : 'text-gray-600 hover:bg-gray-100'
  }`;

export function AdminLayout() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <div className="flex min-h-screen bg-gray-50">
      <aside className="w-60 shrink-0 border-r border-gray-200 bg-white">
        <div className="border-b border-gray-200 px-4 py-4">
          <p className="text-base font-bold text-brand-600">🏸 Badminton Admin</p>
          <p className="mt-1 text-xs text-gray-500">
            {user?.fullName} ({user?.role})
          </p>
        </div>
        <nav className="flex flex-col gap-1 p-3">
          <NavLink to="/admin" end className={linkClass}>
            Đơn hàng
          </NavLink>
          <NavLink to="/admin/inventory" className={linkClass}>
            Tồn kho
          </NavLink>
          {isAdmin && (
            <>
              <NavLink to="/admin/products" className={linkClass}>
                Sản phẩm
              </NavLink>
              <NavLink to="/admin/users" className={linkClass}>
                Người dùng
              </NavLink>
              <NavLink to="/admin/dashboard" className={linkClass}>
                Dashboard
              </NavLink>
            </>
          )}
        </nav>
        <div className="border-t border-gray-200 p-3">
          <Link
            to="/"
            className="block rounded-lg px-3 py-2 text-sm font-medium text-gray-600 hover:bg-gray-100"
          >
            ← Về trang bán hàng
          </Link>
          <button
            className="mt-1 w-full rounded-lg px-3 py-2 text-left text-sm text-red-600 hover:bg-red-50"
            onClick={() => {
              logout();
              navigate('/');
            }}
          >
            Đăng xuất
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-x-auto p-6">
        <Outlet />
      </main>
    </div>
  );
}
