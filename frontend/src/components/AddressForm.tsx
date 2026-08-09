import { useState, type FormEvent } from 'react';
import type { AddressRequest, AddressResponse } from '../types/api';
import { validatePhone, validateRequired, hasErrors } from '../utils/validation';
import { Button } from './ui/Button';
import { Input } from './ui/Input';

interface AddressFormProps {
  initial?: AddressResponse;
  onSubmit: (request: AddressRequest) => void;
  onCancel: () => void;
  loading?: boolean;
}

const EMPTY: AddressRequest = {
  recipientName: '',
  phone: '',
  province: '',
  district: '',
  ward: '',
  street: '',
  isDefault: false,
};

export function AddressForm({ initial, onSubmit, onCancel, loading }: AddressFormProps) {
  const [form, setForm] = useState<AddressRequest>(initial ?? EMPTY);
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<keyof AddressRequest, string>>>({});

  function update<K extends keyof AddressRequest>(key: K, value: AddressRequest[K]) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  function validate() {
    const errors: Partial<Record<keyof AddressRequest, string>> = {
      recipientName: validateRequired(form.recipientName, 'Tên người nhận'),
      phone: validatePhone(form.phone, true),
      province: validateRequired(form.province, 'Tỉnh/thành'),
      district: validateRequired(form.district, 'Quận/huyện'),
      ward: validateRequired(form.ward, 'Phường/xã'),
      street: validateRequired(form.street, 'Địa chỉ cụ thể'),
    };
    setFieldErrors(errors);
    return !hasErrors(errors);
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    if (!validate()) return;
    onSubmit(form);
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3 rounded-xl border border-gray-200 bg-white p-4">
      <div className="grid grid-cols-2 gap-3">
        <Input label="Tên người nhận" required value={form.recipientName} onChange={(e) => update('recipientName', e.target.value)} error={fieldErrors.recipientName} />
        <Input label="Số điện thoại" required value={form.phone} onChange={(e) => update('phone', e.target.value)} error={fieldErrors.phone} />
      </div>
      <div className="grid grid-cols-3 gap-3">
        <Input label="Tỉnh/Thành phố" required value={form.province} onChange={(e) => update('province', e.target.value)} error={fieldErrors.province} />
        <Input label="Quận/Huyện" required value={form.district} onChange={(e) => update('district', e.target.value)} error={fieldErrors.district} />
        <Input label="Phường/Xã" required value={form.ward} onChange={(e) => update('ward', e.target.value)} error={fieldErrors.ward} />
      </div>
      <Input label="Địa chỉ cụ thể" required value={form.street} onChange={(e) => update('street', e.target.value)} error={fieldErrors.street} />
      <label className="flex items-center gap-2 text-sm text-gray-700">
        <input type="checkbox" checked={form.isDefault} onChange={(e) => update('isDefault', e.target.checked)} />
        Đặt làm địa chỉ mặc định
      </label>
      <div className="flex gap-2">
        <Button type="submit" loading={loading}>
          Lưu địa chỉ
        </Button>
        <Button type="button" variant="ghost" onClick={onCancel}>
          Hủy
        </Button>
      </div>
    </form>
  );
}
