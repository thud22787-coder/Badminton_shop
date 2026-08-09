import { useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import { catalogApi } from '../../api/catalog';
import { useCategories, flattenCategories } from '../../hooks/useCategories';
import { ProductCard } from '../../components/ProductCard';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Pagination } from '../../components/ui/Pagination';
import { extractErrorMessage } from '../../api/client';

const SORT_OPTIONS = [
  { value: '', label: 'Mới nhất' },
  { value: 'basePrice,asc', label: 'Giá thấp → cao' },
  { value: 'basePrice,desc', label: 'Giá cao → thấp' },
  { value: 'ratingAvg,desc', label: 'Đánh giá cao nhất' },
];

/** Khoảng giá dựng sẵn — nhanh hơn bắt khách tự gõ số, phủ đủ các mức của shop. */
const PRICE_RANGES = [
  { key: 'duoi-500', label: 'Dưới 500k', min: '', max: '500000' },
  { key: '500-1tr', label: '500k – 1 triệu', min: '500000', max: '1000000' },
  { key: '1-2tr', label: '1 – 2 triệu', min: '1000000', max: '2000000' },
  { key: '2-3tr', label: '2 – 3 triệu', min: '2000000', max: '3000000' },
  { key: 'tren-3tr', label: 'Trên 3 triệu', min: '3000000', max: '' },
];

