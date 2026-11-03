-- Пользователи системы (роли из ТЗ: администратор и диспетчер)
CREATE TABLE app_users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(150),
    email         VARCHAR(150),
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'DISPATCHER')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_app_users_username ON app_users (lower(username));
