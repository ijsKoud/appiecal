CREATE TABLE shift (
    id          TEXT PRIMARY KEY,
    user_id     TEXT        NOT NULL,
    store_id    TEXT        NOT NULL,
    start_date  TIMESTAMPTZ NOT NULL,
    end_date    TIMESTAMPTZ NOT NULL,
    departments TEXT        NOT NULL, -- comma separated ShiftDepartment names
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    -- A shift is told apart by when it is. This also stops two syncs of one user from both inserting the same new shift.
    CONSTRAINT shift_user_time UNIQUE (user_id, start_date, end_date)
);

CREATE INDEX shift_user_start ON shift (user_id, start_date);

CREATE TABLE shift_activity (
    id          TEXT PRIMARY KEY,
    shift_id    TEXT        NOT NULL REFERENCES shift (id) ON DELETE CASCADE,
    description TEXT        NOT NULL,
    start_date  TIMESTAMPTZ NOT NULL,
    end_date    TIMESTAMPTZ NOT NULL,
    department  TEXT        NOT NULL,
    time_code   TEXT        NOT NULL,
    paid        BOOLEAN     NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX shift_activity_shift ON shift_activity (shift_id);
