CREATE TABLE application (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    job_id       bigint       NOT NULL REFERENCES job (id) ON DELETE RESTRICT,
    candidate_id bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    -- the exact file sent: points to stored_file, so deleting the cv_document later doesn't change it
    cv_file_id   bigint       NOT NULL REFERENCES stored_file (id) ON DELETE RESTRICT,
    cover_letter text,
    status       varchar(20)  NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN (
                     'SUBMITTED', 'SHORTLISTED', 'ASSESSMENT', 'INTERVIEW', 'OFFER',
                     'HIRED', 'REJECTED', 'WITHDRAWN')),
    ai_status    varchar(10)  NOT NULL DEFAULT 'PENDING' CHECK (ai_status IN ('PENDING', 'DONE', 'FAILED', 'SKIPPED')),
    ai_score     numeric(5,2) CHECK (ai_score BETWEEN 0 AND 100),
    ai_breakdown jsonb,                              -- {"skills": 80, "experience": 60, "summary": "..."}
    ai_scored_at timestamptz,
    lock_version int          NOT NULL DEFAULT 0,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz,
    CONSTRAINT uq_application_job_candidate UNIQUE (job_id, candidate_id),   -- apply once per job
    CONSTRAINT chk_application_ai CHECK (ai_status <> 'DONE' OR (ai_score IS NOT NULL AND ai_scored_at IS NOT NULL))
);

CREATE INDEX idx_application_candidate ON application (candidate_id, created_at DESC);
CREATE INDEX idx_application_job       ON application (job_id, status, ai_score DESC);
CREATE INDEX idx_application_ai_todo   ON application (id) WHERE ai_status = 'PENDING';   -- the AI worker's queue

-- every status change, insert-only: gives the timeline of an application
CREATE TABLE application_status_history (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint      NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    from_status    varchar(20),                      -- null for the first row (SUBMITTED)
    to_status      varchar(20) NOT NULL,
    changed_by     bigint      REFERENCES users (id) ON DELETE SET NULL,
    note           text,                             -- reason, shown to the candidate
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_app_history_application ON application_status_history (application_id, id);

-- private notes of the recruiters, the candidate never sees them
CREATE TABLE application_note (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint      NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    author_id      bigint      REFERENCES users (id) ON DELETE SET NULL,
    body           text        NOT NULL CHECK (length(trim(body)) > 0),
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_application_note_application ON application_note (application_id, id);
