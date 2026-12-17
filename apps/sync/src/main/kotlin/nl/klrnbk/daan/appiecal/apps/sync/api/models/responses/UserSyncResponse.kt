package nl.klrnbk.daan.appiecal.apps.sync.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** What syncing one user did to their calendar. */
data class UserSyncResponse(
    @field:Schema(description = "Events written to the calendar (new or replaced)", example = "12")
    val written: Int,
    @field:Schema(description = "Events removed because their shift is gone", example = "1")
    val removed: Int,
)
