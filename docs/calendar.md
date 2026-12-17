# calendar service

Stores a user's encrypted CalDAV credentials, lets them pick a calendar and writes events to it as `.ics` files. Ported from `apps/calendar` in appiecal-legacy.

All routes need `Authorization: Bearer <token>` with the scope `klrnbk:appiecal`; the token subject is the app user id. Event routes also need the Authentik service-account scope.

| Route | What |
|---|---|
| `POST /v1/credentials/link` | JSON `{baseUrl, authScope, authToken}` and an optional `provider` (default `caldav`). Checks the credentials by discovering the principal and calendar home, then stores them encrypted. Replaces an existing link. |
| `GET /v1/credentials/google/authorize` | Google only: the consent URL to open in the user's browser. |
| `GET /v1/credentials/google/callback` | Google only, public: where Google sends the browser. |
| `DELETE /v1/credentials/unlink` | Removes the credentials. |
| `GET /v1/credentials/status` | `linked` or `not-linked`. |
| `GET /v1/calendar/list` | Calendars on the server that accept events. |
| `POST /v1/calendar/set?href=` | Select the calendar for events; no `href` clears it. |
| `GET /v1/calendar/active` | Path of the selected calendar. |
| `POST /v1/events/{userId}` | Write an event as `<eventId>.ics` (service account only). |
| `DELETE /v1/events/{userId}/delete?event-id=` | Delete `<eventId>.ics` (service account only). |

Events are normal calendar events with `UID` = event id, so users see them in their calendar app, can edit them and add their own. Re-creating an event id overwrites it. Only files named after an event id we were given are ever deleted.

## Providers

Facades talk to a `CalendarProvider` (`api/service`), found by its `type` through `CalendarProviders`. The link stores the provider, so one deployment can mix backends. `caldav` and, when configured, `google` exist. To add one (Google, Microsoft Graph), implement the interface as a `@Service`; no facade or controller changes. Known limit: `CalendarFacade.set` still resolves a calendar href against the CalDAV home-set URL, which a non-CalDAV provider would have to replace.

## Google Calendar

Provider `google`, through the Google Calendar REST API. It is switched on by setting `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` (an OAuth client from the Google Cloud console, with the Calendar API enabled); without them `provider: google` is rejected as unknown.

Link with `{"provider": "google", "authToken": "<refresh token>"}`; `baseUrl` and `authScope` are not used. The refresh token needs the scopes `https://www.googleapis.com/auth/calendar.calendarlist.readonly` and `https://www.googleapis.com/auth/calendar.events`, and must have been issued to the configured client. It is stored encrypted like any other credential. The service trades it for short-lived access tokens, which it keeps in memory. A calendar href is the Google calendar id (`primary`, or an address), from `/v1/calendar/list`.

Events keep working like with CalDAV: creating an existing event id replaces it. Google only accepts lowercase base32hex ids, so our event id is encoded into one (`appiecal` + base32hex of the id); the user's own events are never touched.

### Linking through the browser

1. Register `GOOGLE_REDIRECT_URI` (the public URL of `/v1/credentials/google/callback`) as an authorized redirect URI of your OAuth client, and set it on the service.
2. The caller sends the user's token to `GET /v1/credentials/google/authorize` and gets `{"url": "https://accounts.google.com/..."}`; it opens that URL in the user's browser.
3. The user approves. Google sends the browser to the callback, which checks the signed `state` (it names the user, valid for 10 minutes), trades the code for a refresh token and links the account.
4. The browser lands on `GOOGLE_RETURN_URL` with `?google=linked` or `?google=error`. Without a return URL it shows a plain text message.

The callback is the one public route: Google calls it without a token. Linking by hand with a refresh token still works. Known limit: the state proves who started the flow, not who finishes it, so someone could get a victim to approve a flow they started; the result is the victim's calendar linked to the attacker's own app account. Acceptable for a single-user service; bind the state to a cookie before opening this up.

Apps in Google's testing mode get refresh tokens that expire after 7 days; publish the consent screen or accept re-linking weekly. Tested only against mocked Google responses.

