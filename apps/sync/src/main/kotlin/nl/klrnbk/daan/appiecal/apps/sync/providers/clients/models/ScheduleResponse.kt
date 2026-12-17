package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

/** The shifts the schedule service has stored. */
data class ScheduleResponse(
    val shifts: List<ScheduleShift>,
)
