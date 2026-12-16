package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import java.security.MessageDigest
import java.time.Clock
import java.time.Duration
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Carries a user id through a browser round trip (OAuth `state`) so the public callback knows who is linking, and nobody can forge it.
 * Format: base64url("<expiry epoch seconds>:<user id>") + "." + base64url(HMAC-SHA256).
 */
@Component
class SignedState(
    properties: CalendarProperties,
) {
    // Own signing key, derived from the encryption key, so the same key is not used for two jobs.
    private val key = hmac(Base64.getDecoder().decode(properties.encryptionKey), "appiecal-oauth-state".toByteArray())

    var clock: Clock = Clock.systemUTC()

    fun sign(
        userId: String,
        validFor: Duration = Duration.ofMinutes(10),
    ): String {
        val payload = b64("${clock.instant().plus(validFor).epochSecond}:$userId".toByteArray())
        return "$payload.${b64(hmac(key, payload.toByteArray()))}"
    }

    /** The user id, or a 400 when the value is forged, damaged or expired. */
    fun verify(state: String): String {
        val parts = state.split('.')
        val payload = parts.getOrNull(0)
        val signature = parts.getOrNull(1)
        // Constant-time compare, so the signature cannot be guessed byte by byte.
        if (parts.size != 2 || payload == null || signature == null || !MessageDigest.isEqual(hmac(key, payload.toByteArray()), unb64(signature))) invalid()
        val decoded = String(unb64(payload))
        val expiry = decoded.substringBefore(':').toLongOrNull() ?: invalid()
        if (expiry < clock.instant().epochSecond) invalid()
        return decoded.substringAfter(':')
    }

    private fun invalid(): Nothing = throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired state; start again")

    private fun hmac(
        key: ByteArray,
        data: ByteArray,
    ) = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(data)

    private fun b64(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private fun unb64(s: String) = runCatching { Base64.getUrlDecoder().decode(s) }.getOrElse { invalid() }
}
