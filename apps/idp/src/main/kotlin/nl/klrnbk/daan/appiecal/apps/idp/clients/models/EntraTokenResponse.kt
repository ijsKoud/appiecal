package nl.klrnbk.daan.appiecal.apps.idp.clients.models

import com.fasterxml.jackson.annotation.JsonProperty

/** Entra's answer to a code or refresh-token request. */
data class EntraTokenResponse(
    @param:JsonProperty("access_token") val accessToken: String,
    /** Entra rotates it, but may leave it out; then the old one stays valid. */
    @param:JsonProperty("refresh_token") val refreshToken: String? = null,
    @param:JsonProperty("expires_in") val expiresIn: Long,
)
