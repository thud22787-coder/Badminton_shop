import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { catalogApi } from '../../api/catalog';
import { adminTaxonomyApi } from '../../api/admin';
import { extractErrorMessage } from '../../api/client';
import { validateMaxLength, validateNonNegative, validateRequired, validateSlug, hasErrors } from '../../utils/validation';
import { Spinner } from '../../components/ui/Spinner';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';

export function AdminTaxonomyPage() {
  return (
    <div className="flex flex-col gap-8">
      <Link to="/admin/products" className="text-sm text-brand-600 hover:underline">
        ← Danh sách sản phẩm
      </Link>
      <h1 className="text-2xl font-bold text-gray-900">Thương hiệu &amp; Danh mục</h1>
      <BrandSection />
      <CategorySection />
    </div>
  );
}

function BrandSection() {
  const queryClient = useQueryClient();
  const { data: brands, isLoading } = useQuery({ queryKey: ['brands'], queryFn: catalogApi.listBrands });
  const [form, setForm] = useState({ name: '', slug: '' });
  const [fieldErrors, setFieldErrors] = useState<{ name?: string; slug?: string }>({});
  const [error, setError] = useState<string | null>(null);

  const createMutation = useMutation({
    mutationFn: () => adminTaxonomyApi.createBrand({ name: form.name, slug: form.slug }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['brands'] });
      setForm({ name: '', slug: '' });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminTaxonomyApi.deleteBrand(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['brands'] }),
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    const errors = {
      name: validateRequired(form.name, 'Tên thương hiệu') || validateMaxLength(form.name, 150, 'Tên thương hiệu'),
      slug: validateSlug(form.slug, 180),
    };
    setFieldErrors(errors);
    if (hasErrors(errors)) return;
    createMutation.mutate();
  }

  return (
    <section>
      <h2 className="mb-3 text-lg font-semibold text-gray-900">Thương hiệu</h2>
      {error && <ErrorMessage message={error} />}
      <form onSubmit={handleSubmit} className="mb-4 flex flex-wrap items-end gap-3 rounded-xl border border-gray-200 bg-white p-4">
        <Input label="Tên" required maxLength={150} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} error={fieldErrors.name} />
        <Input label="Slug" required maxLength={180} value={form.slug} onChange={(e) => setForm({ ...form, slug: e.target.value })} error={fieldErrors.slug} />
        <Button type="submit" loading={createMutation.isPending}>
          Thêm thương hiệu
        </Button>
      </form>
      {isLoading && <Spinner />}
      <ul className="flex flex-wrap gap-2">
        {brands?.map((b) => (
          <li key={b.id} className="flex items-center gap-2 rounded-full border border-gray-200 bg-white px-3 py-1.5 text-sm">
            {b.name}
            <button className="text-red-500 hover:text-red-700" onClick={() => deleteMutation.mutate(b.id)}>
              ✕
            </button>
          </li>
        ))}
      </ul>
    </section>
  );
}

function CategorySection() {
  const queryClient = useQueryClient();
  const { data: categories, isLoading } = useQuery({ queryKey: ['categories'], queryFn: catalogApi.listCategoryTree });
  const [form, setForm] = useState({ name: '', slug: '', parentId: '', sortOrder: '0' });
  const [fieldErrors, setFieldErrors] = useState<{ name?: string; slug?: string; sortOrder?: string }>({});
  const [error, setError] = useState<string | null>(null);

  const createMutation = useMutation({
    mutationFn: () =>
      adminTaxonomyApi.createCategory({
        name: form.name,
        slug: form.slug,
        parentId: form.parentId ? Number(form.parentId) : null,
        sortOrder: Number(form.sortOrder),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['categories'] });
      setForm({ name: '', slug: '', parentId: '', sortOrder: '0' });
      setError(null);
    },
    onError: (err) => setError(extractErrorMessage(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminTaxonomyApi.deleteCategory(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['categories'] }),
    onError: (err) => setError(extractErrorMessage(err)),
  });

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    const errors = {
      name: validateRequired(form.name, 'Tên danh mục') || validateMaxLength(form.name, 150, 'Tên danh mục'),
      slug: validateSlug(form.slug, 180),
      sortOrder: validateNonNegative(Number(form.sortOrder), 'Thứ tự hiển thị'),
    };
    setFieldErrors(errors);
    if (hasErrors(errors)) return;
    createMutation.mutate();
  }

  function flatten(nodes = categories ?? [], depth = 0): { id: number; name: string; depth: number }[] {
    return nodes.flatMap((n) => [{ id: n.id, name: n.name, depth }, ...flatten(n.children, depth + 1)]);
  }
  const flatCategories = flatten();

  return (
    <section>
      <h2 className="mb-3 text-lg font-semibold text-gray-900">Danh mục</h2>
      {error && <ErrorMessage message={error} />}
      <form onSubmit={handleSubmit} className="mb-4 flex flex-wrap items-end gap-3 rounded-xl border border-gray-200 bg-white p-4">
        <Input label="Tên" required maxLength={150} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} error={fieldErrors.name} />
        <Input label="Slug" required maxLength={180} value={form.slug} onChange={(e) => setForm({ ...form, slug: e.target.value })} error={fieldErrors.slug} />
        <div className="flex flex-col gap-1">
          <label className="text-sm font-medium text-gray-700">Danh mục cha (tùy chọn)</label>
          <select
            value={form.parentId}
            onChange={(e) => setForm({ ...form, parentId: e.target.value })}
            className="rounded-lg border border-gray-300 px-3 py-2 text-sm"
          >
            <option value="">— Danh mục gốc —</option>
            {flatCategories.map((c) => (
              <option key={c.id} value={c.id}>
                {'—'.repeat(c.depth)} {c.name}
              </option>
            ))}
          </select>
        </div>
        <Input
          label="Thứ tự"
          type="number"
          min={0}
          className="w-24"
          value={form.sortOrder}
          onChange={(e) => setForm({ ...form, sortOrder: e.target.value })}
          error={fieldErrors.sortOrder}
        />
        <Button type="submit" loading={createMutation.isPending}>
          Thêm danh mục
        </Button>
      </form>
      {isLoading && <Spinner />}
      <ul className="flex flex-col gap-1">
        {flatCategories.map((c) => (
          <li key={c.id} className="flex items-center gap-2 rounded-lg border border-gray-200 bg-white px-3 py-2 text-sm">
            <span style={{ paddingLeft: c.depth * 16 }}>{c.name}</span>
            <button className="ml-auto text-red-500 hover:text-red-700" onClick={() => deleteMutation.mutate(c.id)}>
              Xóa
            </button>
          </li>
        ))}
      </ul>
    </section>
  );
}
