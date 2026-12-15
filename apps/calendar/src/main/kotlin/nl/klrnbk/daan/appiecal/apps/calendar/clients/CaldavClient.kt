package nl.klrnbk.daan.appiecal.apps.calendar.clients

import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_CALENDAR_HOME_SET
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_CALENDAR_LIST
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.GET_PRINCIPAL_XML
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.extractHref
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.extractVeventCalendars
import org.slf4j.LoggerFactory
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.net.URI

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
    ): String = hrefOf(propfind(baseUrl, authScope, authToken, GET_PRINCIPAL_XML), baseUrl)

    fun getCalendarHomeSet(
        principalUrl: String,
        authScope: String,
        authToken: String,
    ): String = hrefOf(propfind(principalUrl, authScope, authToken, GET_CALENDAR_HOME_SET), principalUrl)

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
    ) = send(HttpMethod.PUT, url, authScope, authToken, ics, MediaType.parseMediaType("text/calendar"))

    fun deleteEvent(
        url: String,
        authScope: String,
        authToken: String,
    ) = send(HttpMethod.DELETE, url, authScope, authToken)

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
    ): String {
        val href = extractHref(xml) ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "CalDAV server returned an unexpected response")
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
    ): String =
        client
            .method(method)
            .uri(URI(urlGuard.check(url)))
            .header("Authorization", "$authScope $authToken")
            .apply {
                depth?.let { header("Depth", it) }
                contentType?.let { contentType(it) }
                body?.let { body(it) }
            }.exchange { _, response ->
                val status = response.statusCode
                when {
                    status.is2xxSuccessful -> response.bodyTo(String::class.java) ?: ""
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
}
