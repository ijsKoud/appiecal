# Architecture

## Repository shape
AppieCal is a multi-module Gradle monorepo with the actual build under `src/`.

- `src/apps/idp`
- `src/apps/schedule`
- `src/apps/calendar`
- `src/apps/sync`
- `src/packages/common`
- `src/packages/spring`
- `src/packages/security-idp`

`src/settings.gradle.kts` includes all of these modules, and the root `Dockerfile` builds a specific app by passing `APP` and `VERSION`.

## Service boundaries
### `idp`
Owns Azure Entra integration, token exchange, and token revocation.
Key path: `src/apps/idp/src/main/kotlin/.../api/controller/TokenController.kt`

### `schedule`
Owns schedule retrieval and sync-related endpoints.
Key path: `src/apps/schedule/src/main/kotlin/.../api/controller/ScheduleController.kt`

### `calendar`
Owns CalDAV credential persistence and calendar event operations.
Key path: `src/apps/calendar/src/main/kotlin/.../api/controller/CalendarController.kt`

### `sync`
Owns cross-service orchestration.
Key path: `src/apps/sync/src/main/kotlin/.../api/facade/SyncFacade.kt`

## Request flow
The repo uses a predictable layering pattern:

`controller -> facade -> service -> client/repository`

Examples:
- `CalendarController -> CalendarFacade -> CalendarCredentialsService -> CalendarCredentialsRepository`
- `SyncController -> SyncFacade -> ScheduleService/CalendarService/StoreService -> Retrofit client`
- `TokenController -> TokenFacade -> AzureEntraService / AzureEntraUserIdpLinkService`

## Shared building blocks
### `packages/common`
Contains shared models and infrastructure:
- `ApiException`
- `ErrorResponse` + Swagger error annotations
- `RetrofitClient`
- shared schedule/calendar DTOs used by multiple services

### `packages/spring`
Contains shared Spring helpers:
- `@AppiecalSpringApplicationAnnotation`
- `GlobalControllerAdvice`
- Swagger/header helpers such as `HeaderHelper.kt`

### `packages/security-idp`
Contains auth-specific infrastructure:
- `JwtAuthenticationFilter`
- `SecurityConfiguration`
- `OpenIdService`
- scope helpers and constants

## Sync orchestration
`sync` is the clearest example of why the monorepo exists:
1. fetch the active sync window from calendar logic
2. fetch schedule changes
3. fetch store metadata for affected store IDs
4. delete removed CalDAV events
5. create/update new and changed events

The central entry point is `SyncFacade.syncScheduleWithCalDav(...)`.

## CalDAV behavior
The calendar service expects CalDAV responses to resolve:
- principal URL
- calendar-home-set URL
- calendar list entries

Event files are written as `*.ics`, and the service treats certain CalDAV HTTP failures as credential problems that should trigger re-linking.

## Security model
- API auth uses `X-Authorization: Bearer ...`
- JWKS URLs come from `appiecal.spring.security.authorization.jwks.uri`
- Unauthenticated routes are composed from per-app config plus `DEFAULT_UNAUTHENTICATED_ROUTES`
- `JwtAuthenticationToken` is the authenticated principal passed into app code

## Why the structure looks this way
The codebase separates reusable infrastructure (`packages/*`) from app-specific business logic (`apps/*`) so the same auth, error handling, and API model conventions can be reused by all services without duplicating wiring.

