package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

const val GET_PRINCIPAL_XML = """<propfind xmlns="DAV:"><prop><current-user-principal/></prop></propfind>"""

const val GET_CALENDAR_HOME_SET =
    """<d:propfind xmlns:d="DAV:" xmlns:cal="urn:ietf:params:xml:ns:caldav"><d:prop><cal:calendar-home-set/></d:prop></d:propfind>"""

const val GET_CALENDAR_LIST =
    """<propfind xmlns="DAV:" xmlns:cal="urn:ietf:params:xml:ns:caldav"><prop><displayname/><resourcetype/><cal:supported-calendar-component-set/></prop></propfind>"""

private fun parse(xml: String) =
    DocumentBuilderFactory
        .newInstance()
        .apply {
            isNamespaceAware = true
            // The XML comes from a user-chosen server: no DTDs, so no XXE.
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        }.newDocumentBuilder()
        .parse(InputSource(StringReader(xml)))

private fun Element.all(
    ns: String,
    name: String,
) = (0 until getElementsByTagNameNS(ns, name).length).map { getElementsByTagNameNS(ns, name).item(it) as Element }

private const val DAV = "DAV:"

/** First `<href>` inside the wrapper property (current-user-principal or calendar-home-set), or the first href at all. */
fun extractHref(xml: String): String? =
    parse(xml).documentElement.all(DAV, "href").firstOrNull()?.textContent?.trim()?.ifEmpty { null }

/** Calendars that hold events, as (displayname, href). */
fun extractVeventCalendars(xml: String): List<Pair<String, String>> =
    parse(xml).documentElement.all(DAV, "response").mapNotNull { r ->
        val isCalendar = r.all(DAV, "resourcetype").any { it.getElementsByTagNameNS("urn:ietf:params:xml:ns:caldav", "calendar").length > 0 }
        val supportsEvents = r.all("urn:ietf:params:xml:ns:caldav", "comp").any { it.getAttribute("name") == "VEVENT" }
        val href = r.all(DAV, "href").firstOrNull()?.textContent?.trim()
        if (!isCalendar || !supportsEvents || href == null) return@mapNotNull null
        (r.all(DAV, "displayname").firstOrNull()?.textContent?.ifBlank { null } ?: href) to href
    }
