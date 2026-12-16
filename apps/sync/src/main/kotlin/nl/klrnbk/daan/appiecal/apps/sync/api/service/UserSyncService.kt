package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.api.models.sync.UserSyncResult
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleShift
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

/**
 * Brings one user's calendar in line with their schedule. Every run writes every shift: the calendar replaces an event
 * with the same id, so repeating is harmless and a run that failed halfway is repaired by the next one.
 * Events of shifts that are gone are removed last, and only when everything was written.
 */
@Service
class UserSyncService(
    private val schedule: ScheduleService,
    private val calendar: CalendarService,
    private val stores: StoreService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Fetches the schedule from AH, then writes the events and removes those of removed shifts. */
    fun sync(
        userId: String,
        from: Instant,
        to: Instant,
    ): UserSyncResult {
        val response = schedule.sync(userId, from, to)
        val (absences, shifts) = response.shifts.partition(calendar::isAbsenceDay)
        val written = write(userId, shifts)
        // An absence day that was a shift before has an event that has to go too.
        val removed = remove(userId, response.deleted + absences.map { it.id })
        return UserSyncResult(written, removed)
    }

    /** Writes the stored schedule to the calendar without asking AH, so it works while AH or the user's AH login does not. Removes nothing. */
    fun write(
        userId: String,
        from: Instant,
        to: Instant,
    ): UserSyncResult = UserSyncResult(write(userId, schedule.stored(userId, from, to).shifts.filterNot(calendar::isAbsenceDay)), 0)

    private fun write(
        userId: String,
        shifts: List<ScheduleShift>,
    ): Int {
        val storeInformation = shifts.map { it.storeId }.distinct().associateWith(stores::find)
        var failed = 0
        for (shift in shifts) {
            try {
                calendar.write(userId, calendar.event(shift, storeInformation[shift.storeId]))
            } catch (e: ResponseStatusException) {
                // The calendar service being down is not worth asking again for every shift.
                if (e.statusCode == HttpStatus.SERVICE_UNAVAILABLE) throw e
                failed++
                logger.warn("Could not write the event of shift={} for user={}: {}", shift.id, userId, e.message)
            }
        }
        if (failed > 0) {
            throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "$failed of ${shifts.size} events could not be written; nothing was removed")
        }
        return shifts.size
    }

    private fun remove(
        userId: String,
        eventIds: List<String>,
    ): Int {
        var failed = 0
        for (id in eventIds) {
            try {
                calendar.remove(userId, id)
            } catch (e: ResponseStatusException) {
                if (e.statusCode == HttpStatus.SERVICE_UNAVAILABLE) throw e
                failed++
                logger.warn("Could not remove the event of shift={} for user={}: {}", id, userId, e.message)
            }
        }
        // The shift is gone from the schedule, so no later run lists it again: this event has to be removed by hand.
        if (failed > 0) throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "$failed of ${eventIds.size} events could not be removed")
        return eventIds.size
    }
}
