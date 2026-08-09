import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { userApi } from '../../api/user';
import { extractErrorMessage } from '../../api/client';
import { validateMaxLength, validatePhone, validateRequired, hasErrors } from '../../utils/validation';
import type { AddressRequest, AddressResponse } from '../../types/api';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';
import { ErrorMessage } from '../../components/ui/ErrorMessage';
import { Spinner } from '../../components/ui/Spinner';
import { AddressForm } from '../../components/AddressForm';

export function ProfilePage() {
  const queryClient = useQueryClient();

  const { data: profile, isLoading: profileLoading } = useQuery({
    queryKey: ['profile'],
    queryFn: userApi.getProfile,
  });
  const { data: addresses, isLoading: addressLoading } = useQuery({
    queryKey: ['addresses'],
    queryFn: userApi.listAddresses,
  });

  // ----- Hồ sơ -----
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [profileFieldErrors, setProfileFieldErrors] = useState<{ fullName?: string; phone?: string }>({});
  const [profileError, setProfileError] = useState<string | null>(null);
  const [profileSaved, setProfileSaved] = useState(false);

  if (profile && fullName === '' && profile.fullName) {
    // Hydrate 1 lần khi profile tải xong (tránh useEffect chỉ để copy prop -> state).
    setFullName(profile.fullName);
    setPhone(profile.phone ?? '');
  }

  const updateProfileMutation = useMutation({
    mutationFn: () => userApi.updateProfile({ fullName, phone: phone || undefined }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile'] });
      setProfileError(null);
      setProfileSaved(true);
      setTimeout(() => setProfileSaved(false), 2000);
    },
    onError: (err) => setProfileError(extractErrorMessage(err)),
  });

  function handleProfileSubmit(e: FormEvent) {
    e.preventDefault();
    const errors = {
      fullName: validateRequired(fullName, 'Họ tên') || validateMaxLength(fullName, 150, 'Họ tên'),
      phone: validatePhone(phone, false),
    };
    setProfileFieldErrors(errors);
    if (hasErrors(errors)) return;
    updateProfileMutation.mutate();
  }

  // ----- Sổ địa chỉ -----
  const [editingAddress, setEditingAddress] = useState<AddressResponse | 'new' | null>(null);
  const [addressError, setAddressError] = useState<string | null>(null);

  const createAddressMutation = useMutation({
    mutationFn: (request: AddressRequest) => userApi.createAddress(request),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['addresses'] });
      setEditingAddress(null);
      setAddressError(null);
    },
    onError: (err) => setAddressError(extractErrorMessage(err)),
  });

  const updateAddressMutation = useMutation({
    mutationFn: ({ id, request }: { id: number; request: AddressRequest }) => userApi.updateAddress(id, request),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['addresses'] });
      setEditingAddress(null);
      setAddressError(null);
    },
    onError: (err) => setAddressError(extractErrorMessage(err)),
  });

  const deleteAddressMutation = useMutation({
    mutationFn: (id: number) => userApi.deleteAddress(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['addresses'] }),
  });

  if (profileLoading) return <Spinner />;

  return (
    <div className="mx-auto flex max-w-2xl flex-col gap-8">
      <section>
        <h1 className="mb-4 text-2xl font-bold text-gray-900">Hồ sơ cá nhân</h1>
        <form onSubmit={handleProfileSubmit} className="flex flex-col gap-4 rounded-xl border border-gray-200 bg-white p-5">
          {profileError && <ErrorMessage message={profileError} />}
          {profileSaved && <p className="text-sm text-green-600">Đã lưu thay đổi.</p>}
          <Input label="Email" value={profile?.email ?? ''} disabled className="bg-gray-50 text-gray-500" />
          <Input label="Họ tên" required maxLength={150} value={fullName} onChange={(e) => setFullName(e.target.value)} error={profileFieldErrors.fullName} />
          <Input label="Số điện thoại" value={phone} onChange={(e) => setPhone(e.target.value)} error={profileFieldErrors.phone} />
          <Button type="submit" loading={updateProfileMutation.isPending} className="w-fit">
            Lưu thay đổi
          </Button>
        </form>
      </section>

      <section>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-xl font-bold text-gray-900">Sổ địa chỉ</h2>
          {editingAddress === null && (
            <Button variant="secondary" onClick={() => setEditingAddress('new')}>
              + Thêm địa chỉ
            </Button>
          )}
        </div>

        {addressError && <ErrorMessage message={addressError} />}

        {editingAddress !== null && (
          <div className="mb-4">
            <AddressForm
              initial={editingAddress === 'new' ? undefined : editingAddress}
              loading={createAddressMutation.isPending || updateAddressMutation.isPending}
              onCancel={() => setEditingAddress(null)}
              onSubmit={(request) => {
                if (editingAddress === 'new') createAddressMutation.mutate(request);
                else updateAddressMutation.mutate({ id: editingAddress.id, request });
              }}
            />
          </div>
        )}

        {addressLoading && <Spinner />}
        {addresses && addresses.length === 0 && editingAddress === null && (
          <p className="text-sm text-gray-500">Bạn chưa có địa chỉ giao hàng nào.</p>
        )}

        <div className="flex flex-col gap-3">
          {addresses?.map((addr) => (
            <div key={addr.id} className="flex items-start justify-between rounded-xl border border-gray-200 bg-white p-4">
              <div className="text-sm">
                <p className="font-medium text-gray-900">
                  {addr.recipientName} — {addr.phone}
                  {addr.isDefault && <span className="ml-2 text-xs text-brand-600">(Mặc định)</span>}
                </p>
                <p className="text-gray-600">
                  {addr.street}, {addr.ward}, {addr.district}, {addr.province}
                </p>
              </div>
              <div className="flex shrink-0 gap-3 text-sm">
                <button className="text-brand-600 hover:underline" onClick={() => setEditingAddress(addr)}>
                  Sửa
                </button>
                <button
                  className="text-red-600 hover:underline"
                  onClick={() => deleteAddressMutation.mutate(addr.id)}
                >
                  Xóa
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
