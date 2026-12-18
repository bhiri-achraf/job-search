-- "assessment" and not "test": a Java class called Test clashes with JUnit's @Test
CREATE TABLE assessment (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id       bigint       NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    created_by       bigint       REFERENCES users (id) ON DELETE SET NULL,
    title            varchar(200) NOT NULL,
    instructions     text,
    duration_minutes int          NOT NULL CHECK (duration_minutes BETWEEN 5 AND 480),
    pass_percent     numeric(5,2) NOT NULL DEFAULT 50 CHECK (pass_percent BETWEEN 0 AND 100),
    archived         boolean      NOT NULL DEFAULT false,
    lock_version     int          NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz
);

CREATE TABLE assessment_question (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    assessment_id bigint       NOT NULL REFERENCES assessment (id) ON DELETE CASCADE,
    position      int          NOT NULL CHECK (position > 0),
    type          varchar(20)  NOT NULL CHECK (type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'TEXT', 'CODING')),
    prompt        text         NOT NULL,
    points        numeric(6,2) NOT NULL DEFAULT 1 CHECK (points > 0),
    code_language varchar(30),                      -- only for CODING: java, python...
    starter_code  text,
    CONSTRAINT uq_question_position UNIQUE (assessment_id, position) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT chk_question_code CHECK (type = 'CODING' OR (code_language IS NULL AND starter_code IS NULL))
);

-- the choices of a SINGLE_CHOICE / MULTIPLE_CHOICE question
CREATE TABLE question_option (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question_id bigint       NOT NULL REFERENCES assessment_question (id) ON DELETE CASCADE,
    position    int          NOT NULL CHECK (position > 0),
    label       varchar(500) NOT NULL,
    is_correct  boolean      NOT NULL DEFAULT false,
    CONSTRAINT uq_option_position UNIQUE (question_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE INDEX idx_assessment_company ON assessment (company_id, archived);
