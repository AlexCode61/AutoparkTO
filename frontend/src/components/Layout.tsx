import { useCallback, useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { notificationsApi } from '../api/endpoints';
import type { Notification } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useLive, useLiveStatus } from '../live/LiveContext';
import { IconBell, IconLogout, IconSettings, IconUser } from './Icons';
import { useToast } from './Toasts';

const NAV = [
  { to: '/', label: 'Парк', end: true },
  { to: '/maintenance', label: 'ТО' },
  { to: '/forecast', label: 'Прогноз' },
];

export function Layout() {
  const { user, logout } = useAuth();
  const live = useLiveStatus();
  const toast = useToast();
  const navigate = useNavigate();
  const [unread, setUnread] = useState(0);

  const loadCounters = useCallback(() => {
    notificationsApi.counters().then((c) => setUnread(c.unread)).catch(() => undefined);
  }, []);

  useEffect(loadCounters, [loadCounters]);

  useLive((topic, event) => {
    if (topic === 'notifications' && event.type === 'NOTIFICATION_CREATED') {
      const n = event.payload as Notification;
      toast.show(n.message, n.type === 'OVERDUE' ? 'error' : 'warning');
    }
    if (topic === 'notifications' || (topic === 'vehicles' && event.type === 'SERVICE_STATE_CHANGED')) {
      loadCounters();
    }
  });

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar__inner">
          <NavLink to="/" className="brand">
            <img src="/favicon.svg" alt="" width={30} height={30} />
            <span>Автопарк-ТО</span>
          </NavLink>

          <nav className="topbar__nav">
            {NAV.map((n) => (
              <NavLink key={n.to} to={n.to} end={n.end} className={({ isActive }) => `navlink ${isActive ? 'is-active' : ''}`}>
                {n.label}
              </NavLink>
            ))}
          </nav>

          <div className="topbar__right">
            <span className={`live-dot ${live ? 'is-on' : ''}`} title={live ? 'Live-обновления подключены' : 'Нет live-подключения'}>
              {live ? 'live' : 'offline'}
            </span>
            <NavLink to="/notifications" className="bell" aria-label="Уведомления">
              <IconBell />
              {unread > 0 && <b>{unread > 99 ? '99+' : unread}</b>}
            </NavLink>
            <div className="pill-nav">
              <NavLink to="/profile" className="pill-nav__item">
                <IconUser size={26} /> <span>Профиль</span>
              </NavLink>
              <NavLink to="/settings" className="pill-nav__item">
                <IconSettings size={24} /> <span>Настройки</span>
              </NavLink>
              <button
                className="pill-nav__item"
                onClick={() => {
                  logout();
                  navigate('/login');
                }}
                title={user ? `Выйти (${user.username})` : 'Выйти'}
              >
                <IconLogout size={24} /> <span>Выйти</span>
              </button>
            </div>
          </div>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </div>
  );
}
