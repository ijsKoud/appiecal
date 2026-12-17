package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models

/** The GraphQL request for a user's shifts between two AH local times. */
class AhScheduleQuery(
    startDate: String,
    endDate: String,
) {
    val operationName: String = "scheduleOverview"
    val variables: Map<String, Any> = mapOf("startDate" to startDate, "endDate" to endDate)
    val query: String =
        """
        query scheduleOverview(${"$"}startDate: String!, ${"$"}endDate: String!) {
            scheduleOverview(startDate: ${"$"}startDate, endDate: ${"$"}endDate) {
                shifts {
                    startTime
                    endTime
                    minutes
                    storeId
                    leaveMinutes
                    paidMinutes
                    sickMinutes
                    teamNames
                }
            }
        }
        """.trimIndent()
}
