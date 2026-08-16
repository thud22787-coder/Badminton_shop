import { Routes, Route, Link } from 'react-router-dom';
import { CustomerLayout } from './components/layout/CustomerLayout';
import { AdminLayout } from './components/layout/AdminLayout';
import { ProtectedRoute, StaffRoute, AdminRoute } from './components/ProtectedRoute';

import { HomePage } from './pages/customer/HomePage';
import { ProductListPage } from './pages/customer/ProductListPage';
import { ProductDetailPage } from './pages/customer/ProductDetailPage';
import { LoginPage } from './pages/customer/LoginPage';
import { RegisterPage } from './pages/customer/RegisterPage';
import { CartPage } from './pages/customer/CartPage';
import { CheckoutPage } from './pages/customer/CheckoutPage';
import { OrdersPage } from './pages/customer/OrdersPage';
import { OrderDetailPage } from './pages/customer/OrderDetailPage';
import { ProfilePage } from './pages/customer/ProfilePage';
import { AboutPage, PolicyPage, ContactPage } from './pages/customer/InfoPages';

import { AdminOrdersPage } from './pages/admin/AdminOrdersPage';
import { AdminOrderDetailPage } from './pages/admin/AdminOrderDetailPage';
import { AdminInventoryPage } from './pages/admin/AdminInventoryPage';
import { AdminProductsPage } from './pages/admin/AdminProductsPage';
import { AdminProductFormPage } from './pages/admin/AdminProductFormPage';
import { AdminTaxonomyPage } from './pages/admin/AdminTaxonomyPage';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';

function NotFoundPage() {
  return (
    <div className="py-20 text-center">
      <p className="text-4xl">🏸</p>
      <h1 className="mt-4 text-xl font-bold text-gray-900">Không tìm thấy trang</h1>
      <p className="mt-2 text-sm text-gray-500">
        Đường dẫn bạn truy cập không tồn tại hoặc đã được thay đổi.
      </p>
      <Link
        to="/products"
        className="mt-6 inline-block rounded-lg bg-brand-600 px-5 py-2 text-sm font-medium text-white hover:bg-brand-700"
      >
        Xem sản phẩm
      </Link>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      {/* Khách hàng — public + cần đăng nhập */}
      <Route element={<CustomerLayout />}>
        <Route index element={<HomePage />} />
        <Route path="products" element={<ProductListPage />} />
        <Route path="products/:slug" element={<ProductDetailPage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="cart" element={<CartPage />} />
        <Route path="gioi-thieu" element={<AboutPage />} />
        <Route path="chinh-sach" element={<PolicyPage />} />
        <Route path="lien-he" element={<ContactPage />} />

        <Route element={<ProtectedRoute />}>
          <Route path="checkout" element={<CheckoutPage />} />
          <Route path="orders" element={<OrdersPage />} />
          <Route path="orders/:orderCode" element={<OrderDetailPage />} />
          <Route path="profile" element={<ProfilePage />} />
        </Route>

        {/* 404 nằm TRONG layout để khách vẫn có header/footer mà đi tiếp, thay vì trang trắng */}
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      {/* Quản trị — 🔐 STAFF+ADMIN cho đơn hàng/tồn kho, chỉ ADMIN cho phần còn lại (ADR-015).
          StaffRoute phải bọc NGOÀI AdminLayout: nếu layout nằm ngoài guard thì khung admin
          (sidebar, menu, nút đăng xuất) vẫn render cho người chưa đăng nhập trước khi bị
          chuyển hướng — lộ cấu trúc trang quản trị. */}
      <Route path="admin" element={<StaffRoute />}>
        <Route element={<AdminLayout />}>
          <Route index element={<AdminOrdersPage />} />
          <Route path="orders/:orderCode" element={<AdminOrderDetailPage />} />
          <Route path="inventory" element={<AdminInventoryPage />} />

          <Route element={<AdminRoute />}>
            <Route path="products" element={<AdminProductsPage />} />
            <Route path="products/new" element={<AdminProductFormPage />} />
            <Route path="products/:id" element={<AdminProductFormPage />} />
            <Route path="taxonomy" element={<AdminTaxonomyPage />} />
            <Route path="users" element={<AdminUsersPage />} />
            <Route path="dashboard" element={<AdminDashboardPage />} />
          </Route>
        </Route>
      </Route>
    </Routes>
  );
}
