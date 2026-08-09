import { Link } from 'react-router-dom';
import type { ProductSummaryResponse } from '../types/api';
import { formatCurrency } from '../utils/format';
import { RatingStars } from './ui/RatingStars';
import { ProductImage } from './ProductImage';

export function ProductCard({ product }: { product: ProductSummaryResponse }) {
  const hasSale = product.salePrice !== null && product.salePrice < product.basePrice;
  const discountPercent = hasSale
    ? Math.round(((product.basePrice - product.salePrice!) / product.basePrice) * 100)
    : 0;

  return (
    <Link
      to={`/products/${product.slug}`}
      className="group flex flex-col overflow-hidden rounded-xl border border-gray-200 bg-white transition-all hover:-translate-y-0.5 hover:border-brand-200 hover:shadow-lg"
    >
      <div className="relative aspect-square overflow-hidden bg-gray-100">
        <div className="h-full w-full transition-transform duration-300 group-hover:scale-105">
          <ProductImage src={product.primaryImage} alt={product.name} />
        </div>
        {hasSale && discountPercent > 0 && (
          <span className="absolute left-2 top-2 rounded-md bg-red-500 px-1.5 py-0.5 text-xs font-semibold text-white shadow-sm">
            -{discountPercent}%
          </span>
        )}
        {product.status === 'OUT_OF_STOCK' && (
          <span className="absolute inset-0 flex items-center justify-center bg-white/70 text-sm font-semibold text-gray-600">
            Tạm hết hàng
          </span>
        )}
      </div>

      <div className="flex flex-1 flex-col gap-1 p-3">
        <span className="text-xs uppercase tracking-wide text-gray-400">{product.brand.name}</span>
        <h3 className="line-clamp-2 text-sm font-medium text-gray-900 group-hover:text-brand-700">
          {product.name}
        </h3>
        <RatingStars value={product.ratingAvg} count={product.ratingCount} />
        <div className="mt-auto flex flex-wrap items-baseline gap-x-2 pt-1">
          <span className="font-semibold text-brand-600">
            {formatCurrency(hasSale ? product.salePrice! : product.basePrice)}
          </span>
          {hasSale && (
            <span className="text-xs text-gray-400 line-through">{formatCurrency(product.basePrice)}</span>
          )}
        </div>
      </div>
    </Link>
  );
}
