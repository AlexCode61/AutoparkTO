import type { ReactNode } from 'react';
import type { ServiceState } from '../api/types';
import { STATE_COLOR, STATE_LONG } from '../api/labels';
import { IconChevronLeft, IconChevronRight } from './Icons';

export function StateBadge({ state }: { state: ServiceState }) {
  return (
    <span className="badge" style={{ ['--badge' as string]: STATE_COLOR[state] }}>
      <i />
      {STATE_LONG[state]}
    </span>
  );
}

export function Pager({ page, totalPages, onChange }: { page: number; totalPages: number; onChange: (p: number) => void }) {
  const total = Math.max(1, totalPages);
  return (
    <div className="pager">
      <button className="round-btn" disabled={page <= 0} onClick={() => onChange(page - 1)} aria-label="Назад">
        <IconChevronLeft size={20} />
      </button>
      <span>
        {Math.min(page + 1, total)}/{total}
      </span>
      <button className="round-btn" disabled={page >= total - 1} onClick={() => onChange(page + 1)} aria-label="Вперёд">
        <IconChevronRight size={20} />
      </button>
    </div>
  );
}

export function Spinner({ light }: { light?: boolean }) {
  return <div className={`spinner ${light ? 'spinner--light' : ''}`} aria-label="Загрузка" />;
}

export function Empty({ children }: { children: ReactNode }) {
  return <div className="empty">{children}</div>;
}
