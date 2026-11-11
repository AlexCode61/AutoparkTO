import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { exportApi, forecastApi, notificationsApi, vehiclesApi } from '../api/endpoints';
import { LOAD_LABEL, RISK_COLOR, RISK_LABEL, STATE_COLOR, STATE_LABEL, STATE_LONG } from '../api/labels';
import { fmtDateTime, fmtKm } from '../api/format';
import type { ExportFormat, LoadLevel, Notification, ServiceState, Vehicle } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { CarImage } from '../components/CarImage';
import { Empty, Spinner } from '../components/Common';
import { Dropdown } from '../components/Dropdown';
import { IconPlus, IconSearch } from '../components/Icons';
import { PieChart, plural, type PieSlice } from '../components/PieChart';
import { useToast } from '../components/Toasts';
import { VehicleFormModal } from '../components/VehicleFormModal';
import { useLive } from '../live/LiveContext';

const PAGE_SIZE = 9;

const SORTS = [
  { value: 'plateNumber,asc', label: 'По госномеру' },
  { value: 'currentMileage,desc', label: 'По пробегу' },
  { value: 'brand,asc', label: 'По марке' },
  { value: 'updatedAt,desc', label: 'Недавно изменённые' },
] as const;
type SortValue = (typeof SORTS)[number]['value'];

export function DashboardPage() {
  const { isAdmin } = useAuth();
  const toast = useToast();

  const [q, setQ] = useState('');
  const [query, setQuery] = useState('');
  const [state, setState] = useState<ServiceState | ''>('');
  const [load, setLoad] = useState<LoadLevel | ''>('');
  const [sort, setSort] = useState<SortValue | ''>('');

  const [items, setItems] = useState<Vehicle[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);

  // поиск с задержкой
  useEffect(() => {
    const t = setTimeout(() => setQuery(q.trim()), 350);
    return () => clearTimeout(t);
  }, [q]);

  const load_ = useCallback(
    async (p: number, append: boolean) => {
      setLoading(true);
      try {
        const res = await vehiclesApi.list({
          q: query || undefined,
          state: state || undefined,
          loadLevel: load || undefined,
          sort: sort || 'plateNumber,asc',
          page: p,
          size: PAGE_SIZE,
        });
        setItems((prev) => (append ? [...prev, ...res.content.filter((v) => !prev.some((x) => x.id === v.id))] : res.content));
        setPage(res.page);
        setTotalPages(res.totalPages);
      } catch (e) {
        toast.error(e);
      } finally {
        setLoading(false);
      }
    },
    [query, state, load, sort, toast],
  );

  useEffect(() => {
    void load_(0, false);
  }, [load_]);

  // live: обновляем карточку на месте
  useLive((topic, event) => {
    if (topic !== 'vehicles') return;
    if (event.type === 'VEHICLE_DELETED') {
      const { id } = event.payload as { id: number };
      setItems((prev) => prev.filter((v) => v.id !== id));
    } else {
      const v = event.payload as Vehicle;
      setItems((prev) => prev.map((x) => (x.id === v.id ? v : x)));
    }
  });

  return (
    <div className="dashboard">
      <div className="dashboard__top">
        <WearChart />
        <AttentionPanel />
      </div>

      <div className="filterbar">
        <Dropdown
          label="Состояние"
          value={state}
          onChange={setState}
          options={[{ value: '', label: 'Все' }, ...(['OK', 'UPCOMING', 'OVERDUE'] as ServiceState[]).map((s) => ({ value: s, label: STATE_LONG[s] }))]}
        />
        <Dropdown
          label="Нагрузка"
          value={load}
          onChange={setLoad}
          options={[{ value: '', label: 'Любая' }, ...(Object.keys(LOAD_LABEL) as LoadLevel[]).map((l) => ({ value: l, label: LOAD_LABEL[l] }))]}
        />
        <Dropdown
          label="Сортировка"
          value={sort}
          onChange={setSort}
          options={[{ value: '', label: 'По умолчанию' }, ...SORTS]}
        />
        <ExportMenu state={state || undefined} />
        <label className="filterbar__search">
          <IconSearch size={20} />
          <input placeholder="Поиск: номер, марка, VIN…" value={q} onChange={(e) => setQ(e.target.value)} />
        </label>
      </div>

      {isAdmin && (
        <div className="row-end">
          <button className="btn btn--dark" onClick={() => setCreating(true)}>
            <IconPlus size={18} /> Добавить технику
          </button>
        </div>
      )}

      {items.length === 0 && !loading ? (
        <Empty>Техника не найдена</Empty>
      ) : (
        <div className="cards">
          {items.map((v) => (
            <VehicleCard key={v.id} v={v} />
          ))}
        </div>
      )}

      <div className="row-center">
        {loading ? (
          <Spinner />
        ) : (
          page < totalPages - 1 && (
            <button className="btn btn--dark" onClick={() => load_(page + 1, true)}>
              Загрузить ещё…
            </button>
          )
        )}
      </div>

      {creating && (
        <VehicleFormModal
          onClose={() => setCreating(false)}
          onSaved={(v) => {
            setCreating(false);
            toast.show(`Техника ${v.plateNumber} добавлена`, 'success');
            void load_(0, false);
          }}
        />
      )}
    </div>
  );
}

