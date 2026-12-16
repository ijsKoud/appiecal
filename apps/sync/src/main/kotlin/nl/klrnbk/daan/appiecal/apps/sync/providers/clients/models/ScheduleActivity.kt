package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

import java.time.Instant

/** A part of a shift, as the schedule service sends it. */
data class ScheduleActivity(
    val description: String,
    val startDate: Instant,
    val endDate: Instant,
    val timeCode: String,
    val paid: Boolean,
)
