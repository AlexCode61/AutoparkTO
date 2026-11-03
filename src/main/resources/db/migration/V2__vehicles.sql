-- Карточки техники
CREATE TABLE vehicles (
    id                    BIGSERIAL PRIMARY KEY,
    plate_number          VARCHAR(20)  NOT NULL,
    brand                 VARCHAR(60)  NOT NULL,
    model                 VARCHAR(60)  NOT NULL,
    vin                   VARCHAR(17),
    manufacture_year      INTEGER,
    commissioning_date    DATE,
    current_mileage       INTEGER      NOT NULL DEFAULT 0 CHECK (current_mileage >= 0),
    last_service_date     DATE,
    last_service_mileage  INTEGER      NOT NULL DEFAULT 0 CHECK (last_service_mileage >= 0),
    service_interval_km   INTEGER CHECK (service_interval_km > 0),
    service_interval_days INTEGER CHECK (service_interval_days > 0),
    load_level            VARCHAR(20)  NOT NULL DEFAULT 'NORMAL'
        CHECK (load_level IN ('LIGHT', 'NORMAL', 'HEAVY', 'SEVERE')),
    service_state         VARCHAR(20)  NOT NULL DEFAULT 'OK'
        CHECK (service_state IN ('OK', 'UPCOMING', 'OVERDUE')),
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_vehicles_interval CHECK (service_interval_km IS NOT NULL OR service_interval_days IS NOT NULL),
    CONSTRAINT ck_vehicles_service_mileage CHECK (last_service_mileage <= current_mileage)
);

CREATE UNIQUE INDEX ux_vehicles_plate ON vehicles (upper(plate_number));
CREATE UNIQUE INDEX ux_vehicles_vin ON vehicles (upper(vin)) WHERE vin IS NOT NULL;
CREATE INDEX ix_vehicles_service_state ON vehicles (service_state);

-- Журнал пробега (история + расчёт среднесуточной нагрузки)
CREATE TABLE mileage_logs (
    id          BIGSERIAL PRIMARY KEY,
    vehicle_id  BIGINT      NOT NULL REFERENCES vehicles (id) ON DELETE CASCADE,
    mileage     INTEGER     NOT NULL CHECK (mileage >= 0),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    recorded_by VARCHAR(50),
    note        VARCHAR(255)
);

CREATE INDEX ix_mileage_logs_vehicle_time ON mileage_logs (vehicle_id, recorded_at);
