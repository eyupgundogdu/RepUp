-- FR-17: the user's own default rest times. NULL means "use the programme's default for my goal".
ALTER TABLE user_profile
    ADD COLUMN rest_compound_seconds  SMALLINT CHECK (rest_compound_seconds BETWEEN 30 AND 600),
    ADD COLUMN rest_isolation_seconds SMALLINT CHECK (rest_isolation_seconds BETWEEN 30 AND 600);
