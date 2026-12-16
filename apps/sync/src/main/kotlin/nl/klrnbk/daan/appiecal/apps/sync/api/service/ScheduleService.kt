package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.ScheduleClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleResponse
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleSyncResponse
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class ScheduleService(
    private val client: ScheduleClient,
) {
    /** Has the schedule service fetch the user's schedule from AH and store it. */
    fun sync(
        userId: String,
        from: Instant,
        to: Instant,
    ): ScheduleSyncResponse = client.sync(userId, from, to)

    /** What the schedule service stored last time; AH is not asked. */
    fun stored(
        userId: String,
        from: Instant,
        to: Instant,
    ): ScheduleResponse = client.shifts(userId, from, to)
}
