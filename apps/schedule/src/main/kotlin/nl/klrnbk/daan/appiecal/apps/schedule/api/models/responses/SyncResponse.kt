package nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/**
 * The result of syncing a user with AH: the full schedule now, and what the sync changed.
 * A caller that mirrors the shifts elsewhere (a calendar) writes every shift in [shifts] and removes the ones in [deleted];
 * that is safe to repeat, so a failed run is simply run again.
 */
data class SyncResponse(
    val shifts: List<ShiftResponse>,
    @field:Schema(description = "Shifts stored for the first time", example = "1") val created: Int,
    @field:Schema(description = "Shifts whose details changed", example = "0") val updated: Int,
    @field:Schema(description = "Ids of shifts that are gone from AH", example = "[\"fcb42be0-7988-4ae8-83af-1d453b0a423e\"]")
    val deleted: List<String>,
)
