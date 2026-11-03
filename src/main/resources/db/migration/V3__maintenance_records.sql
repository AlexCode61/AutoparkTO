-- Записи ТО: предстоящие (PLANNED / IN_PROGRESS) и журнал выполненных (DONE)
CREATE TABLE maintenance_records (
    id                BIGSERIAL PRIMARY KEY,
    vehicle_id        BIGINT       NOT NULL REFERENCES vehicles (id) ON DELETE CASCADE,
    status            VARCHAR(20)  NOT NULL CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'DONE', 'CANCELLED')),
    source            VARCHAR(20)  NOT NULL CHECK (source IN ('AUTO', 'MANUAL')),
    due_date          DATE,
    due_mileage       INTEGER CHECK (due_mileage >= 0),
    started_at        TIMESTAMPTZ,
    completed_date    DATE,
    completed_mileage INTEGER CHECK (completed_mileage >= 0),
    work_description  VARCHAR(500),
    comment           VARCHAR(2000),
    created_by        VARCHAR(50),
    completed_by      VARCHAR(50),
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_maintenance_done CHECK (
        status <> 'DONE' OR (completed_date IS NOT NULL AND completed_mileage IS NOT NULL))
);

-- не более одной активной записи ТО на единицу техники
CREATE UNIQUE INDEX ux_maintenance_active_per_vehicle
    ON maintenance_records (vehicle_id) WHERE status IN ('PLANNED', 'IN_PROGRESS');
CREATE INDEX ix_maintenance_vehicle ON maintenance_records (vehicle_id, id DESC);
CREATE INDEX ix_maintenance_status ON maintenance_records (status);
