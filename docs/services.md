# Service reference

## `idp`
See [idp.md](idp.md): Azure Entra login, token storage and background refresh.

## `schedule`
See [schedule.md](schedule.md): fetching the schedule from AH, storing it and reporting changes.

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
See [sync.md](sync.md): writing the schedule to the calendar, on request and on a schedule.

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

