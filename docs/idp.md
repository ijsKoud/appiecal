# idp service

Keeps each user's AH login (Azure Entra): stores the tokens encrypted, hands out a usable access token and renews tokens in the background, so nobody has to be logged in for the schedule to sync. Ported from `apps/idp` in appiecal-legacy.

All routes except `/v1/entra/start` need `Authorization: Bearer <token>` with the scope `klrnbk:appiecal`; the token subject is the app user id. Routes marked *service* also need the Authentik service-account scope.

| Route | What |
|---|---|
| `GET /v1/entra/start` | Public. The AH login page to send the user to. After login the browser lands on `ENTRA_REDIRECT_URI` with `?code=`. |
| `POST /v1/entra/end?code=` | Trades the code for tokens and links the user. Replaces an existing link. `400` if Entra does not accept the code. |
| `GET /v1/entra/status` | `{status, lastError, lastRefreshAt}`, see below. |
| `GET /v1/token/access-token/me` | A usable access token as plain text; refreshed first when it expires within a minute. |
| `POST /v1/token/force-refresh-token` | Refreshes now, even if the token is still valid. |
| `DELETE /v1/token/revoke-tokens` | Deletes the stored tokens (unlinks). `404` if there is no link. |
| `GET /v1/token/access-token/{userId}` | *service* The same for any user; this is how `schedule` fetches the AH token. |
| `POST /v1/token/refresh-expiring` | *service* Renews every token that expires within `APPIECAL_IDP_REFRESH_WINDOW`. Returns `{checked, failed, needsRelink}`. |

## Telling the front-end that something is wrong

`GET /v1/entra/status` is what the web app polls (or reads on page focus):

| `status` | Meaning | What the front-end does |
|---|---|---|
| `linked` | Works. | Nothing. |
| `not-linked` | Never logged in, or unlinked. | Offer the login. |
| `degraded` | The last refresh failed for a reason that may pass (Entra down, network). It is retried every run and clears by itself. `lastError` says why. | A temporary warning. |
| `needs-relink` | Entra rejected the refresh token (`invalid_grant`, or it needs interaction). Only a new login helps. | Ask the user to log in again. |

Any call that hits a dead login answers `409` with `application/problem+json` and `"code": "entra-relink-required"`, so `schedule` and `sync` can pass the reason on. A refresh that fails while the current token is still valid does not fail the call: the token is returned and the link is marked `degraded`. With an already expired token the answer is `503`.

## Refreshing in the background

Entra access tokens last about an hour. Something has to call `POST /v1/token/refresh-expiring` regularly; the service does not schedule it itself, so several replicas can never refresh the same token twice. Run it as a Kubernetes CronJob every 10 minutes, with a service-account token:

```yaml
schedule: "*/10 * * * *"
concurrencyPolicy: Forbid
```

The window defaults to 20 minutes (twice the interval), so one missed run costs nobody their token. A user failing never stops the others; each run logs `checked`, `failed` and `needsRelink`.

Entra rotates refresh tokens, so two refreshes of one link must never run at once. Every refresh takes a row lock (`SELECT ... FOR UPDATE`) and reads the link again inside it: a refresh that just finished elsewhere is not repeated. This holds across replicas.

## Configuration

| Env var | |
|---|---|
| `JDBC_URL` | Postgres, e.g. `jdbc:postgresql://host:5432/appiecal`. No user or password in it. |
| `DB_USER` / `DB_PASSWORD` | Postgres credentials. |
| `OIDC_ISSUER_URI` | Authentik issuer, `https://<host>/application/o/<slug>/` |
| `OIDC_AUDIENCE` | Client id tokens must be meant for |
| `APPIECAL_ENCRYPTION_KEY` | Base64 of 32 random bytes (`openssl rand -base64 32`). Encrypts both Entra tokens. The service does not start without it. Losing or changing it makes stored tokens unreadable: users get `entra-relink-required` and log in again. Generate a fresh key per service. |
| `ENTRA_REDIRECT_URI` | Where AH's login page sends the browser with the code. Default `http://localhost`: it must be a redirect uri the AH client is registered with. |
| `ENTRA_TENANT_ID`, `ENTRA_CLIENT_ID` | AH's public Entra client. The defaults are right unless AH changes them; there is no client secret. |
| `APPIECAL_IDP_REFRESH_WINDOW` | Refresh tokens that expire within this long. Default `20m`. |

The schema is managed by Flyway (`src/main/resources/db/migration`). Locally: `docker compose -f local/docker-compose.yaml up -d`, copy `local/.env.example`, export the values, run `./gradlew :apps:idp:bootRun`.

## Deploying

1. Create a Postgres for the service and set the variables above on the deployment (homelab-gitops). Generate `APPIECAL_ENCRYPTION_KEY` fresh.
2. In Authentik, give the API the scope `klrnbk:appiecal` (renamed from `https://klrnbk.nl/projects/appiecal:use`). `schedule` and the CronJob need a token with that scope and the service-account scope: see [service-tokens.md](service-tokens.md).
3. Add the CronJob above, calling `POST /v1/token/refresh-expiring` with the service account's token.
4. Flyway creates the schema on first start; the database only needs to exist.

Not tried against the real AH Entra tenant: the client is tested against mocked responses. Log in once after deploying, check `/v1/entra/status` and fetch a token before relying on it.

## Differences from the legacy service
- Tokens are encrypted with AES-GCM under a new key; old rows cannot be migrated (users log in again).
- `/v1/entra/status` is JSON with the states above, not `linked` text.
- A missing link is `404` (it was an empty `200` for `access-token/me`, `409` elsewhere); a dead login is `409` with `entra-relink-required`.
- Refresh failures are recorded on the link, and tokens are renewed in the background.
- The redirect uri comes from config; the legacy code used a hardcoded `http://localhost` in the code exchange.
- Spring's resource server replaces `security-idp`; the header is `Authorization`.
- Flyway instead of `ddl-auto: update`; Spring `RestClient` instead of Retrofit.

## Known limits
- The Entra call happens inside the database transaction that holds the row lock, so one connection is busy for the duration of that call (a few seconds at worst, with one retry). Fine at this scale.
- Two first-time links of the same user at the exact same moment: one of them fails with a 500 on the primary key; the retry works.
