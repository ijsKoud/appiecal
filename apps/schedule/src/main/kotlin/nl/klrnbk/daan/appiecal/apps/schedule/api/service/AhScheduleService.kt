package nl.klrnbk.daan.appiecal.apps.schedule.api.service

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedActivity
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.AhGraphqlClient
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhShift
import nl.klrnbk.daan.appiecal.apps.schedule.util.parseAh
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class AhScheduleService(
    private val client: AhGraphqlClient,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** The shifts exactly as AH sends them. */
    fun rawShifts(
        token: String,
        from: Instant,
        to: Instant,
    ): List<AhShift> = client.shifts(token, from, to)

    /** The user's shifts in the period with their activities. Fails as a whole when any part cannot be fetched: half a schedule would look like removed shifts. */
    fun shifts(
        token: String,
        from: Instant,
        to: Instant,
    ): List<FetchedShift> {
        val shifts = client.shifts(token, from, to)
        // Activities are asked per store, and only belong to shifts of that store.
        val activitiesByStore =
            shifts.map { it.storeId }.distinct().associateWith { store ->
                client.activities(token, store, from, to).map { activity ->
                    FetchedActivity(
                        description = activity.description,
                        startDate = parseAh(activity.startTime),
                        endDate = parseAh(activity.endTime),
                        department = department(activity.teamName),
                        timeCode = activity.timeCode,
                        paid = !activity.unpaid,
                    )
                }
            }
        return shifts.map { shift ->
            val start = parseAh(shift.startTime)
            val end = parseAh(shift.endTime)
            FetchedShift(
                storeId = shift.storeId,
                startDate = start,
                endDate = end,
                departments = shift.teamNames.map(::department),
                activities = activitiesByStore.getValue(shift.storeId).filter { it.startDate >= start && it.endDate <= end },
            )
        }
    }

    private fun department(team: String): ShiftDepartment =
        ShiftDepartment.fromAh(team).also { if (it == ShiftDepartment.Unknown) logger.warn("Unknown AH department '{}'", team) }
}
