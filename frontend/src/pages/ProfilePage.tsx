import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { maintenanceApi } from '../api/endpoints';
import { remainingText } from '../api/format';
import { ROLE_LABEL, STATE_COLOR, STATE_LONG } from '../api/labels';
import type { Vehicle } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { CarImage } from '../components/CarImage';
import { Pager, Spinner } from '../components/Common';
import { IconWrench } from '../components/Icons';
import { useLive } from '../live/LiveContext';

const PER_PAGE = 4;

export function ProfilePage() {
  const { user } = useAuth();
  const [items, setItems] = useState<Vehicle[] | null>(null);
  const [page, setPage] = useState(0);

  const load = useCallback(() => {
    maintenanceApi.upcoming().then(setItems).catch(() => setItems([]));
  }, []);
  useEffect(load, [load]);
  useLive((topic) => (topic === 'vehicles' || topic === 'maintenance') && load());

  if (!user) return null;
  const name = user.fullName || user.username;
  const initials = name
    .split(/\s+/)
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const totalPages = Math.max(1, Math.ceil((items?.length ?? 0) / PER_PAGE));
  const visible = (items ?? []).slice(page * PER_PAGE, page * PER_PAGE + PER_PAGE);

  return (
    <div className="profile">
      <aside className="profile__card panel">
        <div className="profile__photo">
          <div className="avatar">{initials}</div>
          <IconWrench size={64} className="profile__wrench" />
        </div>
        <div className="profile__name">
          <h1>{name}</h1>
          <p>{ROLE_LABEL[user.role]}</p>
          <p className="small">@{user.username}{user.email ? ` · ${user.email}` : ''}</p>
        </div>
      </aside>

      <section className="panel profile__list">
        <h2 className="center">Ближайшие ТО</h2>
        {!items ? (
          <Spinner light />
        ) : items.length === 0 ? (
          <p className="muted-light center">Вся техника в норме — ближайших ТО нет</p>
        ) : (
          <>
            <ul className="pills">
              {visible.map((v) => (
                <li key={v.id}>
                  <Link to={`/vehicles/${v.id}`} className="pill-row">
                    <CarImage id={v.id} plate={v.plateNumber} state={v.serviceState} className="pill-row__img" />
                    <span className="pill-row__plate">{v.plateNumber}</span>
                    <span className="pill-row__name">{v.brand} {v.model}</span>
                    <span className="pill-row__state" style={{ color: STATE_COLOR[v.serviceState] }}>
                      {STATE_LONG[v.serviceState]}
                    </span>
                    <span className="pill-row__rest">{remainingText(v.remainingKm, v.remainingDays)}</span>
                  </Link>
                </li>
              ))}
            </ul>
            <Pager page={Math.min(page, totalPages - 1)} totalPages={totalPages} onChange={setPage} />
          </>
        )}
      </section>
    </div>
  );
}
