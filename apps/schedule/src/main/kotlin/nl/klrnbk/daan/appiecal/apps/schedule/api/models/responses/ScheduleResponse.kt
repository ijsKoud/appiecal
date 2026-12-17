package nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema

/** The user's shifts in a period, earliest first. */
data class ScheduleResponse(
    val shifts: List<ShiftResponse>,
) {
    @get:Schema(example = "1", description = "Number of shifts")
    val amount: Int get() = shifts.size
}
