-- AI scoring worker: how many times it tried to score this application (FAILED after 3)
ALTER TABLE application ADD COLUMN ai_attempts smallint NOT NULL DEFAULT 0 CHECK (ai_attempts >= 0);

-- public demo accounts (candidate@demo.com, employer@demo.com): read-only when app.demo.read-only=true
ALTER TABLE users ADD COLUMN demo boolean NOT NULL DEFAULT false;