export function ProductListPage() {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') ?? '';
  const brand = params.get('brand') ?? '';
  const category = params.get('category') ?? '';
  const sort = params.get('sort') ?? '';
  const priceMin = params.get('priceMin') ?? '';
  const priceMax = params.get('priceMax') ?? '';
  const page = Number(params.get('page') ?? '0');

  const { data: brands } = useQuery({ queryKey: ['brands'], queryFn: catalogApi.listBrands });
  const { data: categoryTree } = useCategories();
  const flatCategories = flattenCategories(categoryTree);

  const { data, isLoading, error } = useQuery({
    queryKey: ['products', { q, brand, category, sort, priceMin, priceMax, page }],
    queryFn: () =>
      catalogApi.searchProducts({
        q: q || undefined,
        brand: brand || undefined,
        category: category || undefined,
        sort: sort || undefined,
        priceMin: priceMin ? Number(priceMin) : undefined,
        priceMax: priceMax ? Number(priceMax) : undefined,
        page,
        size: 12,
      }),
  });

  function updateParams(changes: Record<string, string>) {
    const next = new URLSearchParams(params);
    for (const [key, value] of Object.entries(changes)) {
      if (value) next.set(key, value);
      else next.delete(key);
    }
    next.delete('page'); // đổi bộ lọc thì quay về trang đầu
    setParams(next);
  }

  const activePriceRange = PRICE_RANGES.find((r) => r.min === priceMin && r.max === priceMax);
  const categoryName = flatCategories.find((c) => c.slug === category)?.name;
  const brandName = brands?.find((b) => b.slug === brand)?.name;

  interface ActiveFilter {
    key: string;
    label: string;
    clear: Record<string, string>;
  }
  const activeFilters: ActiveFilter[] = [];
  if (q) activeFilters.push({ key: 'q', label: `Từ khóa: "${q}"`, clear: { q: '' } });
  if (categoryName) activeFilters.push({ key: 'category', label: categoryName, clear: { category: '' } });
  if (brandName) activeFilters.push({ key: 'brand', label: brandName, clear: { brand: '' } });
  if (activePriceRange) {
    activeFilters.push({
      key: 'price',
      label: activePriceRange.label,
      clear: { priceMin: '', priceMax: '' },
    });
  }

  return (
    <div className="flex flex-col gap-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">{categoryName ?? 'Tất cả sản phẩm'}</h1>
        {data && (
          <p className="mt-1 text-sm text-gray-500">
            {data.totalElements} sản phẩm
            {activePriceRange && ` · ${activePriceRange.label}`}
          </p>
        )}
      </div>

      <div className="flex flex-col gap-3 rounded-xl border border-gray-200 bg-white p-4">
        <div className="flex flex-wrap items-center gap-3">
          <input
            type="search"
            placeholder="Tìm vợt, giày, cầu, phụ kiện..."
            defaultValue={q}
            onKeyDown={(e) => {
              if (e.key === 'Enter') updateParams({ q: (e.target as HTMLInputElement).value });
            }}
            className="min-w-[200px] flex-1 rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-brand-500"
          />
          <select
            value={category}
            onChange={(e) => updateParams({ category: e.target.value })}
            className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
          >
            <option value="">Tất cả danh mục</option>
            {flatCategories.map((c) => (
              <option key={c.id} value={c.slug}>
                {'  '.repeat(c.depth)}
                {c.depth > 0 ? '└ ' : ''}
                {c.name}
              </option>
            ))}
          </select>
          <select
            value={brand}
            onChange={(e) => updateParams({ brand: e.target.value })}
            className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
          >
            <option value="">Tất cả thương hiệu</option>
            {brands?.map((b) => (
              <option key={b.id} value={b.slug}>
                {b.name}
              </option>
            ))}
          </select>
          <select
            value={sort}
            onChange={(e) => updateParams({ sort: e.target.value })}
            className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
          >
            {SORT_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </div>

        <div className="flex flex-wrap items-center gap-2 border-t border-gray-100 pt-3">
          <span className="text-sm text-gray-500">Khoảng giá:</span>
          {PRICE_RANGES.map((range) => {
            const isActive = activePriceRange?.key === range.key;
            return (
              <button
                key={range.key}
                onClick={() =>
                  updateParams(
                    isActive
                      ? { priceMin: '', priceMax: '' }
                      : { priceMin: range.min, priceMax: range.max },
                  )
                }
                className={`rounded-full border px-3 py-1 text-sm transition-colors ${
                  isActive
                    ? 'border-brand-600 bg-brand-50 text-brand-700'
                    : 'border-gray-300 text-gray-600 hover:border-gray-400'
                }`}
              >
                {range.label}
              </button>
            );
          })}
        </div>
      </div>

      {activeFilters.length > 0 && (
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-sm text-gray-500">Đang lọc:</span>
          {activeFilters.map((filter) => (
            <button
              key={filter.key}
              onClick={() => updateParams(filter.clear)}
              className="flex items-center gap-1 rounded-full bg-brand-50 px-3 py-1 text-sm text-brand-700 hover:bg-brand-100"
            >
              {filter.label}
              <span aria-hidden className="text-brand-400">
                ✕
              </span>
            </button>
          ))}
          <button
            onClick={() => setParams(new URLSearchParams())}
            className="text-sm text-gray-500 underline hover:text-gray-700"
          >
            Xóa tất cả
          </button>
        </div>
      )}

      {isLoading && <Spinner />}
      {error && <ErrorMessage message={extractErrorMessage(error)} />}

      {data && data.content.length === 0 && (
        <div className="rounded-xl border border-dashed border-gray-300 py-16 text-center">
          <p className="text-4xl">🔍</p>
          <p className="mt-3 font-medium text-gray-700">Không tìm thấy sản phẩm nào phù hợp</p>
          <p className="mt-1 text-sm text-gray-500">Thử bỏ bớt bộ lọc hoặc đổi từ khóa tìm kiếm.</p>
          {activeFilters.length > 0 && (
            <button
              onClick={() => setParams(new URLSearchParams())}
              className="mt-4 rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-700"
            >
              Xóa bộ lọc
            </button>
          )}
        </div>
      )}

      {data && data.content.length > 0 && (
        <>
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
            {data.content.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            onChange={(p) => {
              const next = new URLSearchParams(params);
              next.set('page', String(p));
              setParams(next);
              window.scrollTo({ top: 0, behavior: 'smooth' });
            }}
          />
        </>
      )}
    </div>
  );
}
