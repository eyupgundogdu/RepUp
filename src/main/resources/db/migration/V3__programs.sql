-- Programme generator data (SPEC §7, §8).
--
-- training_exercise is our own curated catalogue (~50 well-known lifts) that the generator picks from.
-- It is tagged with a movement pattern, the equipment it needs and the minimum level.
-- It does NOT depend on wger ids: after each wger sync, exercise_id is linked to the library
-- by matching names (wger_names). So programmes work even if wger is unreachable.
CREATE TABLE training_exercise (
    id                BIGSERIAL PRIMARY KEY,
    slug              VARCHAR(80)  NOT NULL UNIQUE,
    name              VARCHAR(100) NOT NULL,
    pattern           VARCHAR(30)  NOT NULL,
    is_compound       BOOLEAN      NOT NULL,
    min_level         VARCHAR(20)  NOT NULL,
    fits_full_gym     BOOLEAN      NOT NULL,
    fits_dumbbells    BOOLEAN      NOT NULL,
    fits_bodyweight   BOOLEAN      NOT NULL,
    load_increment_kg NUMERIC(4, 2) NOT NULL,
    sort_order        INTEGER      NOT NULL,          -- preference within a pattern (compounds first)
    wger_names        VARCHAR(500) NOT NULL,          -- '|'-separated names to look for in the wger library
    exercise_id       BIGINT REFERENCES exercise (id) ON DELETE SET NULL
);

CREATE TABLE program (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    split_type    VARCHAR(30) NOT NULL,
    goal          VARCHAR(20) NOT NULL,
    level         VARCHAR(20) NOT NULL,
    days_per_week SMALLINT    NOT NULL,
    active        BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    archived_at   TIMESTAMPTZ
);
-- At most one active programme per user; old ones are archived, not deleted (FR-9).
CREATE UNIQUE INDEX uq_program_one_active ON program (user_id) WHERE active;

CREATE TABLE program_day (
    id         BIGSERIAL PRIMARY KEY,
    program_id BIGINT      NOT NULL REFERENCES program (id) ON DELETE CASCADE,
    day_index  SMALLINT    NOT NULL,
    name       VARCHAR(50) NOT NULL,
    UNIQUE (program_id, day_index)
);

CREATE TABLE program_exercise (
    id                   BIGSERIAL PRIMARY KEY,
    program_day_id       BIGINT   NOT NULL REFERENCES program_day (id) ON DELETE CASCADE,
    training_exercise_id BIGINT   NOT NULL REFERENCES training_exercise (id),
    position             SMALLINT NOT NULL,
    sets                 SMALLINT NOT NULL,
    rep_min              SMALLINT NOT NULL,
    rep_max              SMALLINT NOT NULL,
    rest_seconds         SMALLINT NOT NULL
);
CREATE INDEX idx_program_exercise_day ON program_exercise (program_day_id);

-- Columns: slug, name, pattern, compound, min_level, gym, dumbbells, bodyweight, increment, order, wger names
INSERT INTO training_exercise (slug, name, pattern, is_compound, min_level, fits_full_gym, fits_dumbbells,
                               fits_bodyweight, load_increment_kg, sort_order, wger_names) VALUES
('barbell-back-squat', 'Barbell Back Squat', 'SQUAT', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 10, 'Squats|Barbell Squat|Back Squat|Squat'),
('leg-press', 'Leg Press', 'SQUAT', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 20, 'Leg Press|Leg Presses'),
('goblet-squat', 'Goblet Squat', 'SQUAT', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2.5, 30, 'Goblet Squat|Goblet Squats'),
('front-squat', 'Front Squat', 'SQUAT', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 5, 40, 'Front Squats|Front Squat'),
('bodyweight-squat', 'Bodyweight Squat', 'SQUAT', TRUE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 50, 'Bodyweight Squat|Air Squat|Squat'),

