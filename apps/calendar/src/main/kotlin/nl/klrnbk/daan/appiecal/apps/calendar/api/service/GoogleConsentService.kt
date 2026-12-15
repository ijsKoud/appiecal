package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.clients.GoogleCalendarClient
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.SignedState
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.stereotype.Service

/** The OAuth consent flow that produces the refresh token a `google` link needs. */
@Service
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleConsentService(
    private val client: GoogleCalendarClient,
    private val state: SignedState,
    /** The public URL of the callback route, as registered with Google. */
    @Value("\${appiecal.calendar.google.redirect-uri:}") private val redirectUri: String,
) {
    init {
        require(redirectUri.isNotBlank()) { "Set appiecal.calendar.google.redirect-uri (GOOGLE_REDIRECT_URI) when the Google provider is enabled" }
    }

    fun consentUrl(userId: String) = client.consentUrl(redirectUri, state.sign(userId))

    /** The user the state was issued to; a 400 when it is forged or expired. */
    fun userFromState(state: String) = this.state.verify(state)

    fun refreshTokenFor(code: String) = client.exchangeCode(code, redirectUri)
}
