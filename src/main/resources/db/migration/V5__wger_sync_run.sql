-- Remembers finished wger syncs, so an interrupted first sync (e.g. a restart during a deploy)
-- is retried on the next start instead of waiting for the weekly run.
CREATE TABLE wger_sync_run (
    id          BIGSERIAL PRIMARY KEY,
    finished_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    saved       INTEGER     NOT NULL
);
