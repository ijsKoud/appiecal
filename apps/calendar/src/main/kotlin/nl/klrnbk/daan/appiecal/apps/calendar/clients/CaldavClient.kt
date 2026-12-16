package nl.klrnbk.daan.appiecal.apps.calendar.clients

import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_CALENDAR_HOME_SET
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_CALENDAR_LIST
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_PRINCIPAL_XML
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.extractPropertyHref
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.extractVeventCalendars
import org.slf4j.LoggerFactory
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.net.URI

private const val DAV = "DAV:"
private const val CALDAV = "urn:ietf:params:xml:ns:caldav"
private const val MAX_REDIRECTS = 3

@Component
class CaldavClient(
    builder: RestClient.Builder,
    private val urlGuard: UrlGuard,
) {
    private val client = builder.build()
    private val logger = LoggerFactory.getLogger(javaClass)

    /** The principal URL of the user the credentials belong to. */
    fun getPrincipal(
        baseUrl: String,
        authScope: String,
        authToken: String,
    ): String {
        // Servers differ in what the user's URL is: the DAV root, a principal or just the domain. Fall back to the RFC 6764 well-known URL.
        val candidates = listOf(baseUrl, URI(baseUrl).resolve("/.well-known/caldav").toString()).distinct()
        var failure: ResponseStatusException? = null
        for (url in candidates) {
            try {
                return hrefOf(propfind(url, authScope, authToken, GET_PRINCIPAL_XML), url, DAV, "current-user-principal")
            } catch (e: ResponseStatusException) {
                failure = failure ?: e
            }
        }
        throw failure!!
    }

    fun getCalendarHomeSet(
        principalUrl: String,
        authScope: String,
        authToken: String,
    ): String = hrefOf(propfind(principalUrl, authScope, authToken, GET_CALENDAR_HOME_SET), principalUrl, CALDAV, "calendar-home-set")

    /** Calendars that accept events, as (name, href). */
    fun getCalendarList(
        homeSetUrl: String,
        authScope: String,
        authToken: String,
    ): List<Pair<String, String>> = extractVeventCalendars(propfind(homeSetUrl, authScope, authToken, GET_CALENDAR_LIST, depth = "1"))

    fun putEvent(
        url: String,
        authScope: String,
        authToken: String,
        ics: String,
    ) = send(HttpMethod.PUT, url, authScope, authToken, ics, MediaType.parseMediaType("text/calendar; charset=utf-8"))

    /** An event that is already gone counts as deleted, as with Google: callers delete what they are not sure exists. */
    fun deleteEvent(
        url: String,
        authScope: String,
        authToken: String,
    ) = send(HttpMethod.DELETE, url, authScope, authToken, tolerate = setOf(404, 410))

    private fun propfind(
        url: String,
        authScope: String,
        authToken: String,
        body: String,
        depth: String = "0",
    ) = send(HttpMethod.valueOf("PROPFIND"), url, authScope, authToken, body, MediaType.APPLICATION_XML, depth)

    private fun hrefOf(
        xml: String,
        base: String,
        namespace: String,
        property: String,
    ): String {
        val href = extractPropertyHref(xml, namespace, property) ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server returned an unexpected response")
        return URI(base).resolve(href).toString()
    }

    private fun send(
        method: HttpMethod,
        url: String,
        authScope: String,
        authToken: String,
        body: String? = null,
        contentType: MediaType? = null,
        depth: String? = null,
        tolerate: Set<Int> = emptySet(),
    ): String {
        var current = URI(url)
        repeat(MAX_REDIRECTS + 1) {
            val result: Any =
                client
                    .method(method)
                    .uri(URI(urlGuard.check(current.toString())))
                    .header("Authorization", "$authScope $authToken")
                    .apply {
                        depth?.let { header("Depth", it) }
                        contentType?.let { contentType(it) }
                        body?.let { body(it) }
                    }.exchange { _, response ->
                        val status = response.statusCode
                        when {
                            status.is2xxSuccessful || status.value() in tolerate -> response.bodyTo(String::class.java) ?: ""
                            status.is3xxRedirection -> response.headers.location?.let { current.resolve(it) } ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server sent a redirect without a location")
                            status.is4xxClientError -> {
                                logger.warn("CalDAV server rejected the request; status={}", status.value())
                                throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "CalDAV server rejected the request or credentials")
                            }
                            else -> {
                                logger.error("CalDAV server error; status={}", status.value())
                                throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server returned an error")
                            }
                        }
                    }!!
            if (result is String) return result
            // A redirect: credentials only go to the same host, and the next round passes the URL guard again.
            if ((result as URI).host != current.host) {
                throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server redirected somewhere we will not follow")
            }
            current = result
        }
        throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server redirected too often")
    }
}
