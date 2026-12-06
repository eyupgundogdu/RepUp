-- Muscle groups for each catalogue exercise, used by the weekly muscle heatmap and the
-- body diagram on exercise pages. Codes match the MuscleGroup enum; secondary muscles count half.
ALTER TABLE training_exercise
    ADD COLUMN primary_muscles   VARCHAR(200) NOT NULL DEFAULT '',
    ADD COLUMN secondary_muscles VARCHAR(200) NOT NULL DEFAULT '';

UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS,LOWER_BACK,ABS' WHERE slug = 'barbell-back-squat';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'leg-press';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'ABS' WHERE slug = 'goblet-squat';
UPDATE training_exercise SET primary_muscles = 'QUADS', secondary_muscles = 'GLUTES,ABS' WHERE slug = 'front-squat';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = '' WHERE slug = 'bodyweight-squat';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS,GLUTES', secondary_muscles = 'LOWER_BACK' WHERE slug = 'romanian-deadlift';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS,GLUTES,LOWER_BACK', secondary_muscles = 'QUADS,TRAPS,LATS' WHERE slug = 'deadlift';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS,GLUTES', secondary_muscles = 'LOWER_BACK' WHERE slug = 'dumbbell-romanian-deadlift';
UPDATE training_exercise SET primary_muscles = 'GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'hip-thrust';
UPDATE training_exercise SET primary_muscles = 'GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'glute-bridge';
UPDATE training_exercise SET primary_muscles = 'GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'single-leg-glute-bridge';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'dumbbell-walking-lunge';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'bulgarian-split-squat';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'dumbbell-step-up';
UPDATE training_exercise SET primary_muscles = 'QUADS,GLUTES', secondary_muscles = 'HAMSTRINGS' WHERE slug = 'reverse-lunge';
UPDATE training_exercise SET primary_muscles = 'CHEST', secondary_muscles = 'TRICEPS,SHOULDERS' WHERE slug = 'barbell-bench-press';
UPDATE training_exercise SET primary_muscles = 'CHEST', secondary_muscles = 'TRICEPS,SHOULDERS' WHERE slug = 'dumbbell-bench-press';
UPDATE training_exercise SET primary_muscles = 'CHEST,SHOULDERS', secondary_muscles = 'TRICEPS' WHERE slug = 'incline-dumbbell-press';
UPDATE training_exercise SET primary_muscles = 'CHEST', secondary_muscles = 'TRICEPS,SHOULDERS,ABS' WHERE slug = 'push-up';
UPDATE training_exercise SET primary_muscles = 'CHEST,SHOULDERS', secondary_muscles = 'TRICEPS' WHERE slug = 'decline-push-up';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS', secondary_muscles = 'TRICEPS,TRAPS' WHERE slug = 'overhead-press';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS', secondary_muscles = 'TRICEPS' WHERE slug = 'seated-dumbbell-shoulder-press';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS', secondary_muscles = 'TRICEPS' WHERE slug = 'pike-push-up';
UPDATE training_exercise SET primary_muscles = 'LATS,TRAPS', secondary_muscles = 'BICEPS,SHOULDERS' WHERE slug = 'seated-cable-row';
UPDATE training_exercise SET primary_muscles = 'LATS,TRAPS', secondary_muscles = 'BICEPS,LOWER_BACK,SHOULDERS' WHERE slug = 'barbell-row';
UPDATE training_exercise SET primary_muscles = 'LATS', secondary_muscles = 'TRAPS,BICEPS' WHERE slug = 'one-arm-dumbbell-row';
UPDATE training_exercise SET primary_muscles = 'LATS,TRAPS', secondary_muscles = 'BICEPS' WHERE slug = 'inverted-row';
UPDATE training_exercise SET primary_muscles = 'LATS', secondary_muscles = 'BICEPS' WHERE slug = 'lat-pulldown';
UPDATE training_exercise SET primary_muscles = 'LATS', secondary_muscles = 'BICEPS,TRAPS' WHERE slug = 'pull-up';
UPDATE training_exercise SET primary_muscles = 'LATS,BICEPS', secondary_muscles = 'TRAPS' WHERE slug = 'chin-up';
UPDATE training_exercise SET primary_muscles = 'LATS', secondary_muscles = 'CHEST' WHERE slug = 'dumbbell-pullover';
UPDATE training_exercise SET primary_muscles = 'CHEST', secondary_muscles = 'SHOULDERS' WHERE slug = 'cable-fly';
UPDATE training_exercise SET primary_muscles = 'CHEST', secondary_muscles = 'SHOULDERS' WHERE slug = 'dumbbell-fly';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS', secondary_muscles = 'TRAPS' WHERE slug = 'lateral-raise';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS,TRAPS', secondary_muscles = '' WHERE slug = 'face-pull';
UPDATE training_exercise SET primary_muscles = 'SHOULDERS', secondary_muscles = 'TRAPS' WHERE slug = 'reverse-dumbbell-fly';
UPDATE training_exercise SET primary_muscles = 'BICEPS', secondary_muscles = '' WHERE slug = 'barbell-curl';
UPDATE training_exercise SET primary_muscles = 'BICEPS', secondary_muscles = '' WHERE slug = 'dumbbell-curl';
UPDATE training_exercise SET primary_muscles = 'BICEPS', secondary_muscles = '' WHERE slug = 'hammer-curl';
UPDATE training_exercise SET primary_muscles = 'TRICEPS', secondary_muscles = '' WHERE slug = 'triceps-pushdown';
UPDATE training_exercise SET primary_muscles = 'TRICEPS', secondary_muscles = '' WHERE slug = 'overhead-dumbbell-triceps-extension';
UPDATE training_exercise SET primary_muscles = 'TRICEPS', secondary_muscles = 'CHEST,SHOULDERS' WHERE slug = 'bench-dip';
UPDATE training_exercise SET primary_muscles = 'QUADS', secondary_muscles = '' WHERE slug = 'leg-extension';
UPDATE training_exercise SET primary_muscles = 'QUADS', secondary_muscles = '' WHERE slug = 'sissy-squat';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS', secondary_muscles = 'CALVES' WHERE slug = 'lying-leg-curl';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS', secondary_muscles = '' WHERE slug = 'seated-leg-curl';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS', secondary_muscles = '' WHERE slug = 'nordic-hamstring-curl';
UPDATE training_exercise SET primary_muscles = 'HAMSTRINGS', secondary_muscles = '' WHERE slug = 'dumbbell-leg-curl';
UPDATE training_exercise SET primary_muscles = 'CALVES', secondary_muscles = '' WHERE slug = 'standing-calf-raise';
UPDATE training_exercise SET primary_muscles = 'CALVES', secondary_muscles = '' WHERE slug = 'dumbbell-calf-raise';
UPDATE training_exercise SET primary_muscles = 'CALVES', secondary_muscles = '' WHERE slug = 'single-leg-calf-raise';
UPDATE training_exercise SET primary_muscles = 'ABS', secondary_muscles = 'OBLIQUES' WHERE slug = 'cable-crunch';
UPDATE training_exercise SET primary_muscles = 'ABS', secondary_muscles = 'OBLIQUES' WHERE slug = 'hanging-leg-raise';
UPDATE training_exercise SET primary_muscles = 'ABS', secondary_muscles = '' WHERE slug = 'crunch';
UPDATE training_exercise SET primary_muscles = 'ABS', secondary_muscles = 'OBLIQUES' WHERE slug = 'dead-bug';

