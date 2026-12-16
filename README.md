# AppieCal

Sync your @ AH work schedule with any calendar.

This is a rewrite on [kotlin-monorepo-template](https://github.com/ijsKoud/kotlin-monorepo-template). The previous code lives, read-only, in [appiecal-legacy](https://github.com/ijsKoud/appiecal-legacy).

| Service | Does | Status |
|---|---|---|
| `apps/idp` | Azure Entra login and tokens, refreshed in the background | [docs/idp.md](docs/idp.md) |
| `apps/schedule` | AH schedule retrieval and storage | [docs/schedule.md](docs/schedule.md) |
| `apps/calendar` | CalDAV credentials and events | empty scaffold |
| `apps/sync` | writes the schedule to the calendar, on request and on a schedule | [docs/sync.md](docs/sync.md) |

```bash
./gradlew build
```

```bash
./gradlew :apps:schedule:bootRun
```

Releases and deployment work as described in the [template README](https://github.com/ijsKoud/kotlin-monorepo-template#how-releases-work). Manifests live in `homelab-gitops/apps/appiecal/`.
