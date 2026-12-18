CREATE TABLE job_category (
    id   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(100) NOT NULL UNIQUE,
    slug varchar(110) NOT NULL UNIQUE
);

CREATE TABLE job (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    company_id       bigint       NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    created_by       bigint       REFERENCES users (id) ON DELETE SET NULL,
    category_id      bigint       REFERENCES job_category (id) ON DELETE SET NULL,
    assessment_id    bigint       REFERENCES assessment (id) ON DELETE SET NULL,  -- optional test for this job
    title            varchar(200) NOT NULL,
    description      text         NOT NULL,
    location         varchar(150),
    work_mode        varchar(10)  NOT NULL DEFAULT 'ONSITE' CHECK (work_mode IN ('ONSITE', 'HYBRID', 'REMOTE')),
    contract_type    varchar(20)  NOT NULL CHECK (contract_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP')),
    experience_level varchar(10)  CHECK (experience_level IN ('JUNIOR', 'MID', 'SENIOR', 'LEAD')),
    salary_min       int CHECK (salary_min >= 0),
    salary_max       int,
    currency         char(3)      NOT NULL DEFAULT 'TND',
    status           varchar(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    published_at     timestamptz,
    closes_at        timestamptz,                    -- deadline to apply, optional
    lock_version     int          NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz,
    CONSTRAINT chk_job_salary    CHECK (salary_max IS NULL OR salary_min IS NULL OR salary_max >= salary_min),
    CONSTRAINT chk_job_published CHECK (status = 'DRAFT' OR published_at IS NOT NULL)
);

CREATE TABLE job_skill (
    job_id   bigint  NOT NULL REFERENCES job (id) ON DELETE CASCADE,
    skill_id bigint  NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    required boolean NOT NULL DEFAULT true,          -- false = nice to have
    PRIMARY KEY (job_id, skill_id)
);

CREATE INDEX idx_job_public    ON job (status, published_at DESC);   -- public list, newest first
CREATE INDEX idx_job_company   ON job (company_id, status);
CREATE INDEX idx_job_category  ON job (category_id);
CREATE INDEX idx_job_skill_skill ON job_skill (skill_id);

-- candidates bookmark jobs
CREATE TABLE saved_job (
    candidate_id bigint      NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    job_id       bigint      NOT NULL REFERENCES job (id) ON DELETE CASCADE,
    created_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (candidate_id, job_id)
);
