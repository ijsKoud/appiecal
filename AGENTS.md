# AppieCal agent guide

## Layout
- Services: `apps/{idp,schedule,calendar,sync}`, package `nl.klrnbk.daan.appiecal.apps.<app>`.
- Shared libraries go in `packages/<name>`; any directory there with a `build.gradle.kts` is picked up automatically.
- Build logic, workflows, `tools/` and the Dockerfile are synced from `kotlin-monorepo-template`. Change them there, not here.
- `./gradlew build` runs everything. Java 25, Spring Boot 4.
- PR titles must be Conventional Commits; they decide the version bump.

## Porting from the old code
The services are empty. The old Spring Boot 3 code is in https://github.com/ijsKoud/appiecal-legacy under `src/`, and `docs/` describes that code. Port one service at a time.

## Conventions to keep
- Request flow: `controller -> facade -> service -> client/repository`, in packages `api/{controller,facade,service,models}`, `clients`, `datasource`, `helpers`, one class per file.
- Controllers are thin, under `/v1/...`, with `@PreAuthorize("hasAuthority('SCOPE_klrnbk:appiecal')")`. Auth and Swagger come from `packages/security` and `packages/spring`.
- `authentication.name` (the token subject) is the app user id passed into facades.
- Auth header is `Authorization` with a `Bearer ` prefix.
- Errors are thrown as `ResponseStatusException` so they are returned as `application/problem+json`.
- Shared API models live in one shared package, reused by all clients; update the Swagger examples with them.
