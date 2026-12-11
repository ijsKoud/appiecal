# API patterns

## REST layout
- Endpoints are versioned under `/v1/...`
- Controllers are intentionally thin and delegate to facades
- Most public handlers are annotated with Swagger metadata and a shared error bundle

## Security
- APIs expect `X-Authorization` with the `Bearer ` prefix
- Controllers typically use `@SecurityRequirement(name = "api-key")`
- Authorization checks are written with `@PreAuthorize("@scopes...")`
- `JwtAuthenticationToken` is the authenticated principal used inside handlers

Examples:
- `src/apps/calendar/src/main/kotlin/.../api/controller/CalendarController.kt`
- `src/apps/schedule/src/main/kotlin/.../api/controller/ScheduleController.kt`
- `src/apps/sync/src/main/kotlin/.../api/controller/SyncController.kt`
- `src/apps/idp/src/main/kotlin/.../api/controller/TokenController.kt`

## Error handling
The project standardizes API failures through `ApiException` and `GlobalControllerAdvice`.

- `ApiException` carries HTTP status, message, detail, and instance
- `GlobalControllerAdvice` returns `application/problem+json`
- Shared error examples live in `ErrorResponse` and `ErrorResponseAnnotations`

When adding new public error responses, update the example constant in `ErrorResponse` and the matching Swagger annotation in the same module.

## Shared response models
Common response/request models live in `packages/common/src/main/kotlin/.../shared/services/...` and are reused by app controllers and Retrofit clients.

Notable examples:
- `ScheduleResponse<T>`
- `ScheduleResponseShift<T>`
- `SyncStatusResponse`
- `CreateEventRequestBody`

## Swagger style
Controllers usually document responses inline with `@Operation`, `@ApiResponse`, `@Content`, `@Schema`, and `@ExampleObject`.
The repository also uses shared annotations such as `@BaseErrorResponses` to avoid repeating common error docs.

## Route-specific notes
- `schedule` exposes a service-account-only `/v1/schedule/{userId}` endpoint.
- `calendar` exposes `/v1/calendar/set` for linking a calendar URL and `/v1/calendar/active` for the active link.
- `sync` exposes manual sync plus automatic sync toggle/trigger/status endpoints.
- `idp` exposes access-token retrieval, forced refresh, and token revocation endpoints.

## External integrations
- `schedule` talks to the AH API and an IDP endpoint via Retrofit
- `calendar` talks to a CalDAV server via OkHttp
- `idp` talks to Azure Entra
- `sync` talks to schedule, calendar, and store services using Retrofit and shared DTOs

