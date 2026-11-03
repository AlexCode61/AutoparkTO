-- Уведомления о приближении и наступлении срока ТО
CREATE TABLE notifications (
    id             BIGSERIAL PRIMARY KEY,
    vehicle_id     BIGINT       NOT NULL REFERENCES vehicles (id) ON DELETE CASCADE,
    maintenance_id BIGINT REFERENCES maintenance_records (id) ON DELETE SET NULL,
    type           VARCHAR(20)  NOT NULL CHECK (type IN ('UPCOMING', 'OVERDUE')),
    message        VARCHAR(500) NOT NULL,
    is_read        BOOLEAN      NOT NULL DEFAULT FALSE,
    resolved       BOOLEAN      NOT NULL DEFAULT FALSE,
    email_sent     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at    TIMESTAMPTZ
);

-- одно активное уведомление на технику и тип
CREATE UNIQUE INDEX ux_notifications_active
    ON notifications (vehicle_id, type) WHERE resolved = FALSE;
CREATE INDEX ix_notifications_feed ON notifications (resolved, is_read, created_at DESC);
