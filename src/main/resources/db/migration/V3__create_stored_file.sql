-- every uploaded file (CV, photo, logo): the bytes are on disk, this row says where
CREATE TABLE stored_file (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id      bigint       NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    storage_key   varchar(255) NOT NULL UNIQUE,   -- random name on disk, never the user's file name
    original_name varchar(255) NOT NULL,
    content_type  varchar(100) NOT NULL,
    size_bytes    bigint       NOT NULL CHECK (size_bytes > 0),
    created_at    timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_stored_file_owner ON stored_file (owner_id);
