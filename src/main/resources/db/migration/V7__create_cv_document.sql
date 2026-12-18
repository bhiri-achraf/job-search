-- a candidate can keep several CVs (EN, FR...) and pick one when applying
CREATE TABLE cv_document (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    candidate_id   bigint       NOT NULL REFERENCES candidate_profile (user_id) ON DELETE CASCADE,
    file_id        bigint       NOT NULL UNIQUE REFERENCES stored_file (id) ON DELETE RESTRICT,
    label          varchar(100) NOT NULL,          -- "CV English"
    is_default     boolean      NOT NULL DEFAULT false,
    extracted_text text,                           -- filled by PDFBox, read by the AI scoring
    created_at     timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_cv_document_candidate ON cv_document (candidate_id);

-- at most one default CV per candidate
CREATE UNIQUE INDEX uq_cv_document_default ON cv_document (candidate_id) WHERE is_default;
