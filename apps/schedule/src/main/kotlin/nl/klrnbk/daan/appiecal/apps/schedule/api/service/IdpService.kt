package nl.klrnbk.daan.appiecal.apps.schedule.api.service

import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.IdpClient
import org.springframework.stereotype.Service

@Service
class IdpService(
    private val client: IdpClient,
) {
    /** The AH token of any user; the caller must be a service account. */
    fun accessToken(userId: String) = client.accessToken(userId)

    /** The AH token of the user making the request. */
    fun myAccessToken() = client.myAccessToken()
}
