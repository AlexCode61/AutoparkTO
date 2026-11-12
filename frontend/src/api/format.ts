const dateFmt = new Intl.DateTimeFormat('ru-RU', { day: '2-digit', month: '2-digit', year: 'numeric' });
const dateTimeFmt = new Intl.DateTimeFormat('ru-RU', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});
const numFmt = new Intl.NumberFormat('ru-RU');

export function fmtDate(value: string | null | undefined): string {
  if (!value) return '—';
  const d = value.length === 10 ? new Date(`${value}T00:00:00`) : new Date(value);
  return Number.isNaN(d.getTime()) ? value : dateFmt.format(d);
}

export function fmtDateTime(value: string | null | undefined): string {
  if (!value) return '—';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : dateTimeFmt.format(d);
}

export function fmtKm(value: number | null | undefined): string {
  return value === null || value === undefined ? '—' : `${numFmt.format(value)} км`;
}

export function fmtNum(value: number | null | undefined): string {
  return value === null || value === undefined ? '—' : numFmt.format(value);
}

export function todayIso(): string {
  const d = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

/** Коротко об остатке до ТО: «осталось 600 км», «просрочено 3 дн.» */
export function remainingText(km: number | null, days: number | null): string {
  const parts: string[] = [];
  if (km !== null) parts.push(km > 0 ? `${fmtNum(km)} км` : km === 0 ? 'пробег ТО' : `+${fmtNum(-km)} км`);
  if (days !== null) parts.push(days > 0 ? `${days} дн.` : days === 0 ? 'сегодня' : `−${-days} дн.`);
  return parts.join(' · ') || '—';
}
