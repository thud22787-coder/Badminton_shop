import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import { useCart } from '../../hooks/useCart';
import { useCategories } from '../../hooks/useCategories';
import { ChatWidget } from '../ChatWidget';

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  `text-sm font-medium transition-colors ${isActive ? 'text-brand-600' : 'text-gray-600 hover:text-gray-900'}`;

export function CustomerLayout() {
  const { isAuthenticated, isStaffOrAdmin, user, logout } = useAuth();
  const { data: cart } = useCart();
  const { data: categories } = useCategories();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  const [categoryOpen, setCategoryOpen] = useState(false);

  return (
    <div className="flex min-h-screen flex-col bg-gray-50">
      <header className="sticky top-0 z-20 border-b border-gray-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3">
          <Link to="/" className="shrink-0 text-lg font-bold text-brand-600">
            🏸 Badminton Shop
          </Link>

          <nav className="hidden items-center gap-6 md:flex">
            <NavLink to="/" end className={navLinkClass}>
              Trang chủ
            </NavLink>

            {/* Menu ngành hàng — mở bằng hover/focus, đóng khi rời khỏi vùng */}
            <div
              className="relative"
              onMouseEnter={() => setCategoryOpen(true)}
              onMouseLeave={() => setCategoryOpen(false)}
            >
              <NavLink to="/products" className={navLinkClass}>
                Sản phẩm ▾
              </NavLink>
              {categoryOpen && categories && categories.length > 0 && (
                <div className="absolute left-0 top-full z-30 w-64 rounded-lg border border-gray-200 bg-white py-2 shadow-lg">
                  {categories.map((category) => (
                    <div key={category.id} className="px-1">
                      <Link
                        to={`/products?category=${category.slug}`}
                        onClick={() => setCategoryOpen(false)}
                        className="block rounded px-3 py-1.5 text-sm font-medium text-gray-800 hover:bg-brand-50 hover:text-brand-700"
                      >
                        {category.name}
                      </Link>
                      {category.children.map((child) => (
                        <Link
                          key={child.id}
                          to={`/products?category=${child.slug}`}
                          onClick={() => setCategoryOpen(false)}
                          className="block rounded px-3 py-1 pl-7 text-sm text-gray-500 hover:bg-gray-50 hover:text-gray-800"
                        >
                          {child.name}
                        </Link>
                      ))}
                    </div>
                  ))}
                </div>
              )}
            </div>

            {isAuthenticated && (
              <NavLink to="/orders" className={navLinkClass}>
                Đơn hàng của tôi
              </NavLink>
            )}
            {isStaffOrAdmin && (
              <NavLink to="/admin" className={navLinkClass}>
                Trang quản trị
              </NavLink>
            )}
          </nav>

          <div className="flex shrink-0 items-center gap-3">
            <Link to="/cart" className="relative rounded-lg p-2 hover:bg-gray-100" aria-label="Giỏ hàng">
              🛒
              {isAuthenticated && cart && cart.itemCount > 0 && (
                <span className="absolute -right-1 -top-1 flex h-5 w-5 items-center justify-center rounded-full bg-brand-600 text-xs text-white">
                  {cart.itemCount}
                </span>
              )}
            </Link>

            {isAuthenticated ? (
              <div className="relative">
                <button
                  onClick={() => setMenuOpen((v) => !v)}
                  className="rounded-lg px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-100"
                >
                  {user?.fullName ?? 'Tài khoản'} ▾
                </button>
                {menuOpen && (
                  <div
                    className="absolute right-0 mt-1 w-48 rounded-lg border border-gray-200 bg-white py-1 shadow-lg"
                    onMouseLeave={() => setMenuOpen(false)}
                  >
                    <Link to="/profile" className="block px-4 py-2 text-sm hover:bg-gray-50" onClick={() => setMenuOpen(false)}>
                      Hồ sơ &amp; sổ địa chỉ
                    </Link>
                    <Link to="/orders" className="block px-4 py-2 text-sm hover:bg-gray-50" onClick={() => setMenuOpen(false)}>
                      Đơn hàng của tôi
                    </Link>
                    <button
                      className="block w-full px-4 py-2 text-left text-sm text-red-600 hover:bg-red-50"
                      onClick={() => {
                        logout();
                        setMenuOpen(false);
                        navigate('/');
                      }}
                    >
                      Đăng xuất
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <Link to="/login" className="rounded-lg bg-brand-600 px-4 py-1.5 text-sm font-medium text-white hover:bg-brand-700">
                Đăng nhập
              </Link>
            )}
          </div>
        </div>

        {/* Thanh ngành hàng cho màn hình nhỏ — menu hover phía trên không dùng được trên mobile */}
        <div className="overflow-x-auto border-t border-gray-100 md:hidden">
          <div className="flex gap-1 px-4 py-2">
            {categories?.map((category) => (
              <Link
                key={category.id}
                to={`/products?category=${category.slug}`}
                className="whitespace-nowrap rounded-full bg-gray-100 px-3 py-1 text-xs font-medium text-gray-700"
              >
                {category.name}
              </Link>
            ))}
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6">
        <Outlet />
      </main>

      <footer className="border-t border-gray-200 bg-white">
        <div className="mx-auto grid max-w-6xl grid-cols-2 gap-8 px-4 py-10 md:grid-cols-4">
          <div className="col-span-2 md:col-span-1">
            <p className="text-base font-bold text-brand-600">🏸 Badminton Shop</p>
            <p className="mt-2 text-sm text-gray-500">
              Cửa hàng cầu lông trực tuyến: vợt, giày, quả cầu, túi và phụ kiện chính hãng.
            </p>
          </div>

          <div>
            <p className="text-sm font-semibold text-gray-900">Danh mục</p>
            <ul className="mt-3 flex flex-col gap-2 text-sm text-gray-500">
              {categories?.slice(0, 5).map((category) => (
                <li key={category.id}>
                  <Link to={`/products?category=${category.slug}`} className="hover:text-brand-600">
                    {category.name}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <p className="text-sm font-semibold text-gray-900">Hỗ trợ khách hàng</p>
            <ul className="mt-3 flex flex-col gap-2 text-sm text-gray-500">
              <li>
                <Link to="/gioi-thieu" className="hover:text-brand-600">
                  Giới thiệu
                </Link>
              </li>
              <li>
                <Link to="/chinh-sach" className="hover:text-brand-600">
                  Chính sách đổi trả &amp; vận chuyển
                </Link>
              </li>
              <li>
                <Link to="/lien-he" className="hover:text-brand-600">
                  Liên hệ
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <p className="text-sm font-semibold text-gray-900">Liên hệ</p>
            <ul className="mt-3 flex flex-col gap-2 text-sm text-gray-500">
              <li>Hotline: 1900 1234</li>
              <li>Email: hotro@badmintonshop.vn</li>
              <li>8:00 – 21:00, tất cả các ngày</li>
            </ul>
          </div>
        </div>

        <div className="border-t border-gray-100 py-4 text-center text-sm text-gray-400">
          © 2026 Badminton Shop — Dự án demo, không phải cửa hàng có thật.
        </div>
      </footer>

      {/* Trợ lý AI nổi ở mọi trang khách hàng (không hiện ở khu quản trị) */}
      <ChatWidget />
    </div>
  );
}
