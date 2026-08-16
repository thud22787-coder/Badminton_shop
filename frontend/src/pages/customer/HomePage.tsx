import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '../../api/catalog';
import { useCategories } from '../../hooks/useCategories';
import { ProductCard } from '../../components/ProductCard';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { extractErrorMessage } from '../../api/client';
import type { ProductSummaryResponse } from '../../types/api';

/** Icon minh họa cho từng ngành hàng gốc — khớp slug trong V7/V9. */
const CATEGORY_ICON: Record<string, string> = {
  'vot-cau-long': '🏸',
  'giay-cau-long': '👟',
  'qua-cau-long': '🪶',
  'tui-balo': '🎒',
  'phu-kien': '🧰',
  'trang-phuc': '👕',
};

const SERVICE_PROMISES = [
  { icon: '✅', title: 'Chính hãng 100%', desc: 'Nhập khẩu chính ngạch, đủ tem nhãn' },
  { icon: '🚚', title: 'Giao nhanh toàn quốc', desc: 'Nội thành 24h · Tỉnh 2-4 ngày' },
  { icon: '🔄', title: 'Đổi trả 7 ngày', desc: 'Lỗi nhà sản xuất đổi mới miễn phí' },
  { icon: '🎾', title: 'Căng vợt miễn phí', desc: 'Tặng công căng khi mua vợt' },
];

