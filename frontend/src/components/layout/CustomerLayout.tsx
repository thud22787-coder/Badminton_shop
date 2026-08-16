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
    <div className="flex min-h-screen flex-col bg-white">
      {/* Thanh chạy trên cùng — thủ pháp quen thuộc của shop thể thao, đẩy khuyến mãi lên đầu */}
      <div className="bg-ink-900 py-1.5 text-center">
        <p className="label-xs text-ink-200">
          Miễn phí vận chuyển đơn từ 1.000.000đ · Căng vợt miễn phí khi mua vợt
        </p>
      </div>

      <header className="sticky top-0 z-20 border-b border-ink-100 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3">
          <Link to="/" className="flex shrink-0 items-baseline gap-1.5">
            <span className="text-xl leading-none">🏸</span>
            <span className="font-display text-2xl font-extrabold uppercase tracking-tight text-ink-900">
              Badminton<span className="text-brand-600">Shop</span>
            </span>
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
                <div className="absolute left-0 top-full z-30 w-64 animate-slide-up rounded-lg border border-ink-100 bg-white py-2 shadow-card-hover">
                  {categories.map((category) => (
                    <div key={category.id} className="px-1">
                      <Link
                        to={`/products?category=${category.slug}`}
                        onClick={() => setCategoryOpen(false)}
                        className="block rounded px-3 py-1.5 font-display text-base font-bold uppercase text-ink-900 hover:bg-brand-50 hover:text-brand-700"
                      >
                        {category.name}
                      </Link>
                      {category.children.map((child) => (
                        <Link
                          key={child.id}
                          to={`/products?category=${child.slug}`}
                          onClick={() => setCategoryOpen(false)}
                          className="block rounded px-3 py-1 pl-7 text-sm text-ink-400 hover:bg-ink-50 hover:text-ink-800"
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
            <Link to="/cart" className="relative rounded-md p-2 transition-colors hover:bg-ink-100" aria-label="Giỏ hàng">
              🛒
              {isAuthenticated && cart && cart.itemCount > 0 && (
                <span className="absolute -right-1 -top-1 flex h-5 w-5 items-center justify-center rounded-full bg-brand-600 text-[11px] font-bold text-white">
                  {cart.itemCount}
                </span>
              )}
            </Link>

            {isAuthenticated ? (
              <div className="relative">
                <button
                  onClick={() => setMenuOpen((v) => !v)}
                  className="rounded-md px-3 py-1.5 text-sm font-medium text-ink-700 transition-colors hover:bg-ink-100"
                >
                  {user?.fullName ?? 'Tài khoản'} ▾
                </button>
                {menuOpen && (
                  <div
                    className="absolute right-0 mt-1 w-48 animate-slide-up rounded-lg border border-ink-100 bg-white py-1 shadow-card-hover"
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
              <Link
                to="/login"
                className="rounded-md bg-brand-600 px-4 py-2 font-display text-sm font-bold uppercase tracking-wide text-white transition-colors hover:bg-brand-700"
              >
                Đăng nhập
              </Link>
            )}
          </div>
        </div>

        {/* Thanh ngành hàng cho màn hình nhỏ — menu hover phía trên không dùng được trên mobile */}
        <div className="scrollbar-thin overflow-x-auto border-t border-ink-100 md:hidden">
          <div className="flex gap-1 px-4 py-2">
            {categories?.map((category) => (
              <Link
                key={category.id}
                to={`/products?category=${category.slug}`}
                className="label-xs whitespace-nowrap rounded-md bg-ink-100 px-3 py-1.5 text-ink-700"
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

      <footer className="mt-16 bg-ink-900 bg-court-lines text-ink-200">
        <div className="mx-auto grid max-w-6xl grid-cols-2 gap-8 px-4 py-12 md:grid-cols-4">
          <div className="col-span-2 md:col-span-1">
            <p className="font-display text-2xl font-extrabold uppercase tracking-tight text-white">
              🏸 Badminton<span className="text-brand-500">Shop</span>
            </p>
            <p className="mt-3 text-sm leading-relaxed text-ink-400">
              Cửa hàng cầu lông trực tuyến: vợt, giày, quả cầu, túi và phụ kiện chính hãng.
            </p>
          </div>

          <div>
            <p className="label-xs text-white">Ngành hàng</p>
            <ul className="mt-4 flex flex-col gap-2.5 text-sm text-ink-400">
              {categories?.slice(0, 5).map((category) => (
                <li key={category.id}>
                  <Link
                    to={`/products?category=${category.slug}`}
                    className="transition-colors hover:text-brand-400"
                  >
                    {category.name}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <p className="label-xs text-white">Hỗ trợ khách hàng</p>
            <ul className="mt-4 flex flex-col gap-2.5 text-sm text-ink-400">
              <li>
                <Link to="/gioi-thieu" className="transition-colors hover:text-brand-400">
                  Giới thiệu
                </Link>
              </li>
              <li>
                <Link to="/chinh-sach" className="transition-colors hover:text-brand-400">
                  Chính sách đổi trả &amp; vận chuyển
                </Link>
              </li>
              <li>
                <Link to="/lien-he" className="transition-colors hover:text-brand-400">
                  Liên hệ
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <p className="label-xs text-white">Liên hệ</p>
            <ul className="mt-4 flex flex-col gap-2.5 text-sm text-ink-400">
              <li>
                <span className="block font-display text-xl font-bold text-white">1900 1234</span>
                8:00 – 21:00 mỗi ngày
              </li>
              <li>hotro@badmintonshop.vn</li>
            </ul>
          </div>
        </div>

        <div className="border-t border-white/10 py-5 text-center text-xs text-ink-400">
          © 2026 Badminton Shop — Dự án demo, không phải cửa hàng có thật.
        </div>
      </footer>

      {/* Trợ lý AI nổi ở mọi trang khách hàng (không hiện ở khu quản trị) */}
      <ChatWidget />
    </div>
  );
}
