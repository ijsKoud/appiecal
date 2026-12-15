-- Which calendar provider the account belongs to; every existing row is CalDAV.
ALTER TABLE calendar_credentials ADD COLUMN provider TEXT NOT NULL DEFAULT 'caldav';
