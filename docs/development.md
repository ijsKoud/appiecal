# Development workflow

## Prerequisites
- Java/Kotlin toolchain is set to JDK 23 in the Gradle builds.
- Local database: Postgres on `localhost:5432` via `local/docker-compose.yaml`.

## Common commands
Run everything from `src/`:

```bash
./gradlew test
./gradlew :apps:schedule:bootJar
./gradlew :apps:calendar:bootJar
./gradlew :apps:idp:bootJar
./gradlew :apps:sync:bootJar
```

## Local database
Start Postgres with:

```bash
docker compose -f local/docker-compose.yaml up -d
```

The container uses:
- database: `appiecal`
- user: `postgres`
- password: `postgres`

## App startup profiles
Each service has a `local` profile with a dedicated port:
- `schedule` -> `8081`
- `calendar` -> `8082`
- `sync` -> `8083`
- `idp` -> uses the app defaults in its own config

## Environment variables
Common prod/runtime env vars seen in the configs:
- `JDBC_URL` (without credentials)
- `DB_USER` / `DB_PASSWORD`
- `JWKS_URL`
- `IDP_ENCRYPTION_KEY`
- `M2M_APPLICATION_TOKEN_URL`
- `M2M_APPLICATION_USERNAME`
- `M2M_APPLICATION_PASSWORD`
- `M2M_APPLICATION_CLIENT_ID`

The `M2M_APPLICATION_*` values are the Authentik machine-to-machine credentials used by services when they authenticate to other services in the cluster.

## Docker build
The repository root `Dockerfile` builds from `src/` and expects:
- `APP` — app module name (`idp`, `schedule`, `calendar`, `sync`)
- `VERSION` — jar version copied from `src/apps/$APP/build/libs/$APP-$VERSION.jar`

Example:

```bash
docker build \
  --build-arg APP=sync \
  --build-arg VERSION=1.2.2 \
  -t appiecal-sync .
```

## Debugging tips
- Most runtime wiring comes from `application.yml` plus the `local`/`prod` overlays inside each app module.
- If an endpoint returns a problem response, check whether the thrown exception extends `ApiException`.
- If a request is rejected before reaching the controller, inspect `packages/security-idp/src/main/kotlin/.../filters/JwtAuthenticationFilter.kt` and the route lists in app config.
- If a service-to-service call fails, verify the Authentik M2M settings first; `sync` is the main consumer of those credentials.

## CI and release
GitHub Actions workflows are in `.github/workflows/`:
- `build-release-deploy.yml` builds and deploys selected apps
- `bump-application-versions.yml` bumps app versions before release/deploy


