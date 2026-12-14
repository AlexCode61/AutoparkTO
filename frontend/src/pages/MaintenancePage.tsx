import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { exportApi, maintenanceApi } from '../api/endpoints';
import { remainingText } from '../api/format';
import { STATE_COLOR, STATE_LONG, STATUS_LABEL } from '../api/labels';
import type { ExportFormat, Maintenance, MaintenanceStatus, Page, Vehicle } from '../api/types';
import { CarImage } from '../components/CarImage';
import { Empty, Pager, Spinner } from '../components/Common';
import { Input } from '../components/Field';
import { IconDownload, IconPlus } from '../components/Icons';
import { PlanModal } from '../components/MaintenanceModals';
import { MaintenanceList } from '../components/MaintenanceList';
import { useToast } from '../components/Toasts';
import { useLive } from '../live/LiveContext';

const ALL: MaintenanceStatus[] = ['PLANNED', 'IN_PROGRESS', 'DONE', 'CANCELLED'];

export function MaintenancePage() {
  const toast = useToast();
  const [statuses, setStatuses] = useState<MaintenanceStatus[]>([]);
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<Maintenance> | null>(null);
  const [planning, setPlanning] = useState(false);
  const [version, setVersion] = useState(0);

  const filters = { status: statuses.length ? statuses : undefined, from: from || undefined, to: to || undefined };

  const load = useCallback(() => {
    maintenanceApi
      .list({ ...filters, page, size: 10, sort: 'id,desc' })
      .then(setData)
      .catch(toast.error);
  }, [statuses, from, to, page, version, toast]);

  useEffect(load, [load]);
  useLive((topic) => topic === 'maintenance' && setVersion((v) => v + 1));

  const toggle = (s: MaintenanceStatus) => {
    setPage(0);
    setStatuses((cur) => (cur.includes(s) ? cur.filter((x) => x !== s) : [...cur, s]));
  };

  const doExport = async (format: ExportFormat) => {
    try {
      await exportApi.maintenance(format, filters);
    } catch (e) {
      toast.error(e);
    }
  };

  return (
    <div className="stack">
      <UpcomingStrip />

      <section className="panel">
        <div className="panel__head">
          <h2>Журнал и план ТО</h2>
          <div className="panel__tools">
            <button className="btn btn--sm btn--ghost" onClick={() => doExport('XLSX')}>
              <IconDownload size={16} /> Excel
            </button>
            <button className="btn btn--sm btn--ghost" onClick={() => doExport('CSV')}>
              <IconDownload size={16} /> CSV
            </button>
            <button className="btn btn--sm btn--light" onClick={() => setPlanning(true)}>
              <IconPlus size={16} /> Запланировать ТО
            </button>
          </div>
        </div>

        <div className="filters-inline">
          {ALL.map((s) => (
            <button key={s} className={`chip chip--toggle ${statuses.includes(s) ? 'is-active' : ''}`} onClick={() => toggle(s)}>
              {STATUS_LABEL[s]}
            </button>
          ))}
          <label className="date-filter">
            с <Input type="date" value={from} onChange={(e) => { setPage(0); setFrom(e.target.value); }} />
          </label>
          <label className="date-filter">
            по <Input type="date" value={to} onChange={(e) => { setPage(0); setTo(e.target.value); }} />
          </label>
          {(statuses.length > 0 || from || to) && (
            <button className="link-light" onClick={() => { setStatuses([]); setFrom(''); setTo(''); setPage(0); }}>
              сбросить
            </button>
          )}
        </div>

        {!data ? (
          <Spinner light />
        ) : data.totalElements === 0 ? (
          <p className="muted-light center">Записей не найдено</p>
        ) : (
          <>
            <MaintenanceList items={data.content} onChanged={() => setVersion((v) => v + 1)} />
            <Pager page={page} totalPages={data.totalPages} onChange={setPage} />
          </>
        )}
      </section>

      {planning && (
        <PlanModal
          onClose={() => setPlanning(false)}
          onSaved={() => {
            setPlanning(false);
            setVersion((v) => v + 1);
            toast.show('ТО запланировано', 'success');
          }}
        />
      )}
    </div>
  );
}

/** Предстоящие и просроченные ТО — горизонтальная лента. */
function UpcomingStrip() {
  const [items, setItems] = useState<Vehicle[] | null>(null);
  const load = useCallback(() => {
    maintenanceApi.upcoming().then(setItems).catch(() => setItems([]));
  }, []);
  useEffect(load, [load]);
  useLive((topic) => (topic === 'vehicles' || topic === 'maintenance') && load());

  return (
    <section className="panel">
      <div className="panel__head">
        <h2>Скоро ТО и просрочено</h2>
        <span className="muted-light">{items ? items.length : ''}</span>
      </div>
      {!items ? (
        <Spinner light />
      ) : items.length === 0 ? (
        <Empty>Нет техники, требующей ТО</Empty>
      ) : (
        <div className="strip">
          {items.map((v) => (
            <Link key={v.id} to={`/vehicles/${v.id}`} className="strip__item">
              <CarImage id={v.id} plate={v.plateNumber} state={v.serviceState} className="strip__img" />
              <div>
                <b>{v.plateNumber}</b>
                <span>{v.brand} {v.model}</span>
                <span style={{ color: STATE_COLOR[v.serviceState] }}>
                  {STATE_LONG[v.serviceState]} · {remainingText(v.remainingKm, v.remainingDays)}
                </span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </section>
  );
}
