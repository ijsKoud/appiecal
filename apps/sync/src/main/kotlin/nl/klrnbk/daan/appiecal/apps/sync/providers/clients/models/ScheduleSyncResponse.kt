package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

/** What the schedule service answers to a sync: the whole schedule of the period, and the ids of shifts that are gone. */
data class ScheduleSyncResponse(
    val shifts: List<ScheduleShift>,
    val deleted: List<String> = emptyList(),
)
