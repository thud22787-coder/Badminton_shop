import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../api/client';
import { validateEmail, validateMaxLength, validatePassword, validatePhone, validateRequired, hasErrors } from '../../utils/validation';
import { resolveRedirectReason, resolveRedirectTarget } from '../../utils/authRedirect';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';
import { ErrorMessage } from '../../components/ui/ErrorMessage';

export function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = resolveRedirectTarget(location);
  const reason = resolveRedirectReason(location);

  const [form, setForm] = useState({ email: '', password: '', fullName: '', phone: '' });
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<keyof typeof form, string>>>({});
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  function update<K extends keyof typeof form>(key: K, value: string) {
    setForm((prev) => ({ ...prev, [key]: value }));
  }

  function validate() {
    const errors: Partial<Record<keyof typeof form, string>> = {
      fullName: validateRequired(form.fullName, 'Họ tên') || validateMaxLength(form.fullName, 150, 'Họ tên'),
      email: validateEmail(form.email),
      password: validatePassword(form.password),
      phone: validatePhone(form.phone, false),
    };
    setFieldErrors(errors);
    return !hasErrors(errors);
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (!validate()) return;
    setLoading(true);
    try {
      await register({
        email: form.email,
        password: form.password,
        fullName: form.fullName,
        phone: form.phone || undefined,
      });
      navigate(from, { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="mx-auto mt-10 max-w-sm">
      <h1 className="mb-6 text-center text-2xl font-bold text-gray-900">Đăng ký tài khoản</h1>
      {reason && (
        <p className="mb-4 rounded-lg border border-brand-100 bg-brand-50 px-4 py-3 text-center text-sm text-brand-700">
          {reason}
        </p>
      )}
      <form onSubmit={handleSubmit} className="flex flex-col gap-4 rounded-xl border border-gray-200 bg-white p-6">
        {error && <ErrorMessage message={error} />}
        <Input
          id="fullName"
          label="Họ tên"
          required
          maxLength={150}
          value={form.fullName}
          onChange={(e) => update('fullName', e.target.value)}
          error={fieldErrors.fullName}
        />
        <Input
          id="email"
          label="Email"
          type="email"
          required
          value={form.email}
          onChange={(e) => update('email', e.target.value)}
          autoComplete="username"
          error={fieldErrors.email}
        />
        <Input
          id="phone"
          label="Số điện thoại (tùy chọn)"
          value={form.phone}
          onChange={(e) => update('phone', e.target.value)}
          error={fieldErrors.phone}
        />
        <Input
          id="password"
          label="Mật khẩu"
          type="password"
          required
          minLength={8}
          value={form.password}
          onChange={(e) => update('password', e.target.value)}
          autoComplete="new-password"
          error={fieldErrors.password}
        />
        <Button type="submit" loading={loading} className="w-full">
          Đăng ký
        </Button>
        <p className="text-center text-sm text-gray-600">
          Đã có tài khoản?{' '}
          <Link to="/login" state={location.state} className="font-medium text-brand-600 hover:underline">
            Đăng nhập
          </Link>
        </p>
      </form>
    </div>
  );
}
