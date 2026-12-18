-- 1-1 with users: the PK is also the FK (@MapsId in JPA)
CREATE TABLE candidate_profile (
    user_id       bigint       PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    full_name     varchar(150) NOT NULL,
    headline      varchar(200),                 -- "Java developer, 3 years"
    birthdate     date CHECK (birthdate > '1900-01-01'),
    location      varchar(150),
    phone         varchar(30),
    bio           text,
    photo_file_id bigint       REFERENCES stored_file (id) ON DELETE SET NULL,
    open_to_work  boolean      NOT NULL DEFAULT true,
    updated_at    timestamptz
);

CREATE TABLE education (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id   bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    degree         varchar(150) NOT NULL,
    field_of_study varchar(150),
    institution    varchar(150) NOT NULL,
    start_date     date,
    end_date       date,                          -- null = still studying
    CONSTRAINT chk_education_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date)
);

CREATE TABLE experience (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    job_title    varchar(150) NOT NULL,
    company_name varchar(150) NOT NULL,
    start_date   date         NOT NULL,
    end_date     date,                            -- null = current job
    description  text,
    CONSTRAINT chk_experience_dates CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE TABLE certification (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id    bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    name            varchar(150) NOT NULL,
    issuer          varchar(150) NOT NULL,
    issue_date      date,
    expiration_date date,
    credential_url  varchar(255),
    CONSTRAINT chk_certification_dates CHECK (expiration_date IS NULL OR issue_date IS NULL OR expiration_date >= issue_date)
);

CREATE INDEX idx_education_candidate     ON education (candidate_id);
CREATE INDEX idx_experience_candidate    ON experience (candidate_id);
CREATE INDEX idx_certification_candidate ON certification (candidate_id);