-- More choices for custom programmes (popular gym exercises missing from the first catalogue).
INSERT INTO training_exercise (slug, name, pattern, is_compound, min_level, fits_full_gym, fits_dumbbells,
                               fits_bodyweight, load_increment_kg, sort_order, wger_names,
                               primary_muscles, secondary_muscles) VALUES
('incline-barbell-bench-press', 'Incline Barbell Bench Press', 'HORIZONTAL_PUSH', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 2.5, 60, 'Incline Bench Press|Benchpress Incline|Incline Barbell Bench Press', 'CHEST,SHOULDERS', 'TRICEPS'),
('machine-chest-press', 'Machine Chest Press', 'HORIZONTAL_PUSH', TRUE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 70, 'Chest Press|Machine Chest Press', 'CHEST', 'TRICEPS,SHOULDERS'),
('arnold-press', 'Arnold Press', 'VERTICAL_PUSH', TRUE, 'INTERMEDIATE', TRUE, TRUE, FALSE, 1, 40, 'Arnold Press|Arnold Shoulder Press', 'SHOULDERS', 'TRICEPS'),
('t-bar-row', 'T-bar Row', 'HORIZONTAL_PULL', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 2.5, 50, 'T-Bar Row|T-bar Rowing', 'LATS,TRAPS', 'BICEPS,LOWER_BACK'),
('pec-deck', 'Pec Deck', 'CHEST_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 30, 'Butterfly|Pec Deck|Fly Machine', 'CHEST', 'SHOULDERS'),
('cable-lateral-raise', 'Cable Lateral Raise', 'SHOULDER_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 1.25, 40, 'Cable Lateral Raise|Lateral Raises on Cable', 'SHOULDERS', ''),
('preacher-curl', 'Preacher Curl', 'BICEPS', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 40, 'Preacher Curl|Biceps Curl on Preacher Bench', 'BICEPS', ''),
('cable-curl', 'Cable Curl', 'BICEPS', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 50, 'Cable Curl|Biceps Curl with Cable', 'BICEPS', ''),
('skull-crusher', 'Skull Crusher', 'TRICEPS', FALSE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 2.5, 40, 'Skull Crusher|Skullcrusher|French Press', 'TRICEPS', ''),
('parallel-bar-dip', 'Parallel Bar Dip', 'TRICEPS', TRUE, 'INTERMEDIATE', TRUE, FALSE, TRUE, 0, 50, 'Dips|Dip|Parallel Bar Dips', 'TRICEPS,CHEST', 'SHOULDERS'),
('hack-squat', 'Hack Squat', 'SQUAT', TRUE, 'INTERMEDIATE', TRUE, FALSE, FALSE, 5, 60, 'Hack Squat|Hack Squats', 'QUADS', 'GLUTES'),
('back-extension', 'Back Extension', 'HINGE', FALSE, 'BEGINNER', TRUE, FALSE, TRUE, 0, 60, 'Hyperextensions|Back Extension|Hyperextension', 'LOWER_BACK', 'GLUTES,HAMSTRINGS'),
('seated-calf-raise', 'Seated Calf Raise', 'CALVES', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 2.5, 40, 'Seated Calf Raise|Calf Raises Seated', 'CALVES', ''),
('plank', 'Plank', 'CORE', FALSE, 'BEGINNER', TRUE, TRUE, TRUE, 0, 50, 'Plank|Planks', 'ABS', 'OBLIQUES,SHOULDERS'),
('russian-twist', 'Russian Twist', 'CORE', FALSE, 'BEGINNER', TRUE, TRUE, TRUE, 0, 60, 'Russian Twist', 'OBLIQUES', 'ABS'),
('barbell-shrug', 'Barbell Shrug', 'SHOULDER_ISO', FALSE, 'BEGINNER', TRUE, FALSE, FALSE, 5, 50, 'Shrugs|Barbell Shrug|Shrug', 'TRAPS', '');
