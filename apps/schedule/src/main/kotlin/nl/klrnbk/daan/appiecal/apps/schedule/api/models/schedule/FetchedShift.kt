package nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule

import java.time.Instant

/** A shift as just fetched from AH, with its activities. */
data class FetchedShift(
    val storeId: String,
    val startDate: Instant,
    val endDate: Instant,
    val departments: List<ShiftDepartment>,
    val activities: List<FetchedActivity>,
)
