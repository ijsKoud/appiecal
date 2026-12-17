package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models

/** One part of a shift as AH sends it. Times are AH local times without an offset. */
data class AhActivity(
    val startTime: String,
    val endTime: String,
    val description: String = "",
    val teamName: String = "",
    val timeCode: String = "",
    val unpaid: Boolean = false,
)
