package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models

import io.swagger.v3.oas.annotations.media.Schema

/** One shift as AH sends it. Times are AH local times without an offset. */
data class AhShift(
    @field:Schema(example = "2026-12-14T08:00:00") val startTime: String,
    @field:Schema(example = "2026-12-14T12:00:00") val endTime: String,
    @field:Schema(example = "240") val minutes: Int = 0,
    @field:Schema(example = "1148") val storeId: String,
    @field:Schema(example = "0") val leaveMinutes: Int = 0,
    @field:Schema(example = "240") val paidMinutes: Int = 0,
    @field:Schema(example = "0") val sickMinutes: Int = 0,
    @field:Schema(example = "[\"OPERATIE\"]") val teamNames: List<String> = emptyList(),
)