## CalDAV compatibility

The service speaks standard CalDAV (RFC 4791) with discovery per RFC 6764, not an iCloud dialect. `baseUrl` can be the DAV root, a principal URL or just the domain: the principal is looked up there and, failing that, at `/.well-known/caldav`. The principal and calendar home may live on another host (iCloud does this). Same-host redirects are followed. `authScope` is the `Authorization` scheme (`Basic`, `Bearer`, ...) and `authToken` its value, so any server that accepts HTTP auth works.

It is tested against response shapes written from the specs, not against live servers. Known gaps: only HTTP-header auth (no OAuth flow or digest), and no check that a server supports `VEVENT` writes beyond listing the calendar.

## Configuration

| Env var | |
|---|---|
| `JDBC_URL` | Postgres, e.g. `jdbc:postgresql://host:5432/appiecal`. No user or password in it: drivers and pools log the URL. |
| `DB_USER` / `DB_PASSWORD` | Postgres credentials. |
| `OIDC_ISSUER_URI` | Authentik issuer, `https://<host>/application/o/<slug>/` |
| `OIDC_AUDIENCE` | Client id tokens must be meant for |
| `APPIECAL_ENCRYPTION_KEY` | Base64 of 32 random bytes (`openssl rand -base64 32`). The service does not start without it. Losing or changing it makes stored credentials unreadable; users must link again. |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | Optional. Enable the Google provider. |
| `GOOGLE_REDIRECT_URI` | Required with the Google provider: the public callback URL. |
| `GOOGLE_RETURN_URL` | Optional: where the browser goes after consent. |
| `APPIECAL_CALDAV_ALLOW_PRIVATE` | `true` allows CalDAV servers on private addresses and plain `http` (for local and homelab servers). Default `false`. |

CalDAV URLs must be `https`, and by default must not resolve to loopback, link-local or private addresses.

`docker compose -f local/docker-compose.yaml up -d` also starts Radicale, a throwaway CalDAV server, at `http://localhost:5232` (user `dev`, password `dev`; config in `local/radicale`, plain-text users, local use only). Create a calendar in it from any calendar app or the web UI at that URL, set `APPIECAL_CALDAV_ALLOW_PRIVATE=true`, and link with `baseUrl=http://localhost:5232/`, `authScope=Basic`, `authToken=$(printf 'dev:dev' | base64)`. `RadicaleIntegrationTest` does the same against a Testcontainers Radicale.

The schema is managed by Flyway (`src/main/resources/db/migration`). Locally: `docker compose -f local/docker-compose.yaml up -d`, copy `local/.env.example`, export the values, run `./gradlew :apps:calendar:bootRun`.

## Deploying

1. Set the variables from the table above on the deployment (homelab-gitops). Generate `APPIECAL_ENCRYPTION_KEY` fresh and keep it; the old local key was committed publicly and must not be reused.
2. In Authentik, give the calendar API the scope `klrnbk:appiecal` (renamed from the old scope). Every caller, such as `sync`, must request it (and the service-account scope: see [service-tokens.md](service-tokens.md)); event routes also need a service account token.
3. For Google: create an OAuth client in the Google Cloud console, enable the Google Calendar API, register `GOOGLE_REDIRECT_URI` as an authorized redirect URI, then set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` and `GOOGLE_REDIRECT_URI`.
4. Flyway creates the schema on first start; the database only needs to exist.

Verified so far: CalDAV against Radicale (`RadicaleIntegrationTest`) and Google against mocked responses. Not tried against real Google, iCloud, Nextcloud or Baïkal; link one account per provider after deploying and check it before relying on it.

## Differences from the legacy service
- Credentials go in a JSON body, not query params.
- Creating an event now needs the service account, like deleting.
- Spring's resource server replaces `security-idp`; the scope is `klrnbk:appiecal` and the header is `Authorization`.
- One credentials row per user (unique `user_id`), a new encryption key and format (old data cannot be migrated), Flyway instead of `ddl-auto: update`.
