import { Link } from 'react-router-dom';
import type { ProductSummaryResponse } from '../types/api';
import { formatCurrency } from '../utils/format';
import { RatingStars } from './ui/RatingStars';
import { ProductImage } from './ProductImage';
import { Badge } from './ui/Badge';

export function ProductCard({ product }: { product: ProductSummaryResponse }) {
  const hasSale = product.salePrice !== null && product.salePrice < product.basePrice;
  const discountPercent = hasSale
    ? Math.round(((product.basePrice - product.salePrice!) / product.basePrice) * 100)
    : 0;
  const outOfStock = product.status === 'OUT_OF_STOCK';

  return (
    <Link
      to={`/products/${product.slug}`}
      className="group flex flex-col overflow-hidden rounded-lg border border-ink-100 bg-white shadow-card transition-all duration-200 hover:-translate-y-1 hover:border-brand-300 hover:shadow-card-hover"
    >
      <div className="relative aspect-square overflow-hidden bg-ink-50">
        <div className="h-full w-full transition-transform duration-500 group-hover:scale-110">
          <ProductImage src={product.primaryImage} alt={product.name} />
        </div>

        {hasSale && discountPercent > 0 && (
          <Badge tone="sale" className="absolute left-0 top-3 rounded-l-none px-2 py-1 text-xs shadow-sm">
            -{discountPercent}%
          </Badge>
        )}

        {outOfStock && (
          <span className="absolute inset-0 flex items-center justify-center bg-white/80 font-display text-lg uppercase tracking-wide text-ink-600 backdrop-blur-[1px]">
            Tạm hết hàng
          </span>
        )}

        {/* Gợi ý hành động, chỉ hiện khi rê chuột — giữ thẻ gọn khi đứng yên. */}
        <span className="pointer-events-none absolute inset-x-0 bottom-0 translate-y-full bg-ink-900/90 py-2 text-center font-display text-sm uppercase tracking-widest text-white transition-transform duration-200 group-hover:translate-y-0">
          Xem chi tiết
        </span>
      </div>

      <div className="flex flex-1 flex-col gap-1.5 p-3">
        <span className="label-xs text-brand-600">{product.brand.name}</span>

        <h3 className="line-clamp-2 font-sans text-sm font-medium leading-snug text-ink-900 transition-colors group-hover:text-brand-700">
          {product.name}
        </h3>

        <RatingStars value={product.ratingAvg} count={product.ratingCount} />

        <div className="mt-auto flex flex-wrap items-baseline gap-x-2 pt-1.5">
          <span className="font-display text-xl font-bold text-ink-900">
            {formatCurrency(hasSale ? product.salePrice! : product.basePrice)}
          </span>
          {hasSale && (
            <span className="text-xs text-ink-400 line-through">{formatCurrency(product.basePrice)}</span>
          )}
        </div>
      </div>
    </Link>
  );
}
