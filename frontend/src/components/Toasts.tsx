import { createContext, useCallback, useContext, useState, type ReactNode } from 'react';
import { ApiError } from '../api/client';

type Kind = 'info' | 'success' | 'error' | 'warning';
interface Toast {
  id: number;
  kind: Kind;
  text: string;
}

interface ToastApi {
  show: (text: string, kind?: Kind) => void;
  error: (e: unknown) => void;
}

const ToastContext = createContext<ToastApi | null>(null);
let seq = 0;

export function errorText(e: unknown): string {
  if (e instanceof ApiError) {
    const fields = Object.entries(e.fieldErrors).map(([f, m]) => `${f}: ${m}`);
    return fields.length ? `${e.message}\n${fields.join('\n')}` : e.message;
  }
  return e instanceof Error ? e.message : 'Неизвестная ошибка';
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);

  const show = useCallback((text: string, kind: Kind = 'info') => {
    const id = ++seq;
    setToasts((t) => [...t.slice(-3), { id, kind, text }]);
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), kind === 'error' ? 7000 : 4500);
  }, []);

  const error = useCallback((e: unknown) => show(errorText(e), 'error'), [show]);

  return (
    <ToastContext.Provider value={{ show, error }}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div
            key={t.id}
            className={`toast toast--${t.kind}`}
            onClick={() => setToasts((all) => all.filter((x) => x.id !== t.id))}
          >
            {t.text}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastApi {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast вне ToastProvider');
  return ctx;
}
