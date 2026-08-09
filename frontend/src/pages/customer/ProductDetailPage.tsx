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
          <div className="aspect-square overflow-hidden rounded-xl bg-gray-100">
            <ProductImage src={activeImage} alt={product.name} />
          </div>
          {product.images.length > 1 && (
            <div className="mt-3 flex gap-2">
              {product.images.map((img) => (
                <button
                  key={img.id}
                  onClick={() => setActiveImage(img.url)}
                  className={`h-16 w-16 overflow-hidden rounded-lg border-2 ${
                    activeImage === img.url ? 'border-brand-600' : 'border-transparent'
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
            <span className="text-sm text-gray-500">{product.brand.name}</span>
            <h1 className="text-2xl font-bold text-gray-900">{product.name}</h1>
            <div className="mt-1">
              <RatingStars value={product.ratingAvg} count={product.ratingCount} />
            </div>
          </div>

          <div className="flex items-baseline gap-3">
            <span className="text-2xl font-bold text-brand-600">
              {formatCurrency(selectedVariant?.price ?? (hasSale ? product.salePrice! : product.basePrice))}
            </span>
            {hasSale && !selectedVariant && (
              <span className="text-gray-400 line-through">{formatCurrency(product.basePrice)}</span>
            )}
          </div>

          {product.status === 'HIDDEN' && <ErrorMessage message="Sản phẩm này hiện không còn được bán." />}

          {product.variants.length > 0 && (
            <div>
              <p className="mb-2 text-sm font-medium text-gray-700">Chọn phân loại:</p>
              <div className="flex flex-wrap gap-2">
                {product.variants.map((v) => (
                  <button
                    key={v.id}
                    disabled={v.stockQuantity === 0}
                    onClick={() => setVariantId(v.id)}
                    className={`rounded-lg border px-3 py-1.5 text-sm disabled:cursor-not-allowed disabled:opacity-40 ${
                      variantId === v.id ? 'border-brand-600 bg-brand-50 text-brand-700' : 'border-gray-300 text-gray-700'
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
            <p className="text-sm text-gray-500">
              SKU: {selectedVariant.sku} · Còn {selectedVariant.stockQuantity} sản phẩm
            </p>
          )}

          <div className="flex items-center gap-3">
            <label className="text-sm font-medium text-gray-700" htmlFor="quantity">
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
              className="w-20 rounded-lg border border-gray-300 px-3 py-1.5 text-sm"
            />
          </div>

          {addError && <ErrorMessage message={addError} />}
          {addedMessage && (
            <p className="rounded-lg bg-green-50 px-3 py-2 text-sm text-green-700">Đã thêm vào giỏ hàng!</p>
          )}

          <Button
            onClick={handleAddToCart}
            loading={addToCartMutation.isPending}
            disabled={!selectedVariant || selectedVariant.stockQuantity === 0 || product.status === 'HIDDEN'}
          >
            {selectedVariant?.stockQuantity === 0 ? 'Hết hàng' : 'Thêm vào giỏ hàng'}
          </Button>

          {product.attributes.length > 0 && (
            <div className="mt-4 rounded-xl border border-gray-200 bg-white p-4">
              <p className="mb-2 text-sm font-semibold text-gray-900">Thông số kỹ thuật</p>
              <dl className="grid grid-cols-2 gap-x-4 gap-y-1 text-sm">
                {product.attributes.map((attr) => (
                  <div key={attr.key} className="contents">
                    <dt className="text-gray-500">{attr.key}</dt>
                    <dd className="text-gray-800">{attr.value}</dd>
                  </div>
                ))}
              </dl>
            </div>
          )}

          {product.description && (
            <div className="text-sm text-gray-700">
              <p className="mb-1 font-semibold text-gray-900">Mô tả</p>
              <p className="whitespace-pre-line">{product.description}</p>
            </div>
          )}
        </div>
      </div>

      <ReviewSection slug={product.slug} />
    </div>
  );
}
