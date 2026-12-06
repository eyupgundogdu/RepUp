-- Accounts and per-user settings (SPEC §7).
CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,   -- always stored lower-cased
    password_hash VARCHAR(100) NOT NULL,          -- BCrypt, never the plain password
    display_name  VARCHAR(60)  NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Onboarding answers and preferences. Filled in by onboarding; one row per user.
CREATE TABLE user_profile (
    id                   BIGSERIAL PRIMARY KEY,
    user_id              BIGINT      NOT NULL UNIQUE REFERENCES app_user (id) ON DELETE CASCADE,
    goal                 VARCHAR(20),
    level                VARCHAR(20),
    days_per_week        SMALLINT CHECK (days_per_week BETWEEN 2 AND 6),
    equipment_access     VARCHAR(20),
    theme                VARCHAR(10) NOT NULL DEFAULT 'SYSTEM',
    onboarding_completed BOOLEAN     NOT NULL DEFAULT FALSE
);
