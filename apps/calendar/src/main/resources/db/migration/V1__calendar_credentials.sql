CREATE TABLE calendar_credentials (
    id                    TEXT PRIMARY KEY,
    user_id               TEXT NOT NULL UNIQUE,
    auth_scope            TEXT NOT NULL,
    auth_token            TEXT NOT NULL, -- encrypted, see EncryptionHelper
    base_url              TEXT NOT NULL,
    principal_url         TEXT NOT NULL,
    calendar_home_set_url TEXT NOT NULL,
    calendar_url          TEXT
);
