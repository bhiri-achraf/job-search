CREATE TABLE notification (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       varchar(40)  NOT NULL CHECK (type IN (
                   'APPLICATION_RECEIVED', 'APPLICATION_STATUS_CHANGED',
                   'ASSESSMENT_ASSIGNED', 'ASSESSMENT_SUBMITTED',
                   'INTERVIEW_SCHEDULED', 'INTERVIEW_CANCELLED')),
    title      varchar(200) NOT NULL,
    link       varchar(255),                          -- front-end path, e.g. /applications/42
    read_at    timestamptz,
    created_at timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_user   ON notification (user_id, id DESC);
CREATE INDEX idx_notification_unread ON notification (user_id) WHERE read_at IS NULL;
