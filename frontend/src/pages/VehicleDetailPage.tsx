import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { forecastApi, vehiclesApi } from '../api/endpoints';
import { fmtDate, fmtDateTime, fmtKm, fmtNum } from '../api/format';
import { LOAD_LABEL, RISK_COLOR, RISK_LABEL, STATE_COLOR, STATE_LONG } from '../api/labels';
import type { Maintenance, MileageLog, Page, Vehicle, WearForecast } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { CarImage } from '../components/CarImage';
import { Empty, Pager, Spinner } from '../components/Common';
import { CompleteModal, MileageModal, PlanModal } from '../components/MaintenanceModals';
import { MaintenanceList } from '../components/MaintenanceList';
import { ConfirmModal } from '../components/Modal';
import { useToast } from '../components/Toasts';
import { VehicleFormModal } from '../components/VehicleFormModal';
import { useLive } from '../live/LiveContext';

type Tab = 'maintenance' | 'mileage' | 'forecast';
type ModalKind = 'mileage' | 'complete' | 'plan' | 'edit' | 'delete' | null;

export function VehicleDetailPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const { isAdmin } = useAuth();
  const toast = useToast();

  const [vehicle, setVehicle] = useState<Vehicle | null>(null);
  const [notFound, setNotFound] = useState(false);
  const [tab, setTab] = useState<Tab>('maintenance');
  const [modal, setModal] = useState<ModalKind>(null);
  const [refreshKey, setRefreshKey] = useState(0);

  const load = useCallback(() => {
    vehiclesApi
      .get(id)
      .then(setVehicle)
      .catch((e) => {
        if (e?.status === 404) setNotFound(true);
        else toast.error(e);
      });
  }, [id, toast]);

  useEffect(load, [load]);

  const refreshAll = () => {
    load();
    setRefreshKey((k) => k + 1);
  };

  useLive((topic, event) => {
    if (topic === 'vehicles' && event.type === 'VEHICLE_DELETED' && (event.payload as { id: number }).id === id) {
      toast.show('Эта техника была удалена', 'warning');
      navigate('/');
    } else if (topic === 'vehicles' && (event.payload as Vehicle).id === id) {
      setVehicle(event.payload as Vehicle);
      setRefreshKey((k) => k + 1);
    } else if (topic === 'maintenance' && (event.payload as { vehicleId?: number }).vehicleId === id) {
      setRefreshKey((k) => k + 1);
    }
  });

  if (notFound) return <Empty>Техника не найдена. <Link to="/">К списку</Link></Empty>;
  if (!vehicle) return <div className="row-center"><Spinner /></div>;

  const v = vehicle;
  return (
    <div className="detail">
      <Link to="/" className="back-link">← Ко всей технике</Link>

      <section className="hero panel">
        <CarImage id={v.id} plate={v.plateNumber} state={v.serviceState} className="hero__img" />
        <div className="hero__info">
          <h1>
            {v.brand} {v.model}
          </h1>
          <dl className="props">
            <dt>Марка</dt><dd>{v.brand}</dd>
            <dt>Госномер</dt><dd>{v.plateNumber}</dd>
            <dt>VIN</dt><dd>{v.vin ?? '—'}</dd>
            <dt>Год</dt><dd>{v.manufactureYear ?? '—'}</dd>
            <dt>Нагрузка</dt><dd>{LOAD_LABEL[v.loadLevel]}</dd>
            <dt>Пробег</dt><dd>{fmtKm(v.currentMileage)}</dd>
            <dt>Состояние</dt>
            <dd style={{ color: STATE_COLOR[v.serviceState] }}>{STATE_LONG[v.serviceState]}</dd>
          </dl>
          <p className="hero__reason">{v.serviceStateReason}</p>
          <div className="hero__actions">
            <button className="btn btn--light" onClick={() => setModal('mileage')}>Внести пробег</button>
            <button className="btn btn--light" onClick={() => setModal('complete')}>ТО выполнено</button>
            <button className="btn btn--ghost" onClick={() => setModal('plan')}>Запланировать ТО</button>
            {isAdmin && (
              <>
                <button className="btn btn--ghost" onClick={() => setModal('edit')}>Изменить</button>
                <button className="btn btn--ghost danger" onClick={() => setModal('delete')}>Удалить</button>
              </>
            )}
          </div>
        </div>
      </section>

      <section className="stats">
        <Stat label="Следующее ТО (пробег)" value={fmtKm(v.nextServiceMileage)}
          sub={v.remainingKm !== null ? (v.remainingKm >= 0 ? `осталось ${fmtNum(v.remainingKm)} км` : `перепробег ${fmtNum(-v.remainingKm)} км`) : 'интервал не задан'}
          tone={v.remainingKm !== null && v.remainingKm <= 0 ? 'bad' : undefined} />
        <Stat label="Следующее ТО (дата)" value={fmtDate(v.nextServiceDate)}
          sub={v.remainingDays !== null ? (v.remainingDays >= 0 ? `через ${v.remainingDays} дн.` : `просрочено на ${-v.remainingDays} дн.`) : 'интервал не задан'}
          tone={v.remainingDays !== null && v.remainingDays <= 0 ? 'bad' : undefined} />
        <Stat label="Последнее ТО" value={fmtDate(v.lastServiceDate)} sub={fmtKm(v.lastServiceMileage)} />
        <Stat label="Интервал ТО" value={v.serviceIntervalKm ? fmtKm(v.serviceIntervalKm) : '—'}
          sub={v.serviceIntervalDays ? `или ${v.serviceIntervalDays} дн.` : 'только по пробегу'} />
      </section>

      <div className="tabs">
        <button className={tab === 'maintenance' ? 'is-active' : ''} onClick={() => setTab('maintenance')}>История ТО</button>
        <button className={tab === 'mileage' ? 'is-active' : ''} onClick={() => setTab('mileage')}>Журнал пробега</button>
        <button className={tab === 'forecast' ? 'is-active' : ''} onClick={() => setTab('forecast')}>Прогноз износа</button>
      </div>

      <section className="panel tab-panel">
        {tab === 'maintenance' && <MaintenanceTab vehicle={v} refreshKey={refreshKey} onChanged={refreshAll} />}
        {tab === 'mileage' && <MileageTab vehicleId={v.id} refreshKey={refreshKey} />}
        {tab === 'forecast' && <ForecastTab vehicleId={v.id} refreshKey={refreshKey} />}
      </section>

      {modal === 'mileage' && (
        <MileageModal vehicle={v} onClose={() => setModal(null)}
          onSaved={(nv) => { setModal(null); setVehicle(nv); setRefreshKey((k) => k + 1); toast.show('Пробег сохранён', 'success'); }} />
      )}
      {modal === 'complete' && (
        <CompleteModal vehicle={v} onClose={() => setModal(null)}
          onSaved={() => { setModal(null); refreshAll(); toast.show('ТО выполнено, сроки пересчитаны', 'success'); }} />
      )}
      {modal === 'plan' && (
        <PlanModal vehicleId={v.id} onClose={() => setModal(null)}
          onSaved={() => { setModal(null); refreshAll(); toast.show('ТО запланировано', 'success'); }} />
      )}
      {modal === 'edit' && (
        <VehicleFormModal vehicle={v} onClose={() => setModal(null)}
          onSaved={(nv) => { setModal(null); setVehicle(nv); setRefreshKey((k) => k + 1); toast.show('Карточка сохранена', 'success'); }} />
      )}
      {modal === 'delete' && (
        <ConfirmModal title="Удалить технику?"
          text={`${v.plateNumber} будет удалена вместе с журналом пробега, историей ТО и уведомлениями.`}
          onClose={() => setModal(null)}
          onConfirm={async () => {
            try {
              await vehiclesApi.remove(v.id);
              toast.show(`${v.plateNumber} удалена`, 'success');
              navigate('/');
            } catch (e) {
              toast.error(e);
            }
          }} />
      )}
    </div>
  );
}

