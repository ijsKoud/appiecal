# schedule service

Fetches a user's schedule from AH (using the AH login that the idp service keeps), stores it, and tells the caller what changed. Ported from `apps/schedule` in appiecal-legacy.

All routes need `Authorization: Bearer <token>` with the scope `klrnbk:appiecal`; the token subject is the app user id. Routes marked *service* also need the Authentik service-account scope. A period is `start-date` and `end-date`, ISO date-times with an offset (`2026-12-14T00:00:00+01:00`; send the `+` as `%2B`), at most 92 days.

| Route | What |
|---|---|
| `GET /v1/schedule/me` | The user's shifts as stored by the last sync. Nothing is fetched from AH. |
| `GET /v1/schedule/{userId}` | *service* The same for any user. |
| `POST /v1/sync/{userId}` | *service* Fetches the user's schedule from AH, stores it and returns it with what changed (see below). |
| `POST /v1/raw-request/raw-schedule` | The caller's shifts exactly as AH sends them. For exploring; nothing is stored. |
| `POST /v1/raw-request/formatted-schedule` | The caller's shifts as the sync reads them: activities attached, departments mapped. Nothing is stored. |

## Syncing

`POST /v1/sync/{userId}` asks the idp service for the user's AH token (with the caller's own token, so the caller must be a service account), asks AH for the shifts and for the activities of each store, and makes the stored shifts of that period equal to what AH said. The answer is one document:

```json
{ "shifts": [ ... every shift of the period now ... ], "created": 1, "updated": 0, "deleted": ["<id of a shift that is gone>"] }
```

A caller that mirrors the shifts elsewhere (the sync service writes calendar events) **writes every shift in `shifts` and removes the events of the ids in `deleted`**. That is safe to repeat, so a run that failed halfway is just run again; the old two-step "sync, then fetch what changed" is gone, because a failure between the two steps lost the change for good.

- A shift is told apart by its start and end. The same times keep the same `id` while store, departments and activities change in place, so the id can name a calendar event. AH gives shifts no id of its own. A shift AH moves is therefore a removed shift plus a new one.
- Nothing is stored when any part fails: half a schedule would look like removed shifts. AH being down is a `503`, an answer we cannot use a `502`.
- Two syncs of one user at the same moment: the database refuses the second one's duplicate shift and it answers `409`; try again.

## When the user has no working AH login

The idp service decides. Sync and the raw requests answer `409` with `application/problem+json` and a `code`:

| `code` | Meaning |
|---|---|
| `entra-not-linked` | The user never logged in to AH. |
| `entra-relink-required` | AH's login rejected the stored login. The user must log in again. |

An idp that is down is a `503`; one that refuses us a `502`.

## Configuration

| Env var | |
|---|---|
| `JDBC_URL` | Postgres, e.g. `jdbc:postgresql://host:5432/appiecal`. No user or password in it. |
| `DB_USER` / `DB_PASSWORD` | Postgres credentials. |
| `OIDC_ISSUER_URI` | Authentik issuer, `https://<host>/application/o/<slug>/` |
| `OIDC_AUDIENCE` | Client id tokens must be meant for |
| `IDP_URL` | Base url of the idp service. |
| `AH_URL` | AH's GraphQL gateway. Default `https://api-external.ah.technology`. |

The schema is managed by Flyway (`src/main/resources/db/migration`). Locally: `docker compose -f local/docker-compose.yaml up -d`, copy `local/.env.example`, export the values, run `./gradlew :apps:schedule:bootRun`.

## Deploying

1. Create a Postgres for the service and set the variables above on the deployment (homelab-gitops).
2. In Authentik, give the API the scope `klrnbk:appiecal` (renamed from `https://klrnbk.nl/projects/appiecal:use`). Whoever calls `POST /v1/sync/{userId}` needs a token as described in [service-tokens.md](service-tokens.md), with it.
3. The service forwards the caller's token to the idp service, so both must accept the same token: the same `OIDC_AUDIENCE`.
4. Flyway creates the schema on first start; the database only needs to exist.

Not tried against the real AH API: the client is tested against mocked responses written from the legacy queries. After deploying, link a user, call `formatted-schedule` and check the answer before relying on the sync.

## Differences from the legacy service
- `/v1/raw-request/*` was public and took any AH token as a query parameter; it now needs the app scope and uses the caller's own login.
- `POST /v1/sync/{userId}` returns the shifts as well as what changed. It returned only ids; callers had to fetch the shifts in a second call.
- The legacy diff called two shifts equal when *any* field matched (`||` instead of `&&`), so a changed store, department or activity was almost never noticed. Every field counts now.
- Activities are replaced as a whole when they change; the legacy code diffed them one by one although nothing refers to a single activity.
- A period is validated (forward, at most 92 days). Times are exchanged as instants with offsets, not local times.
- Departments are stored in one column; an AH department we do not know becomes `Unknown` instead of failing the sync.
- Flyway instead of `ddl-auto: update`; one new schema, old data is not migrated (the next sync fills it). Spring `RestClient` instead of Retrofit, one retry on AH server errors.
- Unauthenticated `X-Authorization` is replaced by the standard `Authorization` header.

## Known limits
- Daylight saving: AH sends local times with no offset. In the hour that repeats in October the first occurrence is assumed.
- A calendar event whose delete failed is not retried: the shift is gone from the store, so it is not in `deleted` the next time. The sync service logs such failures, but the event then has to be removed by hand.
- AH answering 401 for a token the idp thinks is valid is a `502`; refreshing the token and trying once more is not done.
