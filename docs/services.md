# Service reference

## `idp`
Owns Azure Entra login, token refresh, and token revocation.

Important files:
- `src/apps/idp/src/main/kotlin/.../api/controller/TokenController.kt`
- `src/apps/idp/src/main/kotlin/.../api/facade/TokenFacade.kt`
- `src/apps/idp/src/main/kotlin/.../client/azure/AzureEntraClient.kt`
- `src/apps/idp/src/main/kotlin/.../api/service/AzureEntraService.kt`
- `src/apps/idp/src/main/kotlin/.../datasource/...`

Patterns:
- Controllers are `@RestController` classes under `/v1/token/` or `/v1/entra/...`.
- Authenticated handlers accept `JwtAuthenticationToken`.
- Service accounts can access extra endpoints via `@PreAuthorize("@scopes.isServiceAccount(authentication)")`.

## `schedule`
Owns schedule retrieval and schedule sync against the AH API.

Important files:
- `src/apps/schedule/src/main/kotlin/.../api/controller/ScheduleController.kt`
- `src/apps/schedule/src/main/kotlin/.../api/facade/ScheduleFacade.kt`
- `src/apps/schedule/src/main/kotlin/.../api/service/SyncService.kt`
- `src/apps/schedule/src/main/kotlin/.../clients/gql/GqlClient.kt`
- `src/apps/schedule/src/main/kotlin/.../clients/idp/IdpClient.kt`

Notable behavior:
- `/v1/raw-request/*` is explicitly unauthenticated in config.
- `SyncService` converts DB/API shifts into CRUD buckets and emits `SyncStatusResponse`.

## `calendar`
Owns CalDAV state and event writing.

Important files:
- `src/apps/calendar/src/main/kotlin/.../api/controller/CalendarController.kt`
- `src/apps/calendar/src/main/kotlin/.../api/facade/CalendarFacade.kt`
- `src/apps/calendar/src/main/kotlin/.../api/service/CalendarCredentialsService.kt`
- `src/apps/calendar/src/main/kotlin/.../api/service/CaldavService.kt`
- `src/apps/calendar/src/main/kotlin/.../clients/caldav/CaldavClient.kt`

Notable behavior:
- Uses CalDAV `PROPFIND`, `DELETE`, and `PUT` calls.
- CalDAV credentials are encrypted before persistence.
- Event files are written with a `.ics` suffix.

## `sync`
Owns orchestration across services.

Important files:
- `src/apps/sync/src/main/kotlin/.../api/controller/SyncController.kt`
- `src/apps/sync/src/main/kotlin/.../api/facade/SyncFacade.kt`
- `src/apps/sync/src/main/kotlin/.../api/service/ScheduleService.kt`
- `src/apps/sync/src/main/kotlin/.../api/service/CalendarService.kt`
- `src/apps/sync/src/main/kotlin/.../api/service/StoreService.kt`
- `src/apps/sync/src/main/kotlin/.../clients/*`

Important flow:
1. fetch M2M token from `OpenIdService`
2. sync schedule via schedule client
3. fetch the post-sync schedule view
4. map store IDs to store metadata
5. delete and recreate calendar events

## Shared packages
### `packages/common`
Use this for DTOs and infrastructure shared by all apps.
Examples:
- `RetrofitClient`
- `ErrorResponse`
- `ScheduleResponse`
- `CreateEventRequestBody`

### `packages/spring`
Use this for Spring-wide defaults and helpers.
Examples:
- `@AppiecalSpringApplicationAnnotation`
- `GlobalControllerAdvice`
- `HeaderHelper.kt`

### `packages/security-idp`
Use this for auth, JWKS, and scope handling.
Examples:
- `SecurityConfiguration.kt`
- `JwtAuthenticationFilter.kt`
- `OpenIdService.kt`
- `JwtAuthenticationToken.kt`

