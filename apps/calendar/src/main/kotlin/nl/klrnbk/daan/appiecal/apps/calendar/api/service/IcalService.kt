package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.Location
import net.fortuna.ical4j.model.property.ProdId
import net.fortuna.ical4j.model.property.Uid
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion
import org.springframework.stereotype.Service
import java.time.ZonedDateTime

@Service
class IcalService {
    /** A calendar with one event. The UID is the event id, so the user's calendar app can open and edit it like any other event. */
    fun createEvent(
        eventId: String,
        title: String,
        description: String,
        location: String,
        start: ZonedDateTime,
        end: ZonedDateTime,
    ): Calendar {
        // Instants are written as UTC (`...Z`), so no VTIMEZONE is needed.
        val event = VEvent(start.toInstant(), end.toInstant(), title)
        event.add<VEvent>(Uid(eventId))
        event.add<VEvent>(Description(description))
        event.add<VEvent>(Location(location))

        return Calendar().apply {
            add<Calendar>(ProdId("-//KLRNBK//AppieCal//EN"))
            add<Calendar>(ImmutableVersion.VERSION_2_0)
            add<Calendar>(ImmutableCalScale.GREGORIAN)
            add<Calendar>(event)
        }
    }
}
