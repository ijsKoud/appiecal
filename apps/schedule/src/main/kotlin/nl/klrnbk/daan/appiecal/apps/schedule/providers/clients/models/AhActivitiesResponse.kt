package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models

/** AH's answer to [AhActivitiesQuery]. */
data class AhActivitiesResponse(
    val data: Data? = null,
    val errors: List<AhGraphqlError>? = null,
) {
    data class Data(
        val scheduleByFilter: List<AhActivity>? = null,
    )
}
