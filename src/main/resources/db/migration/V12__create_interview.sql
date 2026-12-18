CREATE TABLE interview (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    application_id    bigint       NOT NULL REFERENCES application (id) ON DELETE CASCADE,
    scheduled_by      bigint       REFERENCES users (id) ON DELETE SET NULL,
    interviewer_id    bigint       REFERENCES users (id) ON DELETE SET NULL,
    scheduled_at      timestamptz  NOT NULL,
    duration_minutes  int          NOT NULL DEFAULT 45 CHECK (duration_minutes BETWEEN 10 AND 480),
    mode              varchar(10)  NOT NULL CHECK (mode IN ('VIDEO', 'PHONE', 'ONSITE')),
    provider          varchar(20)  CHECK (provider IN ('GOOGLE_MEET', 'ZOOM', 'TEAMS', 'OTHER')),
    meeting_url       varchar(500),
    location          varchar(255),
    external_event_id varchar(255),                  -- id in Google Calendar / Zoom, once you call their API
    status            varchar(20)  NOT NULL DEFAULT 'SCHEDULED'
        CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    feedback          text,
    rating            smallint CHECK (rating BETWEEN 1 AND 5),
    lock_version      int          NOT NULL DEFAULT 0,
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz,
    CONSTRAINT chk_interview_video  CHECK (mode <> 'VIDEO'  OR (provider IS NOT NULL AND meeting_url IS NOT NULL)),
    CONSTRAINT chk_interview_onsite CHECK (mode <> 'ONSITE' OR location IS NOT NULL),
    CONSTRAINT chk_interview_rating CHECK (rating IS NULL OR status = 'COMPLETED')
);

CREATE INDEX idx_interview_application ON interview (application_id);
CREATE INDEX idx_interview_interviewer ON interview (interviewer_id, scheduled_at);   -- "my agenda" + overlap check
