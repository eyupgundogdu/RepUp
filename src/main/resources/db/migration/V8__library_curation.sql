-- Library clean-up: only "listed" exercises appear in the library, search, "similar" and the sitemap.
-- Set after every wger sync by LibraryCurationService (no image and no description, no muscle data,
-- cardio, or a duplicate name => not listed). duplicate_of_id points a duplicate to the copy we keep,
-- so old links redirect there.
ALTER TABLE exercise
    ADD COLUMN listed          BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN duplicate_of_id BIGINT REFERENCES exercise (id) ON DELETE SET NULL;
CREATE INDEX idx_exercise_listed_name ON exercise (listed, name);