function VehicleCard({ v }: { v: Vehicle }) {
  return (
    <article className="vcard panel">
      <CarImage id={v.id} plate={v.plateNumber} state={v.serviceState} className="vcard__img" />
      <div className="vcard__body">
        <h3>
          {v.brand} {v.model}
        </h3>
        <p>{v.plateNumber}</p>
        <p>{fmtKm(v.currentMileage)}</p>
        <p>{LOAD_LABEL[v.loadLevel]} нагрузка</p>
        <p className="vcard__state" style={{ color: STATE_COLOR[v.serviceState] }}>
          {STATE_LABEL[v.serviceState]}
        </p>
        <Link to={`/vehicles/${v.id}`} className="btn btn--light btn--block">
          Перейти
        </Link>
      </div>
    </article>
  );
}

/** «График износа»: по состоянию ТО или по уровню износа из прогноза. */
function WearChart() {
  const [mode, setMode] = useState<'state' | 'wear'>('state');
  const [data, setData] = useState<PieSlice[] | null>(null);
  const [version, setVersion] = useState(0);

  useLive((topic) => {
    if (topic === 'vehicles') setVersion((x) => x + 1);
  });

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        if (mode === 'state') {
          const states: ServiceState[] = ['OK', 'UPCOMING', 'OVERDUE'];
          const counts = await Promise.all(states.map((s) => vehiclesApi.list({ state: s, size: 1 })));
          if (!cancelled)
            setData(states.map((s, i) => ({ label: STATE_LONG[s], value: counts[i].totalElements, color: STATE_COLOR[s] })));
        } else {
          const all = await forecastApi.all();
          const levels = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'] as const;
          if (!cancelled)
            setData(
              levels.map((l) => ({
                label: RISK_LABEL[l],
                value: all.filter((f) => f.riskLevel === l).length,
                color: RISK_COLOR[l],
              })),
            );
        }
      } catch {
        if (!cancelled) setData([]);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [mode, version]);

  const resolved = data ?? [];

  return (
    <section className="panel chart-panel">
      <div className="chart-panel__head">
        <h2>График износа</h2>
        <div className="toggle">
          <button className={mode === 'state' ? 'is-active' : ''} onClick={() => setMode('state')}>
            ТО
          </button>
          <button className={mode === 'wear' ? 'is-active' : ''} onClick={() => setMode('wear')}>
            Износ
          </button>
        </div>
      </div>
      {data === null ? (
        <Spinner light />
      ) : (
        <div className="chart-panel__body">
          <PieChart data={resolved} size={150} />
          <ul className="legend">
            {resolved.map((d) => (
              <li key={d.label} title={d.label}>
                <i style={{ background: d.color }} />
                <span>
                  {d.value} {plural(d.value, 'машина', 'машины', 'машин')}
                </span>
                <small>{d.label}</small>
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}

/** Правая панель: активные уведомления (требуют внимания). */
function AttentionPanel() {
  const [items, setItems] = useState<Notification[] | null>(null);

  const reload = useCallback(() => {
    notificationsApi
      .list({ activeOnly: true, size: 5 })
      .then((p) => setItems(p.content))
      .catch(() => setItems([]));
  }, []);

  useEffect(reload, [reload]);
  useLive((topic) => {
    if (topic === 'notifications' || topic === 'vehicles') reload();
  });

  return (
    <section className="panel attention">
      <div className="chart-panel__head">
        <h2>Требуют внимания</h2>
        <Link to="/notifications" className="link-light">
          Все
        </Link>
      </div>
      {items === null ? (
        <Spinner light />
      ) : items.length === 0 ? (
        <p className="muted-light center">Вся техника в норме 👌</p>
      ) : (
        <ul className="attention__list">
          {items.map((n) => (
            <li key={n.id}>
              <span className="dot" style={{ background: n.type === 'OVERDUE' ? 'var(--red)' : 'var(--yellow)' }} />
              <Link to={`/vehicles/${n.vehicleId}`}>{n.message}</Link>
              <small>{fmtDateTime(n.createdAt)}</small>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function ExportMenu({ state }: { state?: ServiceState }) {
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const run = async (f: ExportFormat) => {
    setBusy(true);
    try {
      await exportApi.vehicles(f, state);
    } catch (e) {
      toast.error(e);
    } finally {
      setBusy(false);
    }
  };
  return (
    <Dropdown<ExportFormat>
      label={busy ? 'Экспорт…' : 'Экспорт'}
      value=""
      onChange={(v) => v && run(v)}
      options={[
        { value: 'XLSX', label: 'Excel (.xlsx)' },
        { value: 'CSV', label: 'CSV (.csv)' },
      ]}
    />
  );
}

