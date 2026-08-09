import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '../../api/catalog';
import { useCategories } from '../../hooks/useCategories';
import { ProductCard } from '../../components/ProductCard';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { extractErrorMessage } from '../../api/client';
import type { ProductSummaryResponse } from '../../types/api';

/** Icon minh họa cho từng ngành hàng gốc — khớp slug trong V9/V7. */
const CATEGORY_ICON: Record<string, string> = {
  'vot-cau-long': '🏸',
  'giay-cau-long': '👟',
  'qua-cau-long': '🪶',
  'tui-balo': '🎒',
  'phu-kien': '🧰',
  'trang-phuc': '👕',
};

const SERVICE_PROMISES = [
  { icon: '✅', title: 'Hàng chính hãng', desc: 'Nhập khẩu chính ngạch, đầy đủ tem nhãn' },
  { icon: '🚚', title: 'Giao nhanh toàn quốc', desc: 'Nội thành 24h, tỉnh thành 2-4 ngày' },
  { icon: '🔄', title: 'Đổi trả 7 ngày', desc: 'Lỗi nhà sản xuất đổi mới miễn phí' },
  { icon: '🎾', title: 'Căng vợt miễn phí', desc: 'Tặng công căng khi mua vợt tại shop' },
];

export function HomePage() {
  const { data: categoryTree } = useCategories();

  const { data: newest, isLoading, error } = useQuery({
    queryKey: ['products', 'newest'],
    queryFn: () => catalogApi.searchProducts({ page: 0, size: 8, sort: 'createdAt,desc' }),
  });

  const { data: rackets } = useQuery({
    queryKey: ['products', 'home', 'vot-cau-long'],
    queryFn: () => catalogApi.searchProducts({ category: 'vot-cau-long', page: 0, size: 4 }),
  });

  const { data: accessories } = useQuery({
    queryKey: ['products', 'home', 'phu-kien'],
    queryFn: () => catalogApi.searchProducts({ category: 'phu-kien', page: 0, size: 4 }),
  });

  return (
    <div className="flex flex-col gap-12">
      {/* Hero */}
      <section className="overflow-hidden rounded-2xl bg-gradient-to-br from-brand-600 via-brand-600 to-brand-800 px-6 py-14 text-center text-white sm:px-12">
        <p className="text-sm font-medium uppercase tracking-widest text-brand-100">
          Badminton Shop
        </p>
        <h1 className="mx-auto mt-3 max-w-2xl text-3xl font-bold leading-tight sm:text-4xl">
          Tất cả cho người chơi cầu lông
        </h1>
        <p className="mx-auto mt-4 max-w-xl text-brand-50">
          Vợt, giày, quả cầu, túi vợt, cước, quấn cán và trang phục — hàng chính hãng từ Yonex,
          Victor, Li-Ning, Mizuno và nhiều thương hiệu khác.
        </p>
        <div className="mt-7 flex flex-wrap justify-center gap-3">
          <Link
            to="/products"
            className="rounded-lg bg-white px-6 py-2.5 text-sm font-semibold text-brand-700 transition-colors hover:bg-brand-50"
          >
            Mua sắm ngay
          </Link>
          <Link
            to="/products?category=vot-cau-long"
            className="rounded-lg border border-white/40 px-6 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-white/10"
          >
            Xem vợt cầu lông
          </Link>
        </div>
      </section>

      {/* Cam kết dịch vụ */}
      <section className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {SERVICE_PROMISES.map((promise) => (
          <div
            key={promise.title}
            className="flex items-start gap-3 rounded-xl border border-gray-200 bg-white p-4"
          >
            <span className="text-2xl">{promise.icon}</span>
            <div>
              <p className="text-sm font-semibold text-gray-900">{promise.title}</p>
              <p className="mt-0.5 text-xs text-gray-500">{promise.desc}</p>
            </div>
          </div>
        ))}
      </section>

      {/* Ngành hàng */}
      <section>
        <h2 className="mb-4 text-xl font-bold text-gray-900">Danh mục sản phẩm</h2>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
          {categoryTree?.map((category) => (
            <Link
              key={category.id}
              to={`/products?category=${category.slug}`}
              className="flex flex-col items-center gap-2 rounded-xl border border-gray-200 bg-white p-5 text-center transition-all hover:-translate-y-0.5 hover:border-brand-300 hover:shadow-md"
            >
              <span className="text-3xl">{CATEGORY_ICON[category.slug] ?? '🏸'}</span>
              <span className="text-sm font-medium text-gray-800">{category.name}</span>
              <span className="text-xs text-gray-400">{category.children.length} nhóm</span>
            </Link>
          ))}
        </div>
      </section>

      {/* Sản phẩm mới */}
      <ProductSection
        title="Sản phẩm mới"
        viewAllTo="/products"
        products={newest?.content}
        isLoading={isLoading}
        error={error}
      />

      {/* Vợt nổi bật */}
      <ProductSection
        title="Vợt cầu lông nổi bật"
        viewAllTo="/products?category=vot-cau-long"
        products={rackets?.content}
      />

      {/* Phụ kiện */}
      <ProductSection
        title="Phụ kiện không thể thiếu"
        viewAllTo="/products?category=phu-kien"
        products={accessories?.content}
      />

      {/* Tư vấn chọn vợt */}
      <section className="rounded-2xl border border-brand-100 bg-brand-50 px-6 py-10 text-center">
        <h2 className="text-xl font-bold text-gray-900">Chưa biết chọn vợt nào?</h2>
        <p className="mx-auto mt-2 max-w-lg text-sm text-gray-600">
          Lọc theo trình độ, lối chơi và ngân sách để tìm cây vợt hợp với bạn nhất.
        </p>
        <div className="mt-5 flex flex-wrap justify-center gap-2">
          <Link
            to="/products?category=vot-nguoi-moi"
            className="rounded-full border border-brand-300 bg-white px-4 py-2 text-sm font-medium text-brand-700 hover:bg-brand-100"
          >
            Tôi mới bắt đầu chơi
          </Link>
          <Link
            to="/products?category=vot-tan-cong"
            className="rounded-full border border-brand-300 bg-white px-4 py-2 text-sm font-medium text-brand-700 hover:bg-brand-100"
          >
            Tôi thích đập cầu
          </Link>
          <Link
            to="/products?category=vot-phong-thu"
            className="rounded-full border border-brand-300 bg-white px-4 py-2 text-sm font-medium text-brand-700 hover:bg-brand-100"
          >
            Tôi chơi phòng thủ
          </Link>
          <Link
            to="/products?category=vot-toan-dien"
            className="rounded-full border border-brand-300 bg-white px-4 py-2 text-sm font-medium text-brand-700 hover:bg-brand-100"
          >
            Tôi chơi công thủ toàn diện
          </Link>
        </div>
      </section>
    </div>
  );
}

function ProductSection({
  title,
  viewAllTo,
  products,
  isLoading,
  error,
}: {
  title: string;
  viewAllTo: string;
  products?: ProductSummaryResponse[];
  isLoading?: boolean;
  error?: unknown;
}) {
  return (
    <section>
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-bold text-gray-900">{title}</h2>
        <Link to={viewAllTo} className="text-sm font-medium text-brand-600 hover:underline">
          Xem tất cả →
        </Link>
      </div>

      {isLoading && <Spinner />}
      {error != null && <ErrorMessage message={extractErrorMessage(error)} />}

      {products && products.length > 0 && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
          {products.map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      )}
    </section>
  );
}
