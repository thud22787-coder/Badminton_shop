import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '../../api/catalog';
import { ProductCard } from '../../components/ProductCard';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { extractErrorMessage } from '../../api/client';

export function HomePage() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['products', 'featured'],
    queryFn: () => catalogApi.searchProducts({ page: 0, size: 8, sort: 'createdAt,desc' }),
  });

  return (
    <div className="flex flex-col gap-10">
      <section className="rounded-2xl bg-gradient-to-r from-brand-600 to-brand-700 px-8 py-14 text-center text-white">
        <h1 className="text-3xl font-bold sm:text-4xl">Chọn vợt cầu lông phù hợp với bạn</h1>
        <p className="mx-auto mt-3 max-w-xl text-brand-50">
          Từ người mới bắt đầu đến vận động viên chuyên nghiệp — hàng trăm mẫu vợt chính hãng.
        </p>
        <Link
          to="/products"
          className="mt-6 inline-block rounded-lg bg-white px-6 py-2.5 text-sm font-semibold text-brand-700 hover:bg-brand-50"
        >
          Xem tất cả sản phẩm
        </Link>
      </section>

      <section>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-xl font-bold text-gray-900">Sản phẩm mới</h2>
          <Link to="/products" className="text-sm font-medium text-brand-600 hover:underline">
            Xem thêm →
          </Link>
        </div>

        {isLoading && <Spinner />}
        {error && <ErrorMessage message={extractErrorMessage(error)} />}
        {data && (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
            {data.content.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
