package nl.klrnbk.daan.appiecal.apps.sync.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** Whether the scheduled sync keeps the user's calendar up to date. */
data class AutomaticSyncResponse(
    @field:Schema(example = "true")
    val enabled: Boolean,
)
