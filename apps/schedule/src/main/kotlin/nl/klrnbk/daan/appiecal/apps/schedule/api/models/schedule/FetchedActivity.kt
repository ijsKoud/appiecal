package nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule

import java.time.Instant

/** A part of a shift as just fetched from AH. Compared by value, to see whether it changed. */
data class FetchedActivity(
    val description: String,
    val startDate: Instant,
    val endDate: Instant,
    val department: ShiftDepartment,
    val timeCode: String,
    val paid: Boolean,
)
