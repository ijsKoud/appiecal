package nl.klrnbk.daan.appiecal.apps.idp.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** What one run of the refresh job did. */
data class RefreshSummaryResponse(
    @field:Schema(description = "Links that were about to expire.", example = "3")
    val checked: Int,
    @field:Schema(description = "Links whose refresh failed for a passing reason; tried again next run.", example = "1")
    val failed: Int,
    @field:Schema(description = "Links Entra no longer accepts; the user must log in again.", example = "0")
    val needsRelink: Int,
)
