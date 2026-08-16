import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { catalogApi } from '../../api/catalog';
import { cartApi } from '../../api/cart';
import { extractErrorMessage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { CART_QUERY_KEY } from '../../hooks/useCart';
import { formatCurrency } from '../../utils/format';
import { buildAuthRedirectState } from '../../utils/authRedirect';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Button } from '../../components/ui/Button';
import { RatingStars } from '../../components/ui/RatingStars';
import { ProductImage } from '../../components/ProductImage';
import { ReviewSection } from '../../components/ReviewSection';

export function ProductDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const queryClient = useQueryClient();

  const { data: product, isLoading, error } = useQuery({
    queryKey: ['product', slug],
    queryFn: () => catalogApi.getProductBySlug(slug!),
    enabled: !!slug,
  });

  const [variantId, setVariantId] = useState<number | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [activeImage, setActiveImage] = useState<string | null>(null);
  const [addError, setAddError] = useState<string | null>(null);
  const [addedMessage, setAddedMessage] = useState(false);

  useEffect(() => {
    if (product && variantId === null) {
      const inStock = product.variants.find((v) => v.stockQuantity > 0);
      setVariantId((inStock ?? product.variants[0])?.id ?? null);
    }
    if (product && activeImage === null) {
      const primary = product.images.find((i) => i.isPrimary) ?? product.images[0];
      setActiveImage(primary?.url ?? null);
    }
  }, [product, variantId, activeImage]);

  const addToCartMutation = useMutation({
    mutationFn: () => cartApi.addItem({ variantId: variantId!, quantity }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: CART_QUERY_KEY });
      setAddError(null);
      setAddedMessage(true);
      setTimeout(() => setAddedMessage(false), 2500);
    },
    onError: (err) => setAddError(extractErrorMessage(err)),
  });

  if (isLoading) return <Spinner />;
  if (error) return <ErrorMessage message={extractErrorMessage(error)} />;
  if (!product) return null;

  const selectedVariant = product.variants.find((v) => v.id === variantId);
  const hasSale = product.salePrice !== null && product.salePrice < product.basePrice;

  function handleAddToCart() {
    if (!isAuthenticated) {
      navigate('/login', {
        state: buildAuthRedirectState(location, 'Vui lòng đăng nhập để thêm sản phẩm vào giỏ hàng.'),
      });
      return;
    }
    addToCartMutation.mutate();
  }

  return (
    <div>
      <div className="grid grid-cols-1 gap-8 md:grid-cols-2">
        <div>
          <div className="aspect-square overflow-hidden rounded-lg border border-ink-100 bg-ink-50">
            <ProductImage src={activeImage} alt={product.name} />
          </div>
          {product.images.length > 1 && (
            <div className="mt-3 flex gap-2">
              {product.images.map((img) => (
                <button
                  key={img.id}
                  onClick={() => setActiveImage(img.url)}
                  className={`h-16 w-16 overflow-hidden rounded-md border-2 transition-colors ${
                    activeImage === img.url ? 'border-brand-600' : 'border-ink-100 hover:border-ink-200'
                  }`}
                >
                  <ProductImage src={img.url} alt="" />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="flex flex-col gap-4">
          <div>
            <span className="label-xs text-brand-600">{product.brand.name}</span>
            <h1 className="font-display text-3xl font-extrabold leading-tight text-ink-900 sm:text-4xl">
              {product.name}
            </h1>
            <div className="mt-1">
              <RatingStars value={product.ratingAvg} count={product.ratingCount} />
            </div>
          </div>

          <div className="flex items-baseline gap-3">
            <span className="font-display text-4xl font-extrabold text-ink-900">
              {formatCurrency(selectedVariant?.price ?? (hasSale ? product.salePrice! : product.basePrice))}
            </span>
            {hasSale && !selectedVariant && (
              <span className="text-base text-ink-400 line-through">{formatCurrency(product.basePrice)}</span>
            )}
          </div>

          {product.status === 'HIDDEN' && <ErrorMessage message="Sản phẩm này hiện không còn được bán." />}

          {product.variants.length > 0 && (
            <div>
              <p className="label-xs mb-2 text-ink-600">Chọn phân loại</p>
              <div className="flex flex-wrap gap-2">
                {product.variants.map((v) => (
                  <button
                    key={v.id}
                    disabled={v.stockQuantity === 0}
                    onClick={() => setVariantId(v.id)}
                    className={`rounded-md border px-4 py-2 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:line-through disabled:opacity-40 ${
                      variantId === v.id
                        ? 'border-brand-600 bg-brand-600 text-white'
                        : 'border-ink-200 text-ink-700 hover:border-ink-400'
                    }`}
                  >
                    {v.variantName}
                    {v.stockQuantity === 0 && ' (hết hàng)'}
                  </button>
                ))}
              </div>
            </div>
          )}

          {selectedVariant && (
            <p className="text-sm text-ink-400">
              SKU: {selectedVariant.sku} · Còn {selectedVariant.stockQuantity} sản phẩm
            </p>
          )}

          <div className="flex items-center gap-3">
            <label className="label-xs text-ink-600" htmlFor="quantity">
              Số lượng
            </label>
            <input
              id="quantity"
              type="number"
              min={1}
              max={selectedVariant?.stockQuantity ?? 1}
              value={quantity}
              onChange={(e) => {
                const q = Number(e.target.value);
                const max = selectedVariant?.stockQuantity ?? 1;
                setQuantity(Number.isNaN(q) ? 1 : Math.min(Math.max(1, q), max));
              }}
              className="field w-20"
            />
          </div>

          {addError && <ErrorMessage message={addError} />}
          {addedMessage && (
            <p className="rounded-md border border-green-200 bg-green-50 px-3 py-2 text-sm font-medium text-green-700">
              ✓ Đã thêm vào giỏ hàng!
            </p>
          )}

          <Button
            size="lg"
            className="w-full sm:w-auto"
            onClick={handleAddToCart}
            loading={addToCartMutation.isPending}
            disabled={!selectedVariant || selectedVariant.stockQuantity === 0 || product.status === 'HIDDEN'}
          >
            {selectedVariant?.stockQuantity === 0 ? 'Hết hàng' : '🛒 Thêm vào giỏ hàng'}
          </Button>

          {product.attributes.length > 0 && (
            <div className="mt-4 rounded-lg border border-ink-100 bg-white p-4 shadow-card">
              <p className="label-xs mb-3 text-ink-900">Thông số kỹ thuật</p>
              <dl className="grid grid-cols-2 gap-x-4 gap-y-1 text-sm">
                {product.attributes.map((attr) => (
                  <div key={attr.key} className="contents">
                    <dt className="text-ink-400">{attr.key}</dt>
                    <dd className="font-medium text-ink-800">{attr.value}</dd>
                  </div>
                ))}
              </dl>
            </div>
          )}

          {product.description && (
            <div className="text-sm leading-relaxed text-ink-700">
              <p className="label-xs mb-2 text-ink-900">Mô tả</p>
              <p className="whitespace-pre-line">{product.description}</p>
            </div>
          )}
        </div>
      </div>

      <ReviewSection slug={product.slug} />
    </div>
  );
}
