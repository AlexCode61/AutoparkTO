import { useState } from 'react';
import { Link } from 'react-router-dom';
import { maintenanceApi } from '../api/endpoints';
import { fmtDate, fmtKm } from '../api/format';
import { STATUS_LABEL } from '../api/labels';
import type { Maintenance, MaintenanceStatus } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { CompleteModal, NEXT_STATUSES, PlanModal } from './MaintenanceModals';
import { ConfirmModal } from './Modal';
import { useToast } from './Toasts';

const STATUS_CLASS: Record<MaintenanceStatus, string> = {
  PLANNED: 'st-planned',
  IN_PROGRESS: 'st-progress',
  DONE: 'st-done',
  CANCELLED: 'st-cancelled',
};

export function StatusChip({ status }: { status: MaintenanceStatus }) {
  return <span className={`chip ${STATUS_CLASS[status]}`}>{STATUS_LABEL[status]}</span>;
}

/** Список записей ТО со сменой статусов (строки-«пилюли» как в макете). */
export function MaintenanceList({
  items,
  showVehicle = true,
  currentMileageOf,
  onChanged,
}: {
  items: Maintenance[];
  showVehicle?: boolean;
  currentMileageOf?: (m: Maintenance) => number | undefined;
  onChanged: () => void;
}) {
  const { isAdmin } = useAuth();
  const toast = useToast();
  const [completing, setCompleting] = useState<Maintenance | null>(null);
  const [editing, setEditing] = useState<Maintenance | null>(null);
  const [deleting, setDeleting] = useState<Maintenance | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);

  const change = async (m: Maintenance, status: MaintenanceStatus) => {
    if (status === 'DONE') {
      setCompleting(m);
      return;
    }
    setBusyId(m.id);
    try {
      await maintenanceApi.changeStatus(m.id, { status });
      toast.show(`ТО #${m.id}: ${STATUS_LABEL[status].toLowerCase()}`, 'success');
      onChanged();
    } catch (e) {
      toast.error(e);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <>
      <ul className="mlist">
        {items.map((m) => {
          const active = m.status === 'PLANNED' || m.status === 'IN_PROGRESS';
          return (
            <li key={m.id} className="mrow">
              <div className="mrow__main">
                <div className="mrow__title">
                  <StatusChip status={m.status} />
                  {showVehicle && (
                    <Link to={`/vehicles/${m.vehicleId}`} className="mrow__vehicle">
                      {m.vehiclePlateNumber} · {m.vehicleName}
                    </Link>
                  )}
                  <span className="mrow__id">#{m.id}{m.source === 'AUTO' ? ' · авто' : ''}</span>
                </div>
                <div className="mrow__work">{m.workDescription || '—'}</div>
                {m.comment && <div className="mrow__comment">{m.comment}</div>}
              </div>
              <div className="mrow__meta">
                {m.status === 'DONE' ? (
                  <>
                    <span>{fmtDate(m.completedDate)}</span>
                    <span>{fmtKm(m.completedMileage)}</span>
                    {m.completedBy && <small>{m.completedBy}</small>}
                  </>
                ) : (
                  <>
                    <span>до {fmtDate(m.dueDate)}</span>
                    <span>{fmtKm(m.dueMileage)}</span>
                  </>
                )}
              </div>
              <div className="mrow__actions">
                {NEXT_STATUSES[m.status].map((s) => (
                  <button
                    key={s}
                    className={`btn btn--sm ${s === 'DONE' ? 'btn--green' : s === 'CANCELLED' ? 'btn--ghost-dark' : 'btn--dark'}`}
                    disabled={busyId === m.id}
                    onClick={() => change(m, s)}
                  >
                    {s === 'IN_PROGRESS' ? 'Начать' : s === 'DONE' ? 'Выполнено' : 'Отменить'}
                  </button>
                ))}
                {active && (
                  <button className="btn btn--sm btn--ghost-dark" onClick={() => setEditing(m)}>
                    Изменить
                  </button>
                )}
                {isAdmin && (
                  <button className="btn btn--sm btn--ghost-dark danger" onClick={() => setDeleting(m)}>
                    Удалить
                  </button>
                )}
              </div>
            </li>
          );
        })}
      </ul>

      {completing && (
        <CompleteModal
          vehicle={{
            id: completing.vehicleId,
            plateNumber: completing.vehiclePlateNumber,
            currentMileage: currentMileageOf?.(completing),
          }}
          record={completing}
          onClose={() => setCompleting(null)}
          onSaved={() => {
            setCompleting(null);
            toast.show('ТО выполнено, сроки пересчитаны', 'success');
            onChanged();
          }}
        />
      )}
      {editing && (
        <PlanModal
          record={editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            onChanged();
          }}
        />
      )}
      {deleting && (
        <ConfirmModal
          title="Удалить запись ТО?"
          text={`Запись #${deleting.id} (${deleting.vehiclePlateNumber}) будет удалена без возможности восстановления.`}
          onClose={() => setDeleting(null)}
          onConfirm={async () => {
            try {
              await maintenanceApi.remove(deleting.id);
              setDeleting(null);
              onChanged();
            } catch (e) {
              toast.error(e);
            }
          }}
        />
      )}
    </>
  );
}
