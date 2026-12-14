import { useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';

export function RegisterPage() {
  const { user, register } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ username: '', fullName: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const from = (location.state as { from?: string } | null)?.from ?? '/';
  if (user) return <Navigate to={from} replace />;

  const set = (k: keyof typeof form) => (e: { target: { value: string } }) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setErrors({});
    if (form.password !== form.confirm) {
      setErrors({ confirm: 'Пароли не совпадают' });
      return;
    }
    setBusy(true);
    try {
      await register(
        {
          username: form.username.trim(),
          password: form.password,
          fullName: form.fullName.trim() || undefined,
          email: form.email.trim() || undefined,
        },
        true,
      );
      navigate(from, { replace: true });
    } catch (err) {
      if (err instanceof ApiError) {
        setErrors(err.fieldErrors);
        setError(Object.keys(err.fieldErrors).length ? 'Проверьте поля формы' : err.message);
      } else {
        setError(err instanceof Error ? err.message : 'Ошибка регистрации');
      }
    } finally {
      setBusy(false);
    }
  };

  const fieldError = (k: string) => (errors[k] ? <span className="login__field-error">{errors[k]}</span> : null);

  return (
    <div className="login">
      <form className="login__card panel" onSubmit={submit}>
        <h1>Регистрация</h1>
        <div className="login__group">
          <input className="login__input" placeholder="Логин" autoComplete="username" value={form.username}
            onChange={set('username')} required minLength={3} maxLength={50} pattern="[a-zA-Z0-9._\-]+"
            title="Латиница, цифры и . _ -" autoFocus />
          {fieldError('username')}
        </div>
        <div className="login__group">
          <input className="login__input" placeholder="Имя и фамилия" autoComplete="name" value={form.fullName}
            onChange={set('fullName')} maxLength={150} />
          {fieldError('fullName')}
        </div>
        <div className="login__group">
          <input className="login__input" placeholder="Email" type="email" autoComplete="email" value={form.email}
            onChange={set('email')} maxLength={150} />
          {fieldError('email')}
        </div>
        <div className="login__group">
          <input className="login__input" placeholder="Пароль" type="password" autoComplete="new-password"
            value={form.password} onChange={set('password')} required minLength={6} maxLength={72} />
          {fieldError('password')}
        </div>
        <div className="login__group">
          <input className="login__input" placeholder="Повторите пароль" type="password" autoComplete="new-password"
            value={form.confirm} onChange={set('confirm')} required />
          {fieldError('confirm')}
        </div>
        {error && <div className="login__error">{error}</div>}
        <button className="login__btn" type="submit" disabled={busy}>
          {busy ? 'Создаём…' : 'Создать аккаунт'}
        </button>
        <p className="login__switch">
          Уже есть аккаунт?{' '}
          <Link to="/login" state={location.state}>
            Войти
          </Link>
        </p>
      </form>
    </div>
  );
}
