import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../api/client';
import { validateEmail, validateRequired, hasErrors } from '../../utils/validation';
import { resolveRedirectReason, resolveRedirectTarget } from '../../utils/authRedirect';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';
import { ErrorMessage } from '../../components/ui/ErrorMessage';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = resolveRedirectTarget(location);
  const reason = resolveRedirectReason(location);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<{ email?: string; password?: string }>({});
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  function validate() {
    const errors = { email: validateEmail(email), password: validateRequired(password, 'Mật khẩu') };
    setFieldErrors(errors);
    return !hasErrors(errors);
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (!validate()) return;
    setLoading(true);
    try {
      await login({ email, password });
      navigate(from, { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="mx-auto mt-10 max-w-sm">
      <h1 className="mb-6 text-center text-2xl font-bold text-gray-900">Đăng nhập</h1>
      {reason && (
        <p className="mb-4 rounded-lg border border-brand-100 bg-brand-50 px-4 py-3 text-center text-sm text-brand-700">
          {reason}
        </p>
      )}
      <form onSubmit={handleSubmit} className="flex flex-col gap-4 rounded-xl border border-gray-200 bg-white p-6">
        {error && <ErrorMessage message={error} />}
        <Input
          id="email"
          label="Email"
          type="email"
          required
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          autoComplete="username"
          error={fieldErrors.email}
        />
        <Input
          id="password"
          label="Mật khẩu"
          type="password"
          required
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete="current-password"
          error={fieldErrors.password}
        />
        <Button type="submit" loading={loading} className="w-full">
          Đăng nhập
        </Button>
        <p className="text-center text-sm text-gray-600">
          Chưa có tài khoản?{' '}
          {/* Giữ nguyên state để đăng ký xong cũng quay lại đúng trang đang dở */}
          <Link to="/register" state={location.state} className="font-medium text-brand-600 hover:underline">
            Đăng ký
          </Link>
        </p>
      </form>
    </div>
  );
}
