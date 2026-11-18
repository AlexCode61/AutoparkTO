import { useEffect, useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { maintenanceApi, vehiclesApi } from '../api/endpoints';
import { fmtKm, todayIso } from '../api/format';
import type { Maintenance, MaintenanceStatus, Vehicle } from '../api/types';
import { Field, Input, numOrNull, Select, strOrNull, Textarea } from './Field';
import { Modal } from './Modal';
import { errorText } from './Toasts';

function useSubmit<T>(fn: () => Promise<T>, onDone: (r: T) => void) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const submit = async (e?: FormEvent) => {
    e?.preventDefault();
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      onDone(await fn());
    } catch (err) {
      setError(errorText(err));
      if (err instanceof ApiError) setFieldErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };
  return { busy, error, fieldErrors, submit };
}

function Footer({ onClose, busy, form, label }: { onClose: () => void; busy: boolean; form: string; label: string }) {
  return (
    <>
      <button className="btn btn--ghost" type="button" onClick={onClose}>
        Отмена
      </button>
      <button className="btn btn--light" type="submit" form={form} disabled={busy}>
        {busy ? 'Сохранение…' : label}
      </button>
    </>
  );
}

/** Ввод текущего пробега. */
export function MileageModal({ vehicle, onClose, onSaved }: { vehicle: Vehicle; onClose: () => void; onSaved: (v: Vehicle) => void }) {
  const [mileage, setMileage] = useState(String(vehicle.currentMileage));
  const [note, setNote] = useState('');
  const { busy, error, fieldErrors, submit } = useSubmit(
    () => vehiclesApi.updateMileage(vehicle.id, numOrNull(mileage) ?? 0, strOrNull(note) ?? undefined),
    onSaved,
  );
  return (
    <Modal title={`Пробег ${vehicle.plateNumber}`} onClose={onClose} footer={<Footer onClose={onClose} busy={busy} form="mileage-form" label="Сохранить" />}>
      <form id="mileage-form" className="form-col" onSubmit={submit}>
        <Field label="Новый пробег, км" error={fieldErrors.mileage} hint={`Текущий: ${fmtKm(vehicle.currentMileage)}. Пробег не может уменьшаться.`}>
          <Input type="number" min={vehicle.currentMileage} value={mileage} onChange={(e) => setMileage(e.target.value)} required autoFocus />
        </Field>
        <Field label="Комментарий" error={fieldErrors.note}>
          <Input value={note} onChange={(e) => setNote(e.target.value)} maxLength={255} placeholder="Показания одометра после рейса" />
        </Field>
      </form>
      {error && <div className="form-error">{error}</div>}
    </Modal>
  );
}

/** Внесение выполненного ТО (закрывает активную запись или создаёт новую). */
export function CompleteModal({
  vehicle,
  record,
  onClose,
  onSaved,
}: {
  vehicle: { id: number; plateNumber: string; currentMileage?: number };
  record?: Maintenance;
  onClose: () => void;
  onSaved: (m: Maintenance) => void;
}) {
  const today = todayIso();
  const [date, setDate] = useState(today);
  const [mileage, setMileage] = useState(vehicle.currentMileage !== undefined ? String(vehicle.currentMileage) : '');
  const [work, setWork] = useState(record?.workDescription ?? '');
  const [comment, setComment] = useState(record?.comment ?? '');
  const { busy, error, fieldErrors, submit } = useSubmit(
    () =>
      record
        ? maintenanceApi.changeStatus(record.id, {
            status: 'DONE',
            completedDate: date,
            completedMileage: numOrNull(mileage),
            workDescription: strOrNull(work),
            comment: strOrNull(comment),
          })
        : maintenanceApi.completed({
            vehicleId: vehicle.id,
            completedDate: date,
            completedMileage: numOrNull(mileage),
            workDescription: strOrNull(work),
            comment: strOrNull(comment),
          }),
    onSaved,
  );
  return (
    <Modal title={`Выполненное ТО — ${vehicle.plateNumber}`} onClose={onClose} footer={<Footer onClose={onClose} busy={busy} form="complete-form" label="ТО выполнено" />}>
      <form id="complete-form" className="form-col" onSubmit={submit}>
        <div className="form-row">
          <Field label="Дата выполнения" error={fieldErrors.completedDate}>
            <Input type="date" max={today} value={date} onChange={(e) => setDate(e.target.value)} required />
          </Field>
          <Field label="Пробег, км" error={fieldErrors.completedMileage} hint="Пусто — текущий пробег">
            <Input type="number" min={0} value={mileage} onChange={(e) => setMileage(e.target.value)} />
          </Field>
        </div>
        <Field label="Выполненные работы" error={fieldErrors.workDescription}>
          <Input value={work} onChange={(e) => setWork(e.target.value)} maxLength={500} placeholder="Замена масла, фильтров" />
        </Field>
        <Field label="Комментарий" error={fieldErrors.comment}>
          <Textarea value={comment} onChange={(e) => setComment(e.target.value)} maxLength={2000} />
        </Field>
        <p className="muted-light small">
          В карточке обновятся дата и пробег последнего ТО, сроки пересчитаются, уведомления закроются.
        </p>
      </form>
      {error && <div className="form-error">{error}</div>}
    </Modal>
  );
}

