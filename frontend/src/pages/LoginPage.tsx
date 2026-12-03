import { useEffect, useState, type FormEvent } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ApiError } from '../api/client';
import { authApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [canRegister, setCanRegister] = useState(true);

  useEffect(() => {
    authApi.registrationStatus().then((r) => setCanRegister(r.enabled)).catch(() => undefined);
  }, []);

  const from = (location.state as { from?: string } | null)?.from ?? '/';
  if (user) return <Navigate to={from} replace />;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      await login(username, password, remember);
      navigate(from, { replace: true });
    } catch (err) {
      setError(
        err instanceof ApiError && err.status === 401
          ? 'Неверный логин или пароль'
          : err instanceof Error
            ? err.message
            : 'Ошибка входа',
      );
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login">
      <form className="login__card panel" onSubmit={submit}>
        <h1>Войти в Аккаунт</h1>
        <input
          className="login__input"
          placeholder="Логин"
          autoComplete="username"
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          required
          autoFocus
        />
        <input
          className="login__input"
          placeholder="Пароль"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />
        <label className="login__remember">
          <input type="checkbox" checked={remember} onChange={(e) => setRemember(e.target.checked)} />
          Запомнить меня
        </label>
        {error && <div className="login__error">{error}</div>}
        <button className="login__btn" type="submit" disabled={busy}>
          {busy ? 'Вход…' : 'Войти'}
        </button>
        {canRegister && (
          <p className="login__switch">
            Нет аккаунта?{' '}
            <Link to="/register" state={location.state}>
              Зарегистрироваться
            </Link>
          </p>
        )}
      </form>
    </div>
  );
}
