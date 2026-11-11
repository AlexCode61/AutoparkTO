import { useEffect, useRef, useState } from 'react';
import { IconChevronRight } from './Icons';

export interface Option<T extends string> {
  value: T | '';
  label: string;
}

/** Сегмент фильтр-панели в стиле макета: «Марка ›» с выпадающим списком. */
export function Dropdown<T extends string>({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: T | '';
  options: Option<T>[];
  onChange: (v: T | '') => void;
}) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const close = (e: MouseEvent) => ref.current && !ref.current.contains(e.target as Node) && setOpen(false);
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const current = options.find((o) => o.value === value && o.value !== '');
  return (
    <div className="seg" ref={ref}>
      <button className={`seg__btn ${current ? 'seg__btn--active' : ''}`} onClick={() => setOpen((o) => !o)}>
        <span>{current ? current.label : label}</span>
        <IconChevronRight size={18} className={open ? 'rot90' : ''} />
      </button>
      {open && (
        <div className="seg__menu">
          {options.map((o) => (
            <button
              key={o.value || 'all'}
              className={o.value === value ? 'is-active' : ''}
              onClick={() => {
                onChange(o.value);
                setOpen(false);
              }}
            >
              {o.label}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