('romanian-deadlift', 'Romanian Deadlift', 'HINGE', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 10, 'Romanian Deadlift|Stiff-legged Deadlifts'),
('deadlift', 'Deadlift', 'HINGE', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 5, 20, 'Deadlifts|Deadlift'),
('dumbbell-romanian-deadlift', 'Dumbbell Romanian Deadlift', 'HINGE', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2.5, 30, 'Dumbbell Romanian Deadlift|Romanian Deadlift'),
('hip-thrust', 'Barbell Hip Thrust', 'HINGE', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 40, 'Hip Thrust|Barbell Hip Thrust'),
('glute-bridge', 'Glute Bridge', 'HINGE', TRUE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 50, 'Glute Bridge|Hip Raise'),
('single-leg-glute-bridge', 'Single-leg Glute Bridge', 'HINGE', TRUE, 'INTERMEDIATE', FALSE, FALSE, TRUE, 0, 60, 'Single Leg Glute Bridge|Glute Bridge'),

('dumbbell-walking-lunge', 'Dumbbell Walking Lunge', 'LUNGE', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2.5, 10, 'Dumbbell Lunges Walking|Walking Lunges|Lunges'),
('bulgarian-split-squat', 'Bulgarian Split Squat', 'LUNGE', TRUE, 'INTERMEDIATE', TRUE, TRUE, FALSE, 2.5, 20, 'Bulgarian Split Squat|Split Squats'),
('dumbbell-step-up', 'Dumbbell Step-up', 'LUNGE', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2.5, 30, 'Step-ups|Dumbbell Step Up|Step Up'),
('reverse-lunge', 'Reverse Lunge', 'LUNGE', TRUE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 40, 'Reverse Lunge|Lunges'),

