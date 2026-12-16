package nl.klrnbk.daan.appiecal.apps.sync.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** How the scheduled sync went for one user. */
data class PeriodicUserResponse(
    @field:Schema(description = "The user", example = "7d1b0c2e5f")
    val userId: String,
    @field:Schema(description = "`synced`; `skipped` when the user has to act first (see `code`); `failed` for any other trouble", example = "skipped")
    val status: String,
    @field:Schema(description = "Why the user was skipped, when `status` is `skipped`", example = "entra-relink-required", nullable = true)
    val code: String? = null,
    @field:Schema(description = "What went wrong, when `status` is `failed`", nullable = true)
    val detail: String? = null,
    @field:Schema(example = "12")
    val written: Int = 0,
    @field:Schema(example = "1")
    val removed: Int = 0,
)
