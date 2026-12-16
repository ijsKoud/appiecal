CREATE TABLE entra_link (
    user_id           TEXT PRIMARY KEY,
    access_token      TEXT        NOT NULL, -- encrypted, see EncryptionHelper
    refresh_token     TEXT        NOT NULL, -- encrypted, see EncryptionHelper
    expires_at        TIMESTAMPTZ NOT NULL, -- of the access token
    state             TEXT        NOT NULL, -- LINKED, DEGRADED or NEEDS_RELINK
    last_error        TEXT,
    last_refreshed_at TIMESTAMPTZ
);
