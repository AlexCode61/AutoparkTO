-- Схема базы данных «Автопарк-ТО» (SQLite)

CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    login         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role          TEXT NOT NULL CHECK (role IN ('admin', 'dispatcher'))
);

CREATE TABLE IF NOT EXISTS cars (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    plate            TEXT NOT NULL UNIQUE,                 -- государственный номер
    brand            TEXT NOT NULL,                        -- марка
    model            TEXT NOT NULL,                        -- модель
    vin              TEXT NOT NULL UNIQUE CHECK (length(vin) = 17),
    mileage          INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),  -- текущий пробег, км
    in_service_date  TEXT NOT NULL                         -- дата начала эксплуатации (ГГГГ-ММ-ДД)
);

-- План ТО: что и когда нужно сделать для автомобиля
CREATE TABLE IF NOT EXISTS maintenance_plans (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    car_id        INTEGER NOT NULL REFERENCES cars(id) ON DELETE CASCADE,
    work_name     TEXT NOT NULL,                           -- вид работ
    interval_km   INTEGER CHECK (interval_km IS NULL OR interval_km > 0),
    interval_days INTEGER CHECK (interval_days IS NULL OR interval_days > 0),
    last_date     TEXT,                                    -- дата последнего выполнения
    last_mileage  INTEGER,                                 -- пробег при последнем выполнении
    status        TEXT NOT NULL DEFAULT 'planned'
                  CHECK (status IN ('planned', 'in_progress', 'done'))
);

-- История обслуживания: выполненные работы
CREATE TABLE IF NOT EXISTS maintenance_records (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    car_id     INTEGER NOT NULL REFERENCES cars(id) ON DELETE CASCADE,
    done_date  TEXT NOT NULL,
    mileage    INTEGER NOT NULL CHECK (mileage >= 0),
    work_type  TEXT NOT NULL,
    comment    TEXT NOT NULL DEFAULT ''
);

-- Уведомления внутри приложения (электронная почта не используется)
CREATE TABLE IF NOT EXISTS notifications (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    car_id     INTEGER NOT NULL REFERENCES cars(id) ON DELETE CASCADE,
    plan_id    INTEGER REFERENCES maintenance_plans(id) ON DELETE CASCADE,
    kind       TEXT NOT NULL CHECK (kind IN ('soon', 'overdue')),
    message    TEXT NOT NULL,
    created_at TEXT NOT NULL,
    is_read    INTEGER NOT NULL DEFAULT 0
);
