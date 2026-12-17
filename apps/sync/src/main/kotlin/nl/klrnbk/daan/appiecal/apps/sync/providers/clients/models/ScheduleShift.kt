package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

import java.time.Instant

/** A shift, as the schedule service sends it. The id stays the same while the shift's start and end do, so it names the calendar event. */
data class ScheduleShift(
    val id: String,
    val storeId: String,
    val startDate: Instant,
    val endDate: Instant,
    /** Department names such as `OperatieGekoeld`. */
    val departments: List<String> = emptyList(),
    val activities: List<ScheduleActivity> = emptyList(),
)
