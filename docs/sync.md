# sync service

Keeps users' calendars in step with their AH schedule: asks the schedule service to fetch the schedule, then writes it to the calendar service as events. Ported from `apps/sync` in appiecal-legacy.

All routes need `Authorization: Bearer <token>` with the scope `klrnbk:appiecal`; the token subject is the app user id. Routes marked *service* also need the Authentik service-account scope.

| Route | What |
|---|---|
| `POST /v1/sync/manual` | Syncs the caller now: AH to schedule to calendar. |
| `POST /v1/sync/force-calendar-sync` | Writes the schedule stored by the last sync to the caller's calendar again. AH is not asked, so it works while the AH login does not. Removes nothing. |
| `GET /v1/sync/automatic` | `{ "enabled": true }`: whether the scheduled sync includes the caller. Off until switched on. |
| `PUT /v1/sync/automatic` | Body `{ "enabled": true }`. |
| `POST /v1/sync/users/{userId}` | *service* Syncs any user. |
| `POST /v1/sync/automatic/trigger` | *service* Syncs everyone who has the scheduled sync on. For the CronJob. |

Gone since legacy: the public store debug route, and the `?state=` form of switching the scheduled sync.

## What a sync does

The window is the current week from Monday 00:00 (Europe/Amsterdam) and the three weeks after it.

1. The schedule service fetches the shifts from AH and stores them; it answers with every shift of the window and the ids of shifts that are gone.
2. Every shift is written to the calendar as an event named after the shift id. The calendar replaces an event with the same id, so repeating is harmless and a changed shift updates in place.
3. Last, the events of gone shifts are removed, and of shifts that became a full-day absence (AH books leave as a shift; it gets no event).

Failure handling:

- One event failing does not stop the others, but then **nothing is removed** and the run answers `502`. The next run writes everything again.
- The schedule or calendar service being down stops the run at once (`503`). Server errors are retried once first.
- A user who has to act first is a `409` with a `code`, not an error of ours:

| `code` | Meaning |
|---|---|
| `entra-not-linked`, `entra-relink-required` | The user has no working AH login (from the idp service). |
| `calendar-not-linked` | No calendar linked. |
| `calendar-not-ready` | A calendar is linked but none is selected, or the link has to be made again. |
| `calendar-rejected` | The calendar server refused the credentials or the event. |

- A store AH cannot describe (down, refusing, unknown) does not hold anything up: the event gets the title `Shift at store <id>` and no location. Store details are cached in memory for 24 hours (a failure for 15 minutes).

## The scheduled sync

`POST /v1/sync/automatic/trigger` syncs every user who switched it on, one after the other, and answers per user:

```json
{ "synced": 2, "skipped": 1, "failed": 0, "users": [ { "userId": "...", "status": "skipped", "code": "entra-relink-required", "written": 0, "removed": 0 } ] }
```

One user failing never stops the others, and the call itself is a `200`. The result is logged. Users who are `skipped` are not an error: the front-end shows them what to do (`GET /v1/entra/status` on idp).

It runs synchronously, so give the CronJob a long enough deadline. It does not guard against two runs at once: use `concurrencyPolicy: Forbid`, and run a single replica of this service.

```yaml
apiVersion: batch/v1
kind: CronJob
spec:
  schedule: "*/30 * * * *"
  concurrencyPolicy: Forbid
  jobTemplate:
    spec:
      activeDeadlineSeconds: 900
      template:
        spec:
          restartPolicy: Never
          containers:
            - name: trigger
              image: curlimages/curl
              # TOKEN: a client-credentials token that asks for both scopes, see service-tokens.md
              args: ["-sf", "-X", "POST", "-H", "Authorization: Bearer $(TOKEN)", "http://sync/v1/sync/automatic/trigger"]
```

The CronJob gets its token as described in [service-tokens.md](service-tokens.md): it must ask for the scopes `klrnbk:appiecal` and `goauthentik.io/service-account`.

## Configuration

| Env var | |
|---|---|
| `JDBC_URL`, `DB_USER`, `DB_PASSWORD` | Postgres. No user or password in the url. |
| `OIDC_ISSUER_URI`, `OIDC_AUDIENCE` | Authentik issuer and the client id tokens must be meant for. |
| `OIDC_TOKEN_URI` | Authentik's token endpoint, e.g. `https://<host>/application/o/token/`. |
| `M2M_CLIENT_ID`, `M2M_CLIENT_SECRET` | This service's own Authentik service account, for calling schedule and calendar. |
| `SCHEDULE_URL`, `CALENDAR_URL` | Base urls of those services. |
| `AH_STORE_USER_AGENT`, `AH_STORE_CLIENT_VERSION` | Optional. What AH's store gateway wants to see; AH changes it from time to time, and a `502` from the store lookup in the logs with status 403 usually means these are outdated. |

The schema is managed by Flyway. Locally: copy `local/.env.example`, export it, run `./gradlew :apps:sync:bootRun`.

## Deploying

1. Create a Postgres for the service and set the variables above (homelab-gitops).
2. In Authentik: see [service-tokens.md](service-tokens.md) (`M2M_*`, the application bindings, and requesting both scopes).
3. The service forwards its token through schedule to idp, so all services must accept the same token: the same `OIDC_AUDIENCE`.
4. Add the CronJob above. Run one replica of sync.
5. Flyway creates the schema on first start.

## Known limits

- A failed removal is not retried: the shift is gone from the schedule, so no later run lists it again. The run answers `502` and logs the event id; remove it by hand.
- AH gives shifts no id, so a shift AH moves is a removed shift plus a new one (see [schedule.md](schedule.md)).
- Every scheduled run writes every shift of every user again, so the load grows with users times shifts. Fine for a handful of users.
- Not tried against the real AH, calendar or Authentik: the clients are tested against mocked answers. The AH store gateway blocked a plain request from the build machine, so its defaults for user agent and client version are unverified. After deploying, run a manual sync and read the logs.
