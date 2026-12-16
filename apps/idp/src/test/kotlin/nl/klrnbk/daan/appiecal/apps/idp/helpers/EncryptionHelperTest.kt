package nl.klrnbk.daan.appiecal.apps.idp.helpers

import nl.klrnbk.daan.appiecal.apps.idp.config.IdpProperties
import java.util.Base64
import javax.crypto.AEADBadTagException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

private fun helper(key: ByteArray = ByteArray(32) { 1 }) = EncryptionHelper(IdpProperties(Base64.getEncoder().encodeToString(key)))

class EncryptionHelperTest {
    @Test
    fun `round trips and uses a fresh nonce`() {
        val h = helper()
        val a = h.encrypt("secret")
        assertEquals("secret", h.decrypt(a))
        assertNotEquals(a, h.encrypt("secret"))
    }

    @Test
    fun `wrong key fails to decrypt`() {
        val encrypted = helper().encrypt("secret")
        assertFailsWith<AEADBadTagException> { helper(ByteArray(32) { 2 }).decrypt(encrypted) }
    }

    @Test
    fun `rejects a key of the wrong length`() {
        assertFailsWith<IllegalArgumentException> { helper(ByteArray(16)) }
    }
}
