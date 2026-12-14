import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { notificationsApi } from '../api/endpoints';
import { fmtDateTime } from '../api/format';
import type { Notification, Page } from '../api/types';
import { Pager, Spinner } from '../components/Common';
import { useToast } from '../components/Toasts';
import { useLive } from '../live/LiveContext';

export function NotificationsPage() {
  const toast = useToast();
  const [activeOnly, setActiveOnly] = useState(true);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<Notification> | null>(null);

  const load = useCallback(() => {
    notificationsApi.list({ activeOnly, unreadOnly, page, size: 15 }).then(setData).catch(toast.error);
  }, [activeOnly, unreadOnly, page, toast]);
  useEffect(load, [load]);
  useLive((topic) => (topic === 'notifications' || topic === 'vehicles') && load());

  const markRead = async (n: Notification) => {
    try {
      await notificationsApi.markRead(n.id);
      load();
    } catch (e) {
      toast.error(e);
    }
  };

  const markAll = async () => {
    try {
      const r = await notificationsApi.markAllRead();
      toast.show(`Отмечено прочитанными: ${r.updated}`, 'success');
      load();
    } catch (e) {
      toast.error(e);
    }
  };

  return (
    <section className="panel">
      <div className="panel__head">
        <h2>Уведомления</h2>
        <div className="panel__tools">
          <label className="check"><input type="checkbox" checked={activeOnly} onChange={(e) => { setPage(0); setActiveOnly(e.target.checked); }} /> только активные</label>
          <label className="check"><input type="checkbox" checked={unreadOnly} onChange={(e) => { setPage(0); setUnreadOnly(e.target.checked); }} /> только непрочитанные</label>
          <button className="btn btn--sm btn--light" onClick={markAll}>Прочитать все</button>
        </div>
      </div>
      {!data ? (
        <Spinner light />
      ) : data.totalElements === 0 ? (
        <p className="muted-light center">Уведомлений нет</p>
      ) : (
        <>
          <ul className="nlist">
            {data.content.map((n) => (
              <li key={n.id} className={`nrow ${n.read ? '' : 'nrow--unread'} ${n.resolved ? 'nrow--resolved' : ''}`}>
                <span className="dot" style={{ background: n.resolved ? '#999' : n.type === 'OVERDUE' ? 'var(--red)' : 'var(--yellow)' }} />
                <div className="nrow__text">
                  <Link to={`/vehicles/${n.vehicleId}`}>{n.message}</Link>
                  <small>
                    {fmtDateTime(n.createdAt)}
                    {n.emailSent && ' · отправлено на email'}
                    {n.resolved && ` · закрыто ${fmtDateTime(n.resolvedAt)}`}
                  </small>
                </div>
                {!n.read && (
                  <button className="btn btn--sm btn--ghost" onClick={() => markRead(n)}>Прочитано</button>
                )}
              </li>
            ))}
          </ul>
          <Pager page={page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </section>
  );
}
