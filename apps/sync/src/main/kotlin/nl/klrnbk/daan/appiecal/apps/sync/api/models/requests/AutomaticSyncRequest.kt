package nl.klrnbk.daan.appiecal.apps.sync.api.models.requests

import io.swagger.v3.oas.annotations.media.Schema

/** Switches the scheduled sync on or off for the caller. */
data class AutomaticSyncRequest(
    @field:Schema(example = "true")
    val enabled: Boolean,
)
