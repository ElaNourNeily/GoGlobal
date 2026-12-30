-- Widen event JSON storage without deleting existing rows.
ALTER TABLE challenge_outbox MODIFY COLUMN payload TEXT NOT NULL;
