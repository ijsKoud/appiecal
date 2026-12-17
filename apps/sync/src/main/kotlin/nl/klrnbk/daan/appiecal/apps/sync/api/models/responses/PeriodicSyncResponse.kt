package nl.klrnbk.daan.appiecal.apps.sync.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** The outcome of a scheduled sync of everyone who switched it on. One user failing never stops the others. */
data class PeriodicSyncResponse(
    @field:Schema(example = "3")
    val synced: Int,
    @field:Schema(description = "Users who have to log in to AH again or fix their calendar link first", example = "1")
    val skipped: Int,
    @field:Schema(example = "0")
    val failed: Int,
    val users: List<PeriodicUserResponse>,
)
