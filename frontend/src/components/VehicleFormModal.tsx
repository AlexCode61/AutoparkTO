import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { vehiclesApi } from '../api/endpoints';
import { LOAD_LABEL } from '../api/labels';
import type { LoadLevel, Vehicle, VehicleRequest } from '../api/types';
import { Field, Input, numOrNull, Select, strOrNull } from './Field';
import { Modal } from './Modal';
import { errorText } from './Toasts';

const s = (v: unknown) => (v === null || v === undefined ? '' : String(v));

/** Создание и редактирование карточки техники (ADMIN). */
export function VehicleFormModal({
  vehicle,
  onClose,
  onSaved,
}: {
  vehicle?: Vehicle;
  onClose: () => void;
  onSaved: (v: Vehicle) => void;
}) {
  const [f, setF] = useState({
    plateNumber: s(vehicle?.plateNumber),
    brand: s(vehicle?.brand),
    model: s(vehicle?.model),
    vin: s(vehicle?.vin),
    manufactureYear: s(vehicle?.manufactureYear),
    commissioningDate: s(vehicle?.commissioningDate),
    currentMileage: s(vehicle?.currentMileage ?? 0),
    lastServiceDate: s(vehicle?.lastServiceDate),
    lastServiceMileage: s(vehicle?.lastServiceMileage),
    serviceIntervalKm: s(vehicle?.serviceIntervalKm ?? (vehicle ? '' : 10000)),
    serviceIntervalDays: s(vehicle?.serviceIntervalDays ?? (vehicle ? '' : 365)),
    loadLevel: (vehicle?.loadLevel ?? 'NORMAL') as LoadLevel,
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [general, setGeneral] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const set = (k: keyof typeof f) => (e: { target: { value: string } }) => setF({ ...f, [k]: e.target.value });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setErrors({});
    setGeneral(null);
    const body: VehicleRequest = {
      plateNumber: f.plateNumber.trim(),
      brand: f.brand.trim(),
      model: f.model.trim(),
      vin: strOrNull(f.vin),
      manufactureYear: numOrNull(f.manufactureYear),
      commissioningDate: strOrNull(f.commissioningDate),
      currentMileage: numOrNull(f.currentMileage) ?? 0,
      lastServiceDate: strOrNull(f.lastServiceDate),
      lastServiceMileage: numOrNull(f.lastServiceMileage),
      serviceIntervalKm: numOrNull(f.serviceIntervalKm),
      serviceIntervalDays: numOrNull(f.serviceIntervalDays),
      loadLevel: f.loadLevel,
    };
    if (body.serviceIntervalKm === null && body.serviceIntervalDays === null) {
      setGeneral('Укажите хотя бы один интервал ТО: по км или по дням');
      return;
    }
    setBusy(true);
    try {
      const saved = vehicle ? await vehiclesApi.update(vehicle.id, body) : await vehiclesApi.create(body);
      onSaved(saved);
    } catch (err) {
      if (err instanceof ApiError) {
        setErrors(err.fieldErrors);
        setGeneral(err.message);
      } else setGeneral(errorText(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal
      wide
      title={vehicle ? `Изменить ${vehicle.plateNumber}` : 'Новая техника'}
      onClose={onClose}
      footer={
        <>
          <button className="btn btn--ghost" type="button" onClick={onClose}>
            Отмена
          </button>
          <button className="btn btn--light" type="submit" form="vehicle-form" disabled={busy}>
            {busy ? 'Сохранение…' : 'Сохранить'}
          </button>
        </>
      }
    >
      <form id="vehicle-form" className="form-grid" onSubmit={submit}>
        <Field label="Госномер *" error={errors.plateNumber}>
          <Input value={f.plateNumber} onChange={set('plateNumber')} required maxLength={20} placeholder="А123ВС95" />
        </Field>
        <Field label="Марка *" error={errors.brand}>
          <Input value={f.brand} onChange={set('brand')} required maxLength={60} placeholder="Toyota" />
        </Field>
        <Field label="Модель *" error={errors.model}>
          <Input value={f.model} onChange={set('model')} required maxLength={60} placeholder="Mark II" />
        </Field>
        <Field label="VIN" error={errors.vin} hint="17 символов, без I, O, Q">
          <Input value={f.vin} onChange={set('vin')} maxLength={17} />
        </Field>
        <Field label="Год выпуска" error={errors.manufactureYear}>
          <Input type="number" min={1950} max={2100} value={f.manufactureYear} onChange={set('manufactureYear')} />
        </Field>
        <Field label="Начало эксплуатации" error={errors.commissioningDate}>
          <Input type="date" value={f.commissioningDate} onChange={set('commissioningDate')} />
        </Field>
        <Field label="Текущий пробег, км *" error={errors.currentMileage}>
          <Input type="number" min={0} value={f.currentMileage} onChange={set('currentMileage')} required />
        </Field>
        <Field label="Нагрузка" error={errors.loadLevel} hint="Влияет на прогноз износа">
          <Select value={f.loadLevel} onChange={set('loadLevel')}>
            {(Object.keys(LOAD_LABEL) as LoadLevel[]).map((l) => (
              <option key={l} value={l}>
                {LOAD_LABEL[l]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Дата последнего ТО" error={errors.lastServiceDate} hint="По умолчанию — начало эксплуатации">
          <Input type="date" value={f.lastServiceDate} onChange={set('lastServiceDate')} />
        </Field>
        <Field label="Пробег на последнем ТО, км" error={errors.lastServiceMileage} hint="По умолчанию — текущий">
          <Input type="number" min={0} value={f.lastServiceMileage} onChange={set('lastServiceMileage')} />
        </Field>
        <Field label="Интервал ТО, км" error={errors.serviceIntervalKm}>
          <Input type="number" min={1} value={f.serviceIntervalKm} onChange={set('serviceIntervalKm')} />
        </Field>
        <Field label="Интервал ТО, дней" error={errors.serviceIntervalDays}>
          <Input type="number" min={1} value={f.serviceIntervalDays} onChange={set('serviceIntervalDays')} />
        </Field>
      </form>
      {general && <div className="form-error">{general}</div>}
    </Modal>
  );
}