function Stat({ label, value, sub, tone }: { label: string; value: string; sub?: string; tone?: 'bad' }) {
  return (
    <div className={`stat panel ${tone === 'bad' ? 'stat--bad' : ''}`}>
      <span>{label}</span>
      <b>{value}</b>
      {sub && <small>{sub}</small>}
    </div>
  );
}

function MaintenanceTab({ vehicle, refreshKey, onChanged }: { vehicle: Vehicle; refreshKey: number; onChanged: () => void }) {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<Maintenance> | null>(null);
  const toast = useToast();

  useEffect(() => {
    vehiclesApi.maintenanceHistory(vehicle.id, { page, size: 8, sort: 'id,desc' }).then(setData).catch(toast.error);
  }, [vehicle.id, page, refreshKey, toast]);

  if (!data) return <Spinner light />;
  if (data.totalElements === 0) return <p className="muted-light center">Записей ТО пока нет</p>;
  return (
    <>
      <MaintenanceList items={data.content} showVehicle={false} currentMileageOf={() => vehicle.currentMileage} onChanged={onChanged} />
      {data.totalPages > 1 && <Pager page={page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}

function MileageTab({ vehicleId, refreshKey }: { vehicleId: number; refreshKey: number }) {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<MileageLog> | null>(null);
  const toast = useToast();

  useEffect(() => {
    vehiclesApi.mileageHistory(vehicleId, { page, size: 10 }).then(setData).catch(toast.error);
  }, [vehicleId, page, refreshKey, toast]);

  if (!data) return <Spinner light />;
  if (data.totalElements === 0) return <p className="muted-light center">Журнал пробега пуст</p>;

  const max = Math.max(...data.content.map((m) => m.mileage), 1);
  const min = Math.min(...data.content.map((m) => m.mileage));
  return (
    <>
      <table className="table">
        <thead>
          <tr><th>Дата</th><th>Пробег</th><th></th><th>Кто внёс</th><th>Комментарий</th></tr>
        </thead>
        <tbody>
          {data.content.map((m) => (
            <tr key={m.id}>
              <td>{fmtDateTime(m.recordedAt)}</td>
              <td className="num">{fmtKm(m.mileage)}</td>
              <td className="bar-cell">
                <span className="bar" style={{ width: `${max === min ? 100 : 15 + ((m.mileage - min) / (max - min)) * 85}%` }} />
              </td>
              <td>{m.recordedBy ?? '—'}</td>
              <td>{m.note ?? ''}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {data.totalPages > 1 && <Pager page={page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}

function ForecastTab({ vehicleId, refreshKey }: { vehicleId: number; refreshKey: number }) {
  const [f, setF] = useState<WearForecast | null>(null);
  const toast = useToast();

  useEffect(() => {
    forecastApi.byVehicle(vehicleId).then(setF).catch(toast.error);
  }, [vehicleId, refreshKey, toast]);

  if (!f) return <Spinner light />;
  return <ForecastDetails f={f} />;
}

export function ForecastDetails({ f }: { f: WearForecast }) {
  const color = RISK_COLOR[f.riskLevel];
  return (
    <div className="forecast">
      <div className="forecast__gauge">
        <WearMeter percent={f.wearPercent} color={color} />
        <span className="chip" style={{ background: color, color: '#222' }}>
          Риск: {RISK_LABEL[f.riskLevel]}
        </span>
      </div>
      <dl className="props props--grid">
        <dt>Износ по пробегу</dt><dd>{f.mileageWearPercent !== null ? `${f.mileageWearPercent}%` : '—'}</dd>
        <dt>Износ по времени</dt><dd>{f.timeWearPercent !== null ? `${f.timeWearPercent}%` : '—'}</dd>
        <dt>Нагрузка</dt><dd>{LOAD_LABEL[f.loadLevel]} (×{f.loadCoefficient})</dd>
        <dt>Средний пробег</dt>
        <dd>{f.avgDailyKm} км/сут{f.avgDailySource === 'NO_DATA' ? ' (мало данных)' : ''}</dd>
        <dt>Эффективная нагрузка</dt><dd>{f.effectiveDailyKm} км/сут</dd>
        <dt>После ТО</dt><dd>{fmtKm(f.kmSinceService)} · {f.daysSinceService} дн.</dd>
        <dt>Прогноз ТО</dt>
        <dd>{fmtDate(f.predictedServiceDate)}{f.daysUntilService !== null ? ` (через ${f.daysUntilService} дн.)` : ''}</dd>
        <dt>Пробег к ТО</dt><dd>{fmtKm(f.predictedMileageAtService)}</dd>
        <dt>По регламенту</dt><dd>{fmtDate(f.regulatoryServiceDate)} · {fmtKm(f.regulatoryServiceMileage)}</dd>
      </dl>
      <p className="forecast__rec">{f.recommendation}</p>
      {maintenanceHint(f)}
    </div>
  );
}

function maintenanceHint(f: WearForecast) {
  if (f.riskLevel !== 'CRITICAL' && f.riskLevel !== 'HIGH') return null;
  return <p className="muted-light small">Совет: запланируйте ТО заранее — кнопка «Запланировать ТО» выше.</p>;
}

export function WearMeter({ percent, color, size = 140 }: { percent: number; color: string; size?: number }) {
  const r = 52;
  const c = Math.PI * r; // полукруг
  const p = Math.min(percent, 100) / 100;
  return (
    <svg width={size} height={size * 0.62} viewBox="0 0 120 74" className="meter">
      <path d="M8 66 A52 52 0 0 1 112 66" fill="none" stroke="#777" strokeWidth="12" strokeLinecap="round" />
      <path d="M8 66 A52 52 0 0 1 112 66" fill="none" stroke={color} strokeWidth="12" strokeLinecap="round"
        strokeDasharray={`${c * p} ${c}`} />
      <text x="60" y="62" textAnchor="middle" fontSize="20" fontWeight="700" fill="#fff" fontFamily="Rubik, sans-serif">
        {Math.round(percent)}%
      </text>
    </svg>
  );
}

