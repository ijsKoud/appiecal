package nl.klrnbk.daan.appiecal.apps.idp.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** How the user's AH (Entra) login is doing. */
data class LinkStatusResponse(
    @field:Schema(
        description = "`linked`: works. `not-linked`: never logged in. `needs-relink`: Entra rejected the login, the user must log in again. " +
            "`degraded`: the last refresh failed for a passing reason and is retried; it clears by itself.",
        example = "degraded",
    )
    val status: String,
    @field:Schema(description = "Why the last refresh failed; only for `degraded` and `needs-relink`.", example = "Entra answered 503")
    val lastError: String? = null,
    @field:Schema(description = "When the tokens were last renewed.", example = "2026-12-16T10:15:00Z")
    val lastRefreshAt: Instant? = null,
)
