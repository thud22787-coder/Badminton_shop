import { Link } from 'react-router-dom';
import type { ProductSummaryResponse } from '../types/api';
import { formatCurrency } from '../utils/format';
import { RatingStars } from './ui/RatingStars';

export function ProductCard({ product }: { product: ProductSummaryResponse }) {
  const hasSale = product.salePrice !== null && product.salePrice < product.basePrice;

  return (
    <Link
      to={`/products/${product.slug}`}
      className="group flex flex-col overflow-hidden rounded-xl border border-gray-200 bg-white transition-shadow hover:shadow-md"
    >
      <div className="aspect-square bg-gray-100">
        {product.primaryImage ? (
          <img
            src={product.primaryImage}
            alt={product.name}
            className="h-full w-full object-cover transition-transform group-hover:scale-105"
          />
        ) : (
          <div className="flex h-full items-center justify-center text-3xl text-gray-300">🏸</div>
        )}
      </div>
      <div className="flex flex-1 flex-col gap-1 p-3">
        <span className="text-xs text-gray-500">{product.brand.name}</span>
        <h3 className="line-clamp-2 text-sm font-medium text-gray-900">{product.name}</h3>
        <RatingStars value={product.ratingAvg} count={product.ratingCount} />
        <div className="mt-auto flex items-baseline gap-2 pt-1">
          <span className="font-semibold text-brand-600">
            {formatCurrency(hasSale ? product.salePrice! : product.basePrice)}
          </span>
          {hasSale && (
            <span className="text-xs text-gray-400 line-through">{formatCurrency(product.basePrice)}</span>
          )}
        </div>
        {product.status === 'OUT_OF_STOCK' && (
          <span className="text-xs font-medium text-red-500">Tạm hết hàng</span>
        )}
      </div>
    </Link>
  );
}
