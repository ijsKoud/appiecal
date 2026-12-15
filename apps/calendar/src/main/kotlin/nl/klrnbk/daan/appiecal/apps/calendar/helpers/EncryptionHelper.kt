package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@ConfigurationProperties("appiecal.calendar")
data class CalendarProperties(
    val encryptionKey: String,
    val caldavAllowPrivate: Boolean = false,
)

/** AES-256-GCM. Output is base64(nonce || ciphertext+tag). The key is 32 random bytes, so no key stretching is needed. */
@Component
class EncryptionHelper(
    properties: CalendarProperties,
) {
    private val key =
        Base64.getDecoder().decode(properties.encryptionKey).also {
            require(it.size == KEY_BYTES) { "appiecal.calendar.encryption-key must be base64 of $KEY_BYTES bytes (openssl rand -base64 32)" }
        }

    fun encrypt(plain: String): String {
        val nonce = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        val cipher = cipher(Cipher.ENCRYPT_MODE, nonce)
        return Base64.getEncoder().encodeToString(nonce + cipher.doFinal(plain.toByteArray()))
    }

    /** Throws [javax.crypto.AEADBadTagException] for a wrong key or tampered data, [IllegalArgumentException] for garbage. */
    fun decrypt(encrypted: String): String {
        val bytes = Base64.getDecoder().decode(encrypted)
        require(bytes.size > NONCE_BYTES) { "ciphertext too short" }
        val cipher = cipher(Cipher.DECRYPT_MODE, bytes.copyOfRange(0, NONCE_BYTES))
        return String(cipher.doFinal(bytes, NONCE_BYTES, bytes.size - NONCE_BYTES))
    }

    // A Cipher is not thread-safe, so every call gets its own.
    private fun cipher(
        mode: Int,
        nonce: ByteArray,
    ) = Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce)) }

    private companion object {
        const val KEY_BYTES = 32
        const val NONCE_BYTES = 12
    }
}