('barbell-bench-press', 'Barbell Bench Press', 'HORIZONTAL_PUSH', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Bench Press|Barbell Bench Press'),
('dumbbell-bench-press', 'Dumbbell Bench Press', 'HORIZONTAL_PUSH', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 20, 'Dumbbell Bench Press|Benchpress Dumbbells'),
('incline-dumbbell-press', 'Incline Dumbbell Press', 'HORIZONTAL_PUSH', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 30, 'Incline Dumbbell Press|Incline Dumbbell Bench Press'),
('push-up', 'Push-up', 'HORIZONTAL_PUSH', TRUE, 'BEGINNER', FALSE, TRUE, TRUE, 0, 40, 'Push-Ups|Push Up|Push-up'),
('decline-push-up', 'Decline Push-up', 'HORIZONTAL_PUSH', TRUE, 'INTERMEDIATE', FALSE, FALSE, TRUE, 0, 50, 'Decline Push-Ups|Decline Push Up'),

('overhead-press', 'Overhead Press', 'VERTICAL_PUSH', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Shoulder Press, Barbell|Overhead Press|Military Press'),
('seated-dumbbell-shoulder-press', 'Seated Dumbbell Shoulder Press', 'VERTICAL_PUSH', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 20, 'Shoulder Press, Dumbbells|Dumbbell Shoulder Press'),
('pike-push-up', 'Pike Push-up', 'VERTICAL_PUSH', TRUE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 30, 'Pike Push Ups|Pike Push-up'),

('seated-cable-row', 'Seated Cable Row', 'HORIZONTAL_PULL', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Seated Cable Rows|Cable Row'),
('barbell-row', 'Barbell Row', 'HORIZONTAL_PULL', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 2.5, 20, 'Bent Over Rowing|Barbell Row|Bent Over Row'),
('one-arm-dumbbell-row', 'One-arm Dumbbell Row', 'HORIZONTAL_PULL', TRUE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 30, 'Dumbbell Row|One Arm Dumbbell Row|Bent Over Dumbbell Rows'),
('inverted-row', 'Inverted Row', 'HORIZONTAL_PULL', TRUE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 40, 'Inverted Rows|Inverted Row'),

('lat-pulldown', 'Lat Pulldown', 'VERTICAL_PULL', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Lat Pull Down|Lat Pulldown|Wide-grip Lat Pulldown'),
('pull-up', 'Pull-up', 'VERTICAL_PULL', TRUE, 'INTERMEDIATE', TRUE, FALSE, TRUE, 0, 20, 'Pull-ups|Pull Up|Pull-up'),
('chin-up', 'Chin-up', 'VERTICAL_PULL', TRUE, 'BEGINNER', TRUE, FALSE, TRUE, 0, 30, 'Chin-ups|Chin Up|Chin-up'),
('dumbbell-pullover', 'Dumbbell Pullover', 'VERTICAL_PULL', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 40, 'Pullover|Dumbbell Pullover|Pullovers'),

('cable-fly', 'Cable Fly', 'CHEST_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Cable Fly|Cable Crossover|Fly With Cable'),
('dumbbell-fly', 'Dumbbell Fly', 'CHEST_ISO', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 20, 'Dumbbell Fly|Flys|Fly With Dumbbells'),

('lateral-raise', 'Dumbbell Lateral Raise', 'SHOULDER_ISO', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 1, 10, 'Lateral Raises|Lateral Raise|Side Lateral Raise'),
('face-pull', 'Face Pull', 'SHOULDER_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 20, 'Face Pull|Face Pulls'),
('reverse-dumbbell-fly', 'Reverse Dumbbell Fly', 'SHOULDER_ISO', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 1, 30, 'Reverse Fly|Reverse Flyes|Rear Delt Raise'),

('barbell-curl', 'Barbell Curl', 'BICEPS', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Biceps Curls With Barbell|Barbell Curl'),
('dumbbell-curl', 'Dumbbell Curl', 'BICEPS', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 1, 20, 'Biceps Curls With Dumbbell|Dumbbell Curl|Bicep Curl'),
('hammer-curl', 'Hammer Curl', 'BICEPS', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 1, 30, 'Hammercurls|Hammer Curls|Hammer Curl'),

('triceps-pushdown', 'Triceps Pushdown', 'TRICEPS', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Triceps Pushdown|Pushdown|Triceps Extensions on Cable'),
('overhead-dumbbell-triceps-extension', 'Overhead Dumbbell Triceps Extension', 'TRICEPS', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 1, 20, 'Overhead Triceps Extension|Triceps Extension|Dumbbell Triceps Extension'),
('bench-dip', 'Bench Dip', 'TRICEPS', FALSE, 'BEGINNER', FALSE, TRUE, TRUE, 0, 30, 'Bench Dips|Bench Dip|Dips Between Two Benches'),

('leg-extension', 'Leg Extension', 'QUADS_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Leg Extension|Leg Extensions'),
('sissy-squat', 'Sissy Squat', 'QUADS_ISO', FALSE, 'ADVANCED', FALSE, FALSE, TRUE, 0, 20, 'Sissy Squat|Sissy Squats'),

('lying-leg-curl', 'Lying Leg Curl', 'HAMSTRINGS_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Leg Curls (laying)|Lying Leg Curl|Leg Curl'),
('seated-leg-curl', 'Seated Leg Curl', 'HAMSTRINGS_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 20, 'Leg Curls (sitting)|Seated Leg Curl'),
('nordic-hamstring-curl', 'Nordic Hamstring Curl', 'HAMSTRINGS_ISO', FALSE, 'ADVANCED', FALSE, FALSE, TRUE, 0, 30, 'Nordic Curl|Nordic Hamstring Curl'),
('dumbbell-leg-curl', 'Dumbbell Leg Curl', 'HAMSTRINGS_ISO', FALSE, 'INTERMEDIATE', FALSE, TRUE, FALSE, 1, 40, 'Dumbbell Leg Curl'),

('standing-calf-raise', 'Standing Calf Raise', 'CALVES', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 10, 'Standing Calf Raises|Calf Raises|Calf Raise'),
('dumbbell-calf-raise', 'Dumbbell Calf Raise', 'CALVES', FALSE, 'BEGINNER', TRUE, TRUE, FALSE, 2, 20, 'Dumbbell Calf Raise|Calf Raises'),
('single-leg-calf-raise', 'Single-leg Calf Raise', 'CALVES', FALSE, 'BEGINNER', FALSE, FALSE, TRUE, 0, 30, 'Single Leg Calf Raise|Calf Raises'),

('cable-crunch', 'Cable Crunch', 'CORE', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 10, 'Cable Crunch|Kneeling Cable Crunch'),
('hanging-leg-raise', 'Hanging Leg Raise', 'CORE', FALSE, 'INTERMEDIATE', TRUE, FALSE, TRUE, 0, 20, 'Hanging Leg Raises|Leg Raises, Hanging'),
('crunch', 'Crunch', 'CORE', FALSE, 'BEGINNER', TRUE, TRUE, TRUE, 0, 30, 'Crunches|Crunch'),
('dead-bug', 'Dead Bug', 'CORE', FALSE, 'BEGINNER', TRUE, TRUE, TRUE, 0, 40, 'Dead Bug|Dead Bugs');
