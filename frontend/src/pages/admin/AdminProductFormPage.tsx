import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { adminProductsApi } from '../../api/admin';
import { catalogApi } from '../../api/catalog';
import { mediaApi } from '../../api/media';
import { extractErrorMessage } from '../../api/client';
import {
  validateAttributeRows,
  validateImageFile,
  validateMaxLength,
  validateNonNegative,
  validateOptionalNonNegative,
  validateRequired,
  validateSalePrice,
  validateSlug,
  hasErrors,
} from '../../utils/validation';
import type { AdminProductRequest, AdminVariantRequest, ProductStatus, ProductVariantResponse } from '../../types/api';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';

const EMPTY_PRODUCT: AdminProductRequest = {
  name: '',
  slug: '',
  description: '',
  brandId: 0,
  categoryId: 0,
  basePrice: 0,
  salePrice: null,
  status: 'ACTIVE',
};

export function AdminProductFormPage() {
  const { id } = useParams<{ id: string }>();
  const isCreate = id === undefined;
  const productId = id ? Number(id) : null;
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const { data: brands } = useQuery({ queryKey: ['brands'], queryFn: catalogApi.listBrands });
  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: catalogApi.listCategoryTree });
  const { data: product, isLoading } = useQuery({
    queryKey: ['admin', 'product', productId],
    queryFn: () => adminProductsApi.getById(productId!),
    enabled: productId !== null,
  });

  const [form, setForm] = useState<AdminProductRequest>(EMPTY_PRODUCT);
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<keyof AdminProductRequest, string>>>({});
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (product) {
      setForm({
        name: product.name,
        slug: product.slug,
        description: product.description ?? '',
        brandId: product.brand.id,
        categoryId: product.category.id,
        basePrice: product.basePrice,
        salePrice: product.salePrice,
        status: product.status,
      });
    }
  }, [product]);

  const createMutation = useMutation({
    mutationFn: () => adminProductsApi.create(form),
    onSuccess: (created) => navigate(`/admin/products/${created.id}`, { replace: true }),
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const updateMutation = useMutation({
    mutationFn: () => adminProductsApi.update(productId!, form),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'product', productId] });
      queryClient.invalidateQueries({ queryKey: ['admin', 'products'] });
      setError(null);
      setSaved(true);
      setTimeout(() => setSaved(false), 2000);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const softDeleteMutation = useMutation({
    mutationFn: () => adminProductsApi.softDelete(productId!),
    onSuccess: () => navigate('/admin/products', { replace: true }),
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function validate() {
    const errors: Partial<Record<keyof AdminProductRequest, string>> = {
      name: validateRequired(form.name, 'Tên sản phẩm') || validateMaxLength(form.name, 255, 'Tên sản phẩm'),
      slug: validateSlug(form.slug, 280),
      brandId: !form.brandId ? 'Vui lòng chọn thương hiệu' : undefined,
      categoryId: !form.categoryId ? 'Vui lòng chọn danh mục' : undefined,
      basePrice: validateNonNegative(form.basePrice, 'Giá gốc'),
      salePrice: validateSalePrice(form.basePrice, form.salePrice),
    };
    setFieldErrors(errors);
    return !hasErrors(errors);
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (!validate()) return;
    if (isCreate) createMutation.mutate();
    else updateMutation.mutate();
  }

  function update<K extends keyof AdminProductRequest>(key: K, value: AdminProductRequest[K]) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  if (productId !== null && isLoading) return <Spinner />;

  return (
    <div className="flex flex-col gap-8">
      <Link to="/admin/products" className="text-sm text-brand-600 hover:underline">
        ← Danh sách sản phẩm
      </Link>
      <h1 className="text-2xl font-bold text-gray-900">{isCreate ? 'Thêm sản phẩm' : `Sửa: ${product?.name ?? ''}`}</h1>

      {error && <ErrorMessage message={error} />}
      {saved && <p className="text-sm text-green-600">Đã lưu thay đổi.</p>}

      <form onSubmit={handleSubmit} className="flex flex-col gap-4 rounded-xl border border-gray-200 bg-white p-5">
        <div className="grid grid-cols-2 gap-4">
          <Input label="Tên sản phẩm" required maxLength={255} value={form.name} onChange={(e) => update('name', e.target.value)} error={fieldErrors.name} />
          <Input label="Slug" required maxLength={280} value={form.slug} onChange={(e) => update('slug', e.target.value)} error={fieldErrors.slug} />
        </div>
        <div>
          <label className="mb-1 block text-sm font-medium text-gray-700">Mô tả</label>
          <textarea
            value={form.description}
            onChange={(e) => update('description', e.target.value)}
            rows={3}
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>
        <div className="grid grid-cols-2 gap-4">
          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-gray-700">Thương hiệu</label>
            <select
              required
              value={form.brandId || ''}
              onChange={(e) => update('brandId', Number(e.target.value))}
              className={`rounded-lg border px-3 py-2 text-sm ${fieldErrors.brandId ? 'border-red-400' : 'border-gray-300'}`}
            >
              <option value="" disabled>
                — Chọn thương hiệu —
              </option>
              {brands?.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
            {fieldErrors.brandId && <p className="text-xs text-red-600">{fieldErrors.brandId}</p>}
          </div>
          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-gray-700">Danh mục</label>
            <select
              required
              value={form.categoryId || ''}
              onChange={(e) => update('categoryId', Number(e.target.value))}
              className={`rounded-lg border px-3 py-2 text-sm ${fieldErrors.categoryId ? 'border-red-400' : 'border-gray-300'}`}
            >
              <option value="" disabled>
                — Chọn danh mục —
              </option>
              {categories?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            {fieldErrors.categoryId && <p className="text-xs text-red-600">{fieldErrors.categoryId}</p>}
          </div>
        </div>
        <div className="grid grid-cols-3 gap-4">
          <Input
            label="Giá gốc (đ)"
            type="number"
            required
            min={0}
            value={form.basePrice}
            onChange={(e) => update('basePrice', Number(e.target.value))}
            error={fieldErrors.basePrice}
          />
          <Input
            label="Giá khuyến mãi (đ, tùy chọn)"
            type="number"
            min={0}
            value={form.salePrice ?? ''}
            onChange={(e) => update('salePrice', e.target.value ? Number(e.target.value) : null)}
            error={fieldErrors.salePrice}
          />
          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-gray-700">Trạng thái</label>
            <select
              value={form.status}
              onChange={(e) => update('status', e.target.value as ProductStatus)}
              className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
            >
              <option value="ACTIVE">Đang bán</option>
              <option value="HIDDEN">Đã ẩn</option>
              <option value="OUT_OF_STOCK">Hết hàng</option>
            </select>
          </div>
        </div>
        <div className="flex items-center gap-3">
          <Button type="submit" loading={createMutation.isPending || updateMutation.isPending}>
            {isCreate ? 'Tạo sản phẩm' : 'Lưu thay đổi'}
          </Button>
          {!isCreate && (
            <Button type="button" variant="danger" loading={softDeleteMutation.isPending} onClick={() => softDeleteMutation.mutate()}>
              Ẩn sản phẩm (xóa mềm)
            </Button>
          )}
        </div>
      </form>

      {!isCreate && productId !== null && product && (
        <>
          <VariantSection productId={productId} variants={product.variants} />
          <AttributeSection productId={productId} attributes={product.attributes} />
          <ImageSection productId={productId} images={product.images} />
        </>
      )}
    </div>
  );
}

// ===== Biến thể =====

function VariantSection({ productId, variants }: { productId: number; variants: ProductVariantResponse[] }) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<AdminVariantRequest>({ sku: '', variantName: '', priceOverride: null, stockQuantity: 0 });
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<keyof AdminVariantRequest, string>>>({});
  const [error, setError] = useState<string | null>(null);

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['admin', 'product', productId] });

  const addMutation = useMutation({
    mutationFn: () => adminProductsApi.addVariant(productId, form),
    onSuccess: () => {
      invalidate();
      setForm({ sku: '', variantName: '', priceOverride: null, stockQuantity: 0 });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function validate() {
    const errors: Partial<Record<keyof AdminVariantRequest, string>> = {
      sku: validateRequired(form.sku, 'SKU') || validateMaxLength(form.sku, 80, 'SKU'),
      variantName: validateRequired(form.variantName, 'Tên biến thể') || validateMaxLength(form.variantName, 150, 'Tên biến thể'),
      priceOverride: validateOptionalNonNegative(form.priceOverride, 'Giá riêng'),
      stockQuantity: validateNonNegative(form.stockQuantity, 'Tồn kho'),
    };
    setFieldErrors(errors);
    return !hasErrors(errors);
  }

  const deleteMutation = useMutation({
    mutationFn: (variantId: number) => adminProductsApi.deleteVariant(productId, variantId),
    onSuccess: invalidate,
    onError: (err) => setError(extractErrorMessage(err)),
  });

  return (
    <section className="rounded-xl border border-gray-200 bg-white p-5">
      <h2 className="mb-3 font-semibold text-gray-900">Biến thể (màu sắc / cỡ cán)</h2>
      {error && <ErrorMessage message={error} />}
      <ul className="mb-4 flex flex-col gap-2">
        {variants.map((v) => (
          <li key={v.id} className="flex items-center justify-between rounded-lg border border-gray-100 px-3 py-2 text-sm">
            <span>
              <strong>{v.variantName}</strong> · SKU {v.sku} · {v.stockQuantity} tồn kho
            </span>
            <button className="text-red-600 hover:underline" onClick={() => deleteMutation.mutate(v.id)}>
              Xóa
            </button>
          </li>
        ))}
        {variants.length === 0 && <p className="text-sm text-gray-500">Chưa có biến thể nào.</p>}
      </ul>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          setError(null);
          if (!validate()) return;
          addMutation.mutate();
        }}
        className="flex flex-wrap items-end gap-3"
      >
        <Input label="SKU" required maxLength={80} value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} error={fieldErrors.sku} />
        <Input
          label="Tên biến thể"
          required
          maxLength={150}
          value={form.variantName}
          onChange={(e) => setForm({ ...form, variantName: e.target.value })}
          error={fieldErrors.variantName}
        />
        <Input
          label="Tồn kho ban đầu"
          type="number"
          min={0}
          value={form.stockQuantity}
          onChange={(e) => setForm({ ...form, stockQuantity: Number(e.target.value) })}
          error={fieldErrors.stockQuantity}
        />
        <Button type="submit" loading={addMutation.isPending}>
          Thêm biến thể
        </Button>
      </form>
    </section>
  );
}

// ===== Thuộc tính =====

function AttributeSection({
  productId,
  attributes,
}: {
  productId: number;
  attributes: { key: string; value: string }[];
}) {
  const queryClient = useQueryClient();
  const [rows, setRows] = useState(attributes.length > 0 ? attributes : [{ key: '', value: '' }]);
  const [error, setError] = useState<string | null>(null);
  const [rowErrors, setRowErrors] = useState<Record<number, string>>({});

  useEffect(() => {
    setRows(attributes.length > 0 ? attributes : [{ key: '', value: '' }]);
    setRowErrors({});
  }, [attributes]);

  const saveMutation = useMutation({
    mutationFn: () => {
      const dict = Object.fromEntries(
        rows
          .filter((r) => r.key.trim() && r.value.trim())
          .map((r) => [r.key.trim(), r.value.trim()]),
      );
      return adminProductsApi.replaceAttributes(productId, { attributes: dict });
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'product', productId] });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function handleSave() {
    const result = validateAttributeRows(rows);
    setRowErrors(result.rows);
    if (result.form) {
      setError(result.form);
      return;
    }
    setError(null);
    saveMutation.mutate();
  }

  return (
    <section className="rounded-xl border border-gray-200 bg-white p-5">
      <h2 className="mb-1 font-semibold text-gray-900">Thông số kỹ thuật</h2>
      <p className="mb-3 text-xs text-gray-500">
        Cấu trúc key-value là nền tảng cho AI tư vấn (Phase 4) — VD: weight=4U, balance=head-heavy.
      </p>
      {error && <ErrorMessage message={error} />}
      <div className="flex flex-col gap-2">
        {rows.map((row, idx) => (
          <div key={idx} className="flex flex-col gap-1">
            <div className="flex gap-2">
              <input
                placeholder="key (vd: weight)"
                maxLength={60}
                value={row.key}
                onChange={(e) =>
                  setRows((prev) => prev.map((r, i) => (i === idx ? { ...r, key: e.target.value } : r)))
                }
                className={`w-40 rounded-lg border px-3 py-1.5 text-sm ${
                  rowErrors[idx] ? 'border-red-400' : 'border-gray-300'
                }`}
              />
              <input
                placeholder="value (vd: 4U)"
                maxLength={255}
                value={row.value}
                onChange={(e) =>
                  setRows((prev) => prev.map((r, i) => (i === idx ? { ...r, value: e.target.value } : r)))
                }
                className={`flex-1 rounded-lg border px-3 py-1.5 text-sm ${
                  rowErrors[idx] ? 'border-red-400' : 'border-gray-300'
                }`}
              />
              <button
                type="button"
                className="text-red-500 hover:text-red-700"
                onClick={() => {
                  setRows((prev) => prev.filter((_, i) => i !== idx));
                  setRowErrors({});
                }}
              >
                ✕
              </button>
            </div>
            {rowErrors[idx] && <p className="pl-1 text-xs text-red-600">{rowErrors[idx]}</p>}
          </div>
        ))}
      </div>
      <div className="mt-3 flex gap-2">
        <Button type="button" variant="secondary" onClick={() => setRows((prev) => [...prev, { key: '', value: '' }])}>
          + Thêm dòng
        </Button>
        <Button type="button" loading={saveMutation.isPending} onClick={handleSave}>
          Lưu thông số
        </Button>
      </div>
    </section>
  );
}

// ===== Ảnh =====

function ImageSection({
  productId,
  images,
}: {
  productId: number;
  images: { id: number; url: string; isPrimary: boolean; sortOrder: number }[];
}) {
  const queryClient = useQueryClient();
  const [error, setError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['admin', 'product', productId] });

  const deleteMutation = useMutation({
    mutationFn: (imageId: number) => adminProductsApi.deleteImage(productId, imageId),
    onSuccess: invalidate,
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const primaryMutation = useMutation({
    mutationFn: (imageId: number) => adminProductsApi.setPrimaryImage(productId, imageId),
    onSuccess: invalidate,
    onError: (err) => setError(extractErrorMessage(err)),
  });

  async function handleUpload(file: File) {
    const invalid = validateImageFile(file);
    if (invalid) {
      setError(invalid);
      return;
    }
    setError(null);
    setUploading(true);
    try {
      const uploaded = await mediaApi.upload(file);
      await adminProductsApi.addImage(productId, { url: uploaded.url, sortOrder: images.length, isPrimary: images.length === 0 });
      invalidate();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setUploading(false);
    }
  }

  return (
    <section className="rounded-xl border border-gray-200 bg-white p-5">
      <h2 className="mb-3 font-semibold text-gray-900">Ảnh sản phẩm</h2>
      {error && <ErrorMessage message={error} />}
      <div className="mb-4 flex flex-wrap gap-3">
        {images.map((img) => (
          <div key={img.id} className="relative h-24 w-24 overflow-hidden rounded-lg border border-gray-200">
            <img src={img.url} alt="" className="h-full w-full object-cover" />
            {img.isPrimary && (
              <span className="absolute left-1 top-1 rounded bg-brand-600 px-1.5 py-0.5 text-[10px] text-white">Đại diện</span>
            )}
            <div className="absolute inset-x-0 bottom-0 flex justify-center gap-1 bg-black/50 py-1">
              {!img.isPrimary && (
                <button className="text-[10px] text-white hover:underline" onClick={() => primaryMutation.mutate(img.id)}>
                  Đặt đại diện
                </button>
              )}
              <button className="text-[10px] text-red-300 hover:underline" onClick={() => deleteMutation.mutate(img.id)}>
                Xóa
              </button>
            </div>
          </div>
        ))}
      </div>
      <label className="inline-block cursor-pointer rounded-lg bg-gray-100 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-200">
        {uploading ? 'Đang tải lên...' : '+ Tải ảnh lên'}
        <input
          type="file"
          accept="image/jpeg,image/png,image/webp"
          className="hidden"
          disabled={uploading}
          onChange={(e) => {
            const file = e.target.files?.[0];
            if (file) void handleUpload(file);
            e.target.value = '';
          }}
        />
      </label>
    </section>
  );
}
