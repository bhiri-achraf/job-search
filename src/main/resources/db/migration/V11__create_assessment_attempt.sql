-- one try of the job's assessment, by one application
CREATE TABLE assessment_attempt (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id bigint       NOT NULL UNIQUE REFERENCES application (id) ON DELETE CASCADE,
    assessment_id  bigint       NOT NULL REFERENCES assessment (id) ON DELETE RESTRICT,
    status         varchar(20)  NOT NULL DEFAULT 'IN_PROGRESS'
        CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'GRADED', 'EXPIRED')),
    started_at     timestamptz  NOT NULL DEFAULT now(),
    deadline_at    timestamptz  NOT NULL,            -- started_at + duration: the timer lives on the server
    submitted_at   timestamptz,
    max_score      numeric(7,2) NOT NULL CHECK (max_score > 0),   -- sum of the points, copied at start
    auto_score     numeric(7,2),                     -- choice questions, computed on submit
    manual_score   numeric(7,2),                     -- text/coding, given by the recruiter
    total_score    numeric(7,2),
    passed         boolean,
    graded_by      bigint       REFERENCES users (id) ON DELETE SET NULL,
    graded_at      timestamptz,
    lock_version   int          NOT NULL DEFAULT 0,
    CONSTRAINT chk_attempt_deadline  CHECK (deadline_at > started_at),
    CONSTRAINT chk_attempt_submitted CHECK (status = 'IN_PROGRESS' OR status = 'EXPIRED' OR submitted_at IS NOT NULL),
    CONSTRAINT chk_attempt_graded    CHECK (status <> 'GRADED' OR (total_score IS NOT NULL AND passed IS NOT NULL)),
    CONSTRAINT chk_attempt_total     CHECK (total_score IS NULL OR total_score BETWEEN 0 AND max_score)
);

CREATE INDEX idx_attempt_assessment ON assessment_attempt (assessment_id);
CREATE INDEX idx_attempt_open       ON assessment_attempt (deadline_at) WHERE status = 'IN_PROGRESS';  -- expiry job

CREATE TABLE attempt_answer (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attempt_id     bigint       NOT NULL REFERENCES assessment_attempt (id) ON DELETE CASCADE,
    question_id    bigint       NOT NULL REFERENCES assessment_question (id) ON DELETE RESTRICT,
    text_answer    text,                             -- TEXT and CODING
    points_awarded numeric(6,2) CHECK (points_awarded >= 0),
    answered_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_answer_question UNIQUE (attempt_id, question_id)
);

-- the options ticked for a choice question
CREATE TABLE attempt_answer_option (
    answer_id bigint NOT NULL REFERENCES attempt_answer (id) ON DELETE CASCADE,
    option_id bigint NOT NULL REFERENCES question_option (id) ON DELETE RESTRICT,
    PRIMARY KEY (answer_id, option_id)
);
