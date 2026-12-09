import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { forecastApi } from '../api/endpoints';
import { fmtDate } from '../api/format';
import { LOAD_LABEL, RISK_COLOR, RISK_LABEL } from '../api/labels';
import type { RiskLevel, WearForecast } from '../api/types';
import { Spinner } from '../components/Common';
import { Dropdown } from '../components/Dropdown';
import { Modal } from '../components/Modal';
import { useToast } from '../components/Toasts';
import { useLive } from '../live/LiveContext';
import { ForecastDetails } from './VehicleDetailPage';

export function ForecastPage() {
  const toast = useToast();
  const [minRisk, setMinRisk] = useState<RiskLevel | ''>('');
  const [items, setItems] = useState<WearForecast[] | null>(null);
  const [open, setOpen] = useState<WearForecast | null>(null);

  const load = useCallback(() => {
    forecastApi.all(minRisk || undefined).then(setItems).catch(toast.error);
  }, [minRisk, toast]);
  useEffect(load, [load]);
  useLive((topic) => topic === 'vehicles' && load());

  return (
    <section className="panel">
      <div className="panel__head">
        <h2>Прогноз износа парка</h2>
        <div className="panel__tools">
          <Dropdown
            label="Уровень риска"
            value={minRisk}
            onChange={setMinRisk}
            options={[
              { value: '', label: 'Все' },
              ...(['MEDIUM', 'HIGH', 'CRITICAL'] as RiskLevel[]).map((r) => ({ value: r, label: `${RISK_LABEL[r]} и выше` })),
            ]}
          />
        </div>
      </div>
      <p className="muted-light small">
        Износ учитывает нагрузку: эффективный пробег = пробег после ТО × коэффициент (лёгкая 0.85, нормальная 1.0,
        тяжёлая 1.3, экстремальная 1.6). Итог — максимум из износа по пробегу и по времени.
      </p>
      {!items ? (
        <Spinner light />
      ) : items.length === 0 ? (
        <p className="muted-light center">Нет данных</p>
      ) : (
        <ul className="wear-list">
          {items.map((f) => (
            <li key={f.vehicleId} onClick={() => setOpen(f)}>
              <div className="wear-list__name">
                <b>{f.plateNumber}</b>
                <span>{f.vehicleName} · {LOAD_LABEL[f.loadLevel]}</span>
              </div>
              <div className="wear-list__bar">
                <span style={{ width: `${Math.min(f.wearPercent, 100)}%`, background: RISK_COLOR[f.riskLevel] }} />
              </div>
              <b className="wear-list__pct" style={{ color: RISK_COLOR[f.riskLevel] }}>{f.wearPercent}%</b>
              <span className="wear-list__date">ТО: {fmtDate(f.predictedServiceDate)}</span>
            </li>
          ))}
        </ul>
      )}
      {open && (
        <Modal title={`${open.plateNumber} — ${open.vehicleName}`} onClose={() => setOpen(null)} wide
          footer={<Link className="btn btn--light" to={`/vehicles/${open.vehicleId}`}>Открыть карточку</Link>}>
          <ForecastDetails f={open} />
        </Modal>
      )}
    </section>
  );
}
