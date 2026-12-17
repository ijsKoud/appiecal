# AppieCal documentation

> These docs describe the old code in [appiecal-legacy](https://github.com/ijsKoud/appiecal-legacy); paths such as `src/` refer to that repository. Update them as services are ported; `calendar.md`, `idp.md`, `schedule.md` and `sync.md` already describe the ported services; [service-tokens.md](service-tokens.md) explains the tokens they use to call each other.

AppieCal is a Kotlin/Spring Boot monorepo built around four services under `src/apps`.
It uses Authentik as the cluster identity provider for service-to-service authentication.

- `idp` — Azure Entra login/token handling
- `schedule` — AH schedule ingestion and sync endpoints
- `calendar` — CalDAV credential storage and event management
- `sync` — orchestration layer that ties schedule, calendar, and store data together

Shared code lives in `src/packages`:

- `common` — shared DTOs, error models, and the Retrofit base client
- `spring` — app bootstrap annotation, global exception handling, Swagger/header helpers
- `security-idp` — JWT auth, scope handling, OpenID/JWKS, and auth filters

## Architecture
The codebase consistently follows `controller -> facade -> service -> client/repository`.
Controllers stay thin and mostly delegate to facades. Facades coordinate service logic. Services either use repositories or external clients.

Good examples:
- `src/apps/calendar/src/main/kotlin/.../api/controller/CalendarController.kt`
- `src/apps/calendar/src/main/kotlin/.../api/facade/CalendarFacade.kt`
- `src/apps/sync/src/main/kotlin/.../api/facade/SyncFacade.kt`
- `src/packages/common/src/main/kotlin/.../retrofit/RetrofitClient.kt`

## How the services fit together
- `schedule` exposes schedule data and sync endpoints.
- `calendar` stores CalDAV credentials, resolves CalDAV calendars, and writes `.ics` event files.
- `idp` manages Azure Entra authorization and token refresh/revocation.
- `sync` orchestrates a full sync: it fetches schedule changes, loads store metadata, and creates/deletes calendar events.

The sync flow starts in `SyncFacade.syncScheduleWithCalDav(...)` and calls:
1. `ScheduleService`
2. `StoreService`
3. `CalendarService`
4. external Retrofit/OkHttp clients

## API conventions
- REST endpoints live under `/v1/...`
- Controllers use `@SecurityRequirement(name = "api-key")`
- Authenticated handlers accept `JwtAuthenticationToken`
- Access checks use `@PreAuthorize("@scopes...")`
- Shared error responses come from `@BaseErrorResponses`
- Exceptions should be thrown as `ApiException` (or subclasses) so `GlobalControllerAdvice` can return `application/problem+json`

See:
- `src/packages/common/src/main/kotlin/.../responses/error/ErrorResponseAnnotations.kt`
- `src/packages/spring/src/main/kotlin/.../GlobalControllerAdvice.kt`
- `src/packages/security-idp/src/main/kotlin/.../config/SecurityConfiguration.kt`

## Authentication
The project uses a custom header-based auth scheme for user requests:
- Request header: `X-Authorization`
- Token prefix: `Bearer `

That header is resolved by `packages/security-idp` helpers and the `JwtAuthenticationFilter`. JWKS URLs and unauthenticated routes are configured per app in their `application.yml` files.

### Service-to-service authentication
When apps call each other in the cluster, they use M2M credentials issued by Authentik.

- The credentials are configured through `M2M_APPLICATION_*` environment variables in production.
- `sync` uses these credentials to fetch an M2M token via `OpenIdService` before calling `schedule`, `calendar`, and `store`.
- Local development uses the matching Authentik test application values from each app's `application-local.yml`.

## Shared models
Public request/response models are shared in `packages/common/src/main/kotlin/.../shared/services/...` so Retrofit clients and controllers use the same types. Examples include:
- `ScheduleResponse`
- `SyncStatusResponse`
- `CreateEventRequestBody`

If a public API model changes, update the Swagger example constants in the same module too.

## Configuration
Each app has `application.yml`, `application-local.yml`, and `application-prod.yml`.
Common patterns:
- Local Postgres: `jdbc:postgresql://localhost:5432/appiecal?user=postgres&password=postgres`
- Local ports: `schedule=8081`, `calendar=8082`, `sync=8083`
- Production uses env vars such as `JDBC_URL`, `JWKS_URL`, `IDP_ENCRYPTION_KEY`, and `M2M_APPLICATION_*`.
- `M2M_APPLICATION_*` is the Authentik-provided machine-to-machine identity used for app-to-app calls inside the cluster.

## Build and run
From `src/`:

```bash
./gradlew test
./gradlew :apps:schedule:bootJar
./gradlew :apps:calendar:bootJar
./gradlew :apps:idp:bootJar
./gradlew :apps:sync:bootJar
```

The root `Dockerfile` also builds from `src/` and expects `APP` and `VERSION` build args.

## Local development
Use the local Postgres container in `local/docker-compose.yaml`:

```bash
docker compose -f local/docker-compose.yaml up -d
```

Then run the desired app with the `local` profile.

## Related docs
- [`docs/architecture.md`](architecture.md)
- [`docs/development.md`](development.md)
- [`docs/services.md`](services.md)
- [`docs/api-patterns.md`](api-patterns.md)


