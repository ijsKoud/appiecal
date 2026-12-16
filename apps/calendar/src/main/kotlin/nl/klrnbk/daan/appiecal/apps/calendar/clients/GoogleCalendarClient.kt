package nl.klrnbk.daan.appiecal.apps.calendar.clients

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriComponentsBuilder
import tools.jackson.databind.JsonNode
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** A response whose status the caller wants to look at, such as 409 on insert or 404 on delete. */
data class GoogleReply(
    val status: Int,
    val body: JsonNode?,
)

/** Google Calendar REST API v3. Only exists when a Google client id is configured. */
@Component
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleCalendarClient(
    builder: RestClient.Builder,
    @Value("\${appiecal.calendar.google.client-id}") private val clientId: String,
    @Value("\${appiecal.calendar.google.client-secret}") private val clientSecret: String,
    @Value("\${appiecal.calendar.google.api-url:https://www.googleapis.com/calendar/v3}") private val apiUrl: String,
    @Value("\${appiecal.calendar.google.token-url:https://oauth2.googleapis.com/token}") private val tokenUrl: String,
) {
    private val client = builder.build()

    // shortcut: access tokens live in this instance's memory only; with several replicas each refreshes its own, which Google allows.
    private val tokens = ConcurrentHashMap<String, Pair<String, Instant>>()

    /** An access token for the refresh token; refreshed when it is about to expire. */
    fun accessToken(refreshToken: String): String {
        tokens[refreshToken]?.takeIf { it.second.isAfter(Instant.now()) }?.let { return it.first }
        val form =
            LinkedMultiValueMap<String, String>().apply {
                add("client_id", clientId)
                add("client_secret", clientSecret)
                add("refresh_token", refreshToken)
                add("grant_type", "refresh_token")
            }
        val reply = call(HttpMethod.POST, tokenUrl, null, form, MediaType.APPLICATION_FORM_URLENCODED)
        if (reply.status in 400..499) {
            throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Google no longer accepts this authorization; link the account again")
        }
        val token = reply.body?.get("access_token")?.asString() ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google returned no access token")
        val seconds = reply.body.get("expires_in")?.asLong() ?: 300
        tokens[refreshToken] = token to Instant.now().plus(Duration.ofSeconds(seconds - 60))
        return token
    }

    /** Where to send the user's browser to approve access; Google then returns to [redirectUri] with a code and our [state]. */
    fun consentUrl(
        redirectUri: String,
        state: String,
    ): String =
        UriComponentsBuilder
            .fromUriString(AUTH_URL)
            .queryParam("client_id", clientId)
            .queryParam("redirect_uri", redirectUri)
            .queryParam("response_type", "code")
            .queryParam("scope", SCOPES.joinToString(" "))
            .queryParam("access_type", "offline") // asks for a refresh token
            .queryParam("prompt", "consent") // makes Google send it again even if the user approved before
            .queryParam("state", state)
            .encode()
            .build()
            .toUriString()

    /** Trades the code from the callback for a refresh token. */
    fun exchangeCode(
        code: String,
        redirectUri: String,
    ): String {
        val form =
            LinkedMultiValueMap<String, String>().apply {
                add("client_id", clientId)
                add("client_secret", clientSecret)
                add("code", code)
                add("redirect_uri", redirectUri)
                add("grant_type", "authorization_code")
            }
        val reply = call(HttpMethod.POST, tokenUrl, null, form, MediaType.APPLICATION_FORM_URLENCODED)
        if (reply.status in 400..499) throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Google rejected the authorization code")
        ok(reply)
        return reply.body?.get("refresh_token")?.asString()
            ?: throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Google sent no refresh token; remove the app from your Google account's access list and try again")
    }

    /** Calendars the user can write to, as (summary, id). */
    fun calendars(accessToken: String): List<Pair<String, String>> {
        val reply = ok(call(HttpMethod.GET, "$apiUrl/users/me/calendarList?minAccessRole=writer", accessToken))
        val items = reply.body?.get("items") ?: return emptyList()
        return items.toList().map { item -> Pair((item.get("summaryOverride") ?: item.get("summary")).asString(), item.get("id").asString()) }
    }

    /** Status 409 means the event id exists already. */
    fun insertEvent(
        accessToken: String,
        calendarId: String,
        event: Map<String, Any>,
    ) = call(HttpMethod.POST, "$apiUrl/calendars/{id}/events", accessToken, event, MediaType.APPLICATION_JSON, calendarId).also { if (it.status != 409) ok(it) }

    fun updateEvent(
        accessToken: String,
        calendarId: String,
        eventId: String,
        event: Map<String, Any>,
    ) {
        ok(call(HttpMethod.PUT, "$apiUrl/calendars/{id}/events/{event}", accessToken, event, MediaType.APPLICATION_JSON, calendarId, eventId))
    }

    /** An event that is already gone counts as deleted. */
    fun deleteEvent(
        accessToken: String,
        calendarId: String,
        eventId: String,
    ) {
        val reply = call(HttpMethod.DELETE, "$apiUrl/calendars/{id}/events/{event}", accessToken, null, null, calendarId, eventId)
        if (reply.status != 404 && reply.status != 410) ok(reply)
    }

    private fun ok(reply: GoogleReply): GoogleReply {
        when (reply.status) {
            in 200..299 -> return reply
            in 400..499 -> throw ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Google rejected the request")
            else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google returned an error")
        }
    }

    private fun call(
        method: HttpMethod,
        url: String,
        accessToken: String?,
        body: Any? = null,
        contentType: MediaType? = null,
        vararg uriVariables: String,
    ): GoogleReply =
        client
            .method(method)
            .uri(url, *uriVariables)
            .apply {
                accessToken?.let { header("Authorization", "Bearer $it") }
                contentType?.let { contentType(it) }
                body?.let { body(it) }
            }.exchange { _, response ->
                GoogleReply(response.statusCode.value(), runCatching { response.bodyTo(JsonNode::class.java) }.getOrNull())
            }!!

    private companion object {
        const val AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth"
        val SCOPES =
            listOf(
                "https://www.googleapis.com/auth/calendar.calendarlist.readonly",
                "https://www.googleapis.com/auth/calendar.events",
            )
    }
}
