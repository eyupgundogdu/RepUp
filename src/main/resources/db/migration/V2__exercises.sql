-- Exercise library copied from the wger API by WgerSyncService (SPEC §5, §7).
-- Rows are matched to wger by wger_id, so a re-sync updates them instead of duplicating.
CREATE TABLE muscle (
    id       BIGSERIAL PRIMARY KEY,
    wger_id  INTEGER      NOT NULL UNIQUE,
    name     VARCHAR(100) NOT NULL,
    slug     VARCHAR(100) NOT NULL,
    is_front BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE equipment (
    id      BIGSERIAL PRIMARY KEY,
    wger_id INTEGER      NOT NULL UNIQUE,
    name    VARCHAR(100) NOT NULL,
    slug    VARCHAR(100) NOT NULL
);

CREATE TABLE exercise_category (
    id      BIGSERIAL PRIMARY KEY,
    wger_id INTEGER      NOT NULL UNIQUE,
    name    VARCHAR(100) NOT NULL
);

CREATE TABLE exercise (
    id               BIGSERIAL PRIMARY KEY,
    wger_id          INTEGER      NOT NULL UNIQUE,
    slug             VARCHAR(160) NOT NULL UNIQUE,
    name             VARCHAR(150) NOT NULL,
    description_html TEXT,                       -- sanitised with jsoup before it is stored
    category_id      BIGINT REFERENCES exercise_category (id),
    image_url        VARCHAR(500),
    last_synced_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE exercise_muscle (
    exercise_id BIGINT  NOT NULL REFERENCES exercise (id) ON DELETE CASCADE,
    muscle_id   BIGINT  NOT NULL REFERENCES muscle (id),
    is_primary  BOOLEAN NOT NULL,
    PRIMARY KEY (exercise_id, muscle_id, is_primary)
);

CREATE TABLE exercise_equipment (
    exercise_id  BIGINT NOT NULL REFERENCES exercise (id) ON DELETE CASCADE,
    equipment_id BIGINT NOT NULL REFERENCES equipment (id),
    PRIMARY KEY (exercise_id, equipment_id)
);

CREATE INDEX idx_exercise_name ON exercise (lower(name));
CREATE INDEX idx_exercise_muscle_muscle ON exercise_muscle (muscle_id);
CREATE INDEX idx_exercise_equipment_equipment ON exercise_equipment (equipment_id);