/** Ручное планирование ТО или изменение активной записи. */
export function PlanModal({
  vehicleId,
  record,
  onClose,
  onSaved,
}: {
  vehicleId?: number;
  record?: Maintenance;
  onClose: () => void;
  onSaved: (m: Maintenance) => void;
}) {
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [vid, setVid] = useState<string>(String(record?.vehicleId ?? vehicleId ?? ''));
  const [dueDate, setDueDate] = useState(record?.dueDate ?? '');
  const [dueMileage, setDueMileage] = useState(record?.dueMileage != null ? String(record.dueMileage) : '');
  const [work, setWork] = useState(record?.workDescription ?? '');
  const [comment, setComment] = useState(record?.comment ?? '');

  useEffect(() => {
    if (record || vehicleId) return;
    vehiclesApi.list({ size: 500, sort: 'plateNumber,asc' }).then((p) => setVehicles(p.content)).catch(() => undefined);
  }, [record, vehicleId]);

  const { busy, error, fieldErrors, submit } = useSubmit(
    () =>
      record
        ? maintenanceApi.update(record.id, {
            dueDate: strOrNull(dueDate),
            dueMileage: numOrNull(dueMileage),
            workDescription: strOrNull(work),
            comment: strOrNull(comment),
          })
        : maintenanceApi.plan({
            vehicleId: Number(vid),
            dueDate: strOrNull(dueDate),
            dueMileage: numOrNull(dueMileage),
            workDescription: strOrNull(work),
            comment: strOrNull(comment),
          }),
    onSaved,
  );

  return (
    <Modal
      title={record ? `ТО #${record.id} — ${record.vehiclePlateNumber}` : 'Запланировать ТО'}
      onClose={onClose}
      footer={<Footer onClose={onClose} busy={busy} form="plan-form" label={record ? 'Сохранить' : 'Запланировать'} />}
    >
      <form id="plan-form" className="form-col" onSubmit={submit}>
        {!record && !vehicleId && (
          <Field label="Техника *" error={fieldErrors.vehicleId}>
            <Select value={vid} onChange={(e) => setVid(e.target.value)} required>
              <option value="">— выберите —</option>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.plateNumber} — {v.brand} {v.model}
                </option>
              ))}
            </Select>
          </Field>
        )}
        <div className="form-row">
          <Field label="Плановая дата" error={fieldErrors.dueDate} hint={record ? undefined : 'Пусто — по интервалу'}>
            <Input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
          </Field>
          <Field label="Плановый пробег, км" error={fieldErrors.dueMileage} hint={record ? undefined : 'Пусто — по интервалу'}>
            <Input type="number" min={0} value={dueMileage} onChange={(e) => setDueMileage(e.target.value)} />
          </Field>
        </div>
        <Field label="Работы" error={fieldErrors.workDescription}>
          <Input value={work} onChange={(e) => setWork(e.target.value)} maxLength={500} placeholder="ТО-2: масло, фильтры, тормоза" />
        </Field>
        <Field label="Комментарий" error={fieldErrors.comment}>
          <Textarea value={comment} onChange={(e) => setComment(e.target.value)} maxLength={2000} />
        </Field>
      </form>
      {error && <div className="form-error">{error}</div>}
    </Modal>
  );
}

export const NEXT_STATUSES: Record<MaintenanceStatus, MaintenanceStatus[]> = {
  PLANNED: ['IN_PROGRESS', 'DONE', 'CANCELLED'],
  IN_PROGRESS: ['DONE', 'CANCELLED'],
  DONE: [],
  CANCELLED: [],
};
