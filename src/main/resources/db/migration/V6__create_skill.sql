-- shared list, so "Java" on a CV and "Java" on a job are the same row (needed for matching)
CREATE TABLE skill (
    id   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(60) NOT NULL UNIQUE CHECK (name = lower(trim(name)))
);

CREATE TABLE candidate_skill (
    candidate_id bigint   NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    skill_id     bigint   NOT NULL REFERENCES skill (id) ON DELETE CASCADE,
    level        smallint NOT NULL DEFAULT 3 CHECK (level BETWEEN 1 AND 5),
    PRIMARY KEY (candidate_id, skill_id)
);

CREATE INDEX idx_candidate_skill_skill ON candidate_skill (skill_id);
