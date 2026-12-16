package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.api.models.store.StoreInformation
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.CalendarClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.CalendarEventRequest
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleActivity
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleShift
import nl.klrnbk.daan.appiecal.apps.sync.util.AH_ZONE
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.ChronoUnit

@Service
class CalendarService(
    private val client: CalendarClient,
) {
    /** The shift as a calendar event. It is named after the shift's id, so a changed shift replaces its event. */
    fun event(
        shift: ScheduleShift,
        store: StoreInformation?,
    ) = CalendarEventRequest(
        eventId = shift.id,
        title = if (store != null) "Shift at ${store.name} (${shift.storeId})" else "Shift at store ${shift.storeId}",
        description = description(shift, store),
        location = store?.address.orEmpty(),
        startDate = shift.startDate,
        endDate = shift.endDate,
    )

    fun write(
        userId: String,
        event: CalendarEventRequest,
    ) = client.createEvent(userId, event)

    fun remove(
        userId: String,
        eventId: String,
    ) = client.deleteEvent(userId, eventId)

    /** A day off that AH books as a shift: it is no work, so it has no event. */
    fun isAbsenceDay(shift: ScheduleShift) = shift.activities.singleOrNull()?.timeCode == ABSENCE

    private fun description(
        shift: ScheduleShift,
        store: StoreInformation?,
    ): String {
        val (work, breaks) = shift.activities.sortedBy { it.startDate }.partition { it.timeCode == WORK }
        val details =
            listOfNotNull(
                "=== Shift Details ===",
                store?.let { "Store: ${it.name} (${shift.storeId})" },
                store?.let { "Address: ${it.address}" },
                "",
                "Departments: ${shift.departments.joinToString(", ") { words(it) }}",
                "Amount of breaks: ${breaks.size}",
            ).joinToString("\n")
        val activities = work.joinToString("\n") { "- ${it.description} (${span(it)})" }
        val pauses = breaks.joinToString("\n") { "- ${if (it.paid) "Normal break [PAID]" else "Meal break [UNPAID]"} (${span(it)})" }
        return "$details\n\n=== Activities ===\n$activities\n\n=== Breaks ===\n$pauses"
    }

    // `OperatieGekoeld` -> `Operatie gekoeld`
    private fun words(department: String) = department.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").lowercase().replaceFirstChar { it.uppercase() }

    private fun span(activity: ScheduleActivity) = "${time(activity.startDate)}-${time(activity.endDate)}"

    private fun time(instant: Instant): LocalTime = instant.atZone(AH_ZONE).toLocalTime().truncatedTo(ChronoUnit.MINUTES)

    private companion object {
        const val WORK = "WRK"
        const val ABSENCE = "ABSENCE AH"
    }
}
