import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { clearToken, getToken, makeToken, onUnauthorized, saveToken } from '../api/client';
import { authApi, type RegisterRequest } from '../api/endpoints';
import type { User } from '../api/types';

interface AuthState {
  user: User | null;
  loading: boolean;
  isAdmin: boolean;
  login: (username: string, password: string, remember: boolean) => Promise<void>;
  register: (data: RegisterRequest, remember: boolean) => Promise<void>;
  logout: () => void;
  refresh: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const logout = useCallback(() => {
    clearToken();
    setUser(null);
  }, []);

  const refresh = useCallback(async () => {
    if (!getToken()) {
      setUser(null);
      return;
    }
    try {
      setUser(await authApi.me());
    } catch {
      logout();
    }
  }, [logout]);

  useEffect(() => {
    onUnauthorized(logout);
    refresh().finally(() => setLoading(false));
  }, [logout, refresh]);

  const login = useCallback(async (username: string, password: string, remember: boolean) => {
    const token = makeToken(username.trim(), password);
    const me = await authApi.me(token); // 401 → ApiError
    saveToken(token, remember);
    setUser(me);
  }, []);

  const register = useCallback(
    async (data: RegisterRequest, remember: boolean) => {
      await authApi.register(data);
      await login(data.username, data.password, remember);
    },
    [login],
  );

  const value = useMemo<AuthState>(
    () => ({ user, loading, isAdmin: user?.role === 'ADMIN', login, register, logout, refresh }),
    [user, loading, login, register, logout, refresh],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth вне AuthProvider');
  return ctx;
}