const PLAY_STYLES = [
  { label: 'Mới bắt đầu', sub: 'Vợt nhẹ, dễ đánh', to: '/products?category=vot-nguoi-moi' },
  { label: 'Thích đập cầu', sub: 'Vợt nặng đầu', to: '/products?category=vot-tan-cong' },
  { label: 'Chơi phòng thủ', sub: 'Vợt nhẹ đầu', to: '/products?category=vot-phong-thu' },
  { label: 'Công thủ toàn diện', sub: 'Cân bằng', to: '/products?category=vot-toan-dien' },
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
    <div className="flex flex-col gap-14">
      {/* Hero tối, tương phản mạnh — đây là thứ tạo cảm giác "shop thể thao" ngay từ màn đầu */}
      <section className="relative -mx-4 overflow-hidden bg-ink-900 bg-court-lines px-6 py-16 sm:px-12 lg:py-20">
        <div
          aria-hidden
          className="absolute -right-24 -top-24 h-80 w-80 rounded-full bg-brand-600/25 blur-3xl"
        />
        <div
          aria-hidden
          className="absolute -bottom-32 -left-20 h-80 w-80 rounded-full bg-volt-500/15 blur-3xl"
        />

        <div className="relative mx-auto max-w-3xl text-center">
          <span className="label-xs inline-block -skew-x-12 bg-brand-600 px-3 py-1 text-white">
            Badminton Shop
          </span>

          <h1 className="mt-5 font-display text-5xl font-extrabold uppercase leading-[0.95] text-white sm:text-6xl lg:text-7xl">
            Tất cả cho
            <br />
            <span className="text-brand-500">người chơi cầu lông</span>
          </h1>

          <p className="mx-auto mt-5 max-w-xl text-sm leading-relaxed text-ink-200 sm:text-base">
            Vợt, giày, quả cầu, túi vợt, cước, quấn cán và trang phục — hàng chính hãng từ Yonex,
            Victor, Li-Ning, Mizuno và nhiều thương hiệu khác.
          </p>

          <div className="mt-8 flex flex-wrap justify-center gap-3">
            <Link
              to="/products"
              className="rounded-md bg-brand-600 px-7 py-3 font-display text-base font-bold uppercase tracking-wider text-white transition-all hover:bg-brand-500 active:scale-[.98]"
            >
              Mua sắm ngay
            </Link>
            <Link
              to="/products?category=vot-cau-long"
              className="rounded-md border border-white/25 px-7 py-3 font-display text-base font-bold uppercase tracking-wider text-white transition-colors hover:border-white/60 hover:bg-white/10"
            >
              Xem vợt cầu lông
            </Link>
          </div>

          <dl className="mx-auto mt-10 grid max-w-lg grid-cols-3 gap-4 border-t border-white/10 pt-6">
            {[
              { n: '40+', l: 'Sản phẩm' },
              { n: '7', l: 'Thương hiệu' },
              { n: '6', l: 'Ngành hàng' },
            ].map((stat) => (
              <div key={stat.l}>
                <dt className="font-display text-3xl font-extrabold text-volt-400">{stat.n}</dt>
                <dd className="label-xs mt-0.5 text-ink-400">{stat.l}</dd>
              </div>
            ))}
          </dl>
        </div>
      </section>

      {/* Cam kết dịch vụ */}
      <section className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {SERVICE_PROMISES.map((promise) => (
          <div
            key={promise.title}
            className="flex items-start gap-3 rounded-lg border border-ink-100 bg-white p-4 transition-colors hover:border-brand-300"
          >
            <span className="text-2xl leading-none">{promise.icon}</span>
            <div className="min-w-0">
              <p className="font-display text-base font-bold uppercase leading-tight text-ink-900">
                {promise.title}
              </p>
              <p className="mt-1 text-xs leading-snug text-ink-400">{promise.desc}</p>
            </div>
          </div>
        ))}
      </section>

      {/* Ngành hàng */}
      <section>
        <h2 className="section-title mb-6">Ngành hàng</h2>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          {categoryTree?.map((category) => (
            <Link
              key={category.id}
              to={`/products?category=${category.slug}`}
              className="group flex flex-col items-center gap-2 rounded-lg border border-ink-100 bg-white p-5 text-center transition-all hover:-translate-y-1 hover:border-brand-500 hover:shadow-card-hover"
            >
              <span className="text-3xl transition-transform group-hover:scale-110">
                {CATEGORY_ICON[category.slug] ?? '🏸'}
              </span>
              <span className="font-display text-base font-bold uppercase leading-tight text-ink-900 group-hover:text-brand-600">
                {category.name}
              </span>
              <span className="label-xs text-ink-400">{category.children.length} nhóm</span>
            </Link>
          ))}
        </div>
      </section>

      <ProductSection
        title="Sản phẩm mới"
        viewAllTo="/products"
        products={newest?.content}
        isLoading={isLoading}
        error={error}
      />

      {/* Chọn theo lối chơi — dải tối để ngắt nhịp giữa các dải sản phẩm trắng */}
      <section className="relative -mx-4 overflow-hidden bg-ink-900 bg-court-lines px-6 py-12 sm:px-12">
        <div className="relative mx-auto max-w-4xl text-center">
          <h2 className="font-display text-3xl font-extrabold uppercase text-white sm:text-4xl">
            Chưa biết chọn vợt nào?
          </h2>
          <p className="mx-auto mt-2 max-w-lg text-sm text-ink-200">
            Chọn theo lối chơi của bạn — hoặc hỏi trợ lý ở góc phải màn hình.
          </p>

          <div className="mt-7 grid grid-cols-2 gap-3 lg:grid-cols-4">
            {PLAY_STYLES.map((style) => (
              <Link
                key={style.label}
                to={style.to}
                className="group rounded-md border border-white/15 bg-white/5 p-4 text-left transition-all hover:border-brand-500 hover:bg-white/10"
              >
                <p className="font-display text-lg font-bold uppercase leading-tight text-white group-hover:text-brand-400">
                  {style.label}
                </p>
                <p className="mt-1 text-xs text-ink-400">{style.sub}</p>
              </Link>
            ))}
          </div>
        </div>
      </section>

      <ProductSection
        title="Vợt cầu lông nổi bật"
        viewAllTo="/products?category=vot-cau-long"
        products={rackets?.content}
      />

      <ProductSection
        title="Phụ kiện không thể thiếu"
        viewAllTo="/products?category=phu-kien"
        products={accessories?.content}
      />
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
      <div className="mb-6 flex items-end justify-between gap-4">
        <h2 className="section-title">{title}</h2>
        <Link
          to={viewAllTo}
          className="label-xs shrink-0 pb-2 text-brand-600 transition-colors hover:text-brand-700"
        >
          Xem tất cả →
        </Link>
      </div>

      {isLoading && <Spinner />}
      {error != null && <ErrorMessage message={extractErrorMessage(error)} />}

      {products && products.length > 0 && (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 sm:gap-4 lg:grid-cols-4">
          {products.map((product) => (
            <ProductCard key={product.id} product={product} />
          ))}
        </div>
      )}
    </section>
  );
}
