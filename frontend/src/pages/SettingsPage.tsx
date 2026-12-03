import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { usersApi } from '../api/endpoints';
import { fmtDate } from '../api/format';
import { ROLE_LABEL } from '../api/labels';
import type { Role, User } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { Spinner } from '../components/Common';
import { Field, Input, Select, strOrNull } from '../components/Field';
import { IconPlus } from '../components/Icons';
import { ConfirmModal, Modal } from '../components/Modal';
import { errorText, useToast } from '../components/Toasts';
import { useLiveStatus } from '../live/LiveContext';

export function SettingsPage() {
  const { user, isAdmin } = useAuth();
  const live = useLiveStatus();
  if (!user) return null;

  return (
    <div className="stack">
      <section className="panel">
        <h2>Учётная запись</h2>
        <dl className="props props--grid">
          <dt>Логин</dt><dd>{user.username}</dd>
          <dt>Имя</dt><dd>{user.fullName ?? '—'}</dd>
          <dt>Email</dt><dd>{user.email ?? '—'}</dd>
          <dt>Роль</dt><dd>{ROLE_LABEL[user.role]}</dd>
          <dt>Live-обновления</dt><dd>{live ? 'подключены' : 'нет подключения (данные обновляются при открытии страницы)'}</dd>
          <dt>Документация API</dt><dd><a className="link-light" href="/swagger-ui.html" target="_blank" rel="noreferrer">Swagger UI</a></dd>
        </dl>
        {!isAdmin && (
          <p className="muted-light small">Изменить имя, email или пароль может администратор.</p>
        )}
      </section>
      {isAdmin && <UsersAdmin currentId={user.id} />}
    </div>
  );
}

function UsersAdmin({ currentId }: { currentId: number }) {
  const toast = useToast();
  const { refresh } = useAuth();
  const [users, setUsers] = useState<User[] | null>(null);
  const [editing, setEditing] = useState<User | 'new' | null>(null);
  const [deleting, setDeleting] = useState<User | null>(null);

  const load = useCallback(() => {
    usersApi.list().then(setUsers).catch(toast.error);
  }, [toast]);
  useEffect(load, [load]);

  return (
    <section className="panel">
      <div className="panel__head">
        <h2>Пользователи</h2>
        <button className="btn btn--sm btn--light" onClick={() => setEditing('new')}>
          <IconPlus size={16} /> Добавить
        </button>
      </div>
      {!users ? (
        <Spinner light />
      ) : (
        <table className="table">
          <thead>
            <tr><th>Логин</th><th>Имя</th><th>Email</th><th>Роль</th><th>Статус</th><th>Создан</th><th></th></tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id} className={u.enabled ? '' : 'is-muted'}>
                <td>{u.username}{u.id === currentId && ' (вы)'}</td>
                <td>{u.fullName ?? '—'}</td>
                <td>{u.email ?? '—'}</td>
                <td>{ROLE_LABEL[u.role]}</td>
                <td>{u.enabled ? 'активен' : 'отключён'}</td>
                <td>{fmtDate(u.createdAt)}</td>
                <td className="actions">
                  <button className="btn btn--sm btn--ghost" onClick={() => setEditing(u)}>Изменить</button>
                  {u.id !== currentId && (
                    <button className="btn btn--sm btn--ghost danger" onClick={() => setDeleting(u)}>Удалить</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {editing && (
        <UserModal
          user={editing === 'new' ? undefined : editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            load();
            void refresh();
            toast.show('Пользователь сохранён', 'success');
          }}
        />
      )}
      {deleting && (
        <ConfirmModal
          title="Удалить пользователя?"
          text={`Учётная запись «${deleting.username}» будет удалена.`}
          onClose={() => setDeleting(null)}
          onConfirm={async () => {
            try {
              await usersApi.remove(deleting.id);
              setDeleting(null);
              load();
            } catch (e) {
              toast.error(e);
            }
          }}
        />
      )}
    </section>
  );
}

function UserModal({ user, onClose, onSaved }: { user?: User; onClose: () => void; onSaved: () => void }) {
  const [username, setUsername] = useState(user?.username ?? '');
  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [email, setEmail] = useState(user?.email ?? '');
  const [role, setRole] = useState<Role>(user?.role ?? 'DISPATCHER');
  const [enabled, setEnabled] = useState(user?.enabled ?? true);
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setErrors({});
    try {
      if (user) {
        await usersApi.update(user.id, {
          fullName: strOrNull(fullName),
          email: strOrNull(email),
          role,
          enabled,
          password: strOrNull(password),
        });
      } else {
        await usersApi.create({
          username: username.trim(),
          password,
          fullName: strOrNull(fullName) ?? undefined,
          email: strOrNull(email) ?? undefined,
          role,
        });
      }
      onSaved();
    } catch (err) {
      setError(errorText(err));
      if (err instanceof ApiError) setErrors(err.fieldErrors);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Modal
      title={user ? `Пользователь ${user.username}` : 'Новый пользователь'}
      onClose={onClose}
      footer={
        <>
          <button className="btn btn--ghost" onClick={onClose}>Отмена</button>
          <button className="btn btn--light" type="submit" form="user-form" disabled={busy}>Сохранить</button>
        </>
      }
    >
      <form id="user-form" className="form-col" onSubmit={submit}>
        {!user && (
          <Field label="Логин *" error={errors.username} hint="латиница, цифры, . _ -">
            <Input value={username} onChange={(e) => setUsername(e.target.value)} required minLength={3} maxLength={50} />
          </Field>
        )}
        <Field label="Имя" error={errors.fullName}>
          <Input value={fullName} onChange={(e) => setFullName(e.target.value)} maxLength={150} />
        </Field>
        <Field label="Email" error={errors.email} hint="Для email-уведомлений о сроках ТО">
          <Input type="email" value={email} onChange={(e) => setEmail(e.target.value)} maxLength={150} />
        </Field>
        <div className="form-row">
          <Field label="Роль" error={errors.role}>
            <Select value={role} onChange={(e) => setRole(e.target.value as Role)}>
              <option value="DISPATCHER">Диспетчер</option>
              <option value="ADMIN">Администратор</option>
            </Select>
          </Field>
          {user && (
            <Field label="Статус">
              <Select value={enabled ? '1' : '0'} onChange={(e) => setEnabled(e.target.value === '1')}>
                <option value="1">Активен</option>
                <option value="0">Отключён</option>
              </Select>
            </Field>
          )}
        </div>
        <Field label={user ? 'Новый пароль' : 'Пароль *'} error={errors.password} hint={user ? 'Пусто — не менять' : 'от 6 символов'}>
          <Input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
            required={!user} minLength={6} maxLength={72} autoComplete="new-password" />
        </Field>
      </form>
      {error && <div className="form-error">{error}</div>}
    </Modal>
  );
}
