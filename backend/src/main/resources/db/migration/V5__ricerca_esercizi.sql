CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_exercises_name_trgm ON exercises USING GIN (name gin_trgm_ops);