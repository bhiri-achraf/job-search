CREATE TABLE users (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         varchar(255) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash varchar(255) NOT NULL,
    role          varchar(20)  NOT NULL DEFAULT 'CANDIDATE'
        CHECK (role IN ('CANDIDATE', 'EMPLOYER', 'ADMIN')),
    active        boolean      NOT NULL DEFAULT true,   -- admin can block an account
    last_login_at timestamptz,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz
);
