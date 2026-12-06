-- Workout logging (SPEC §7, FR-10..FR-15).
CREATE TABLE workout_session (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    program_day_id BIGINT REFERENCES program_day (id) ON DELETE SET NULL,
    day_name       VARCHAR(50) NOT NULL,      -- copied, so history still reads well if the programme changes
    started_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at    TIMESTAMPTZ,
    notes          VARCHAR(1000)
);
CREATE INDEX idx_workout_session_user_started ON workout_session (user_id, started_at DESC);

CREATE TABLE workout_set (
    id                   BIGSERIAL PRIMARY KEY,
    session_id           BIGINT        NOT NULL REFERENCES workout_session (id) ON DELETE CASCADE,
    training_exercise_id BIGINT        NOT NULL REFERENCES training_exercise (id),
    set_number           SMALLINT      NOT NULL CHECK (set_number BETWEEN 1 AND 20),
    weight_kg            NUMERIC(6, 2) NOT NULL CHECK (weight_kg >= 0),
    reps                 SMALLINT      NOT NULL CHECK (reps BETWEEN 0 AND 100),
    completed_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (session_id, training_exercise_id, set_number)
);
CREATE INDEX idx_workout_set_session ON workout_set (session_id);
CREATE INDEX idx_workout_set_exercise ON workout_set (training_exercise_id);
