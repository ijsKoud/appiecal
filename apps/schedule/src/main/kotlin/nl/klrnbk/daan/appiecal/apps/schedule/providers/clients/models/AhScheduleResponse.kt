package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models

/** AH's answer to [AhScheduleQuery]. */
data class AhScheduleResponse(
    val data: Data? = null,
    val errors: List<AhGraphqlError>? = null,
) {
    data class Data(
        val scheduleOverview: Overview? = null,
    )

    data class Overview(
        val shifts: List<AhShift> = emptyList(),
    )
}
