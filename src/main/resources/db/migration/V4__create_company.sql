CREATE TABLE company (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         varchar(150) NOT NULL,
    slug         varchar(160) NOT NULL UNIQUE CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
    industry     varchar(100),
    size_range   varchar(20) CHECK (size_range IN ('1-10', '11-50', '51-200', '201-1000', '1000+')),
    website      varchar(255),
    address      varchar(255),
    about        text,
    logo_file_id bigint       REFERENCES stored_file (id) ON DELETE SET NULL,
    verified     boolean      NOT NULL DEFAULT false,   -- set by an admin
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz
);

-- which employer works for which company. user_id is the PK: one company per employer
CREATE TABLE company_member (
    user_id     bigint      PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    company_id  bigint      NOT NULL REFERENCES company (id) ON DELETE CASCADE,
    member_role varchar(20) NOT NULL DEFAULT 'RECRUITER' CHECK (member_role IN ('OWNER', 'RECRUITER')),
    job_title   varchar(100),
    joined_at   timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_company_member_company ON company_member (company_id);
