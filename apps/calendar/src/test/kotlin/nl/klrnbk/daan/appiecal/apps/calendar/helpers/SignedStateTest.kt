package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun state(key: Byte = 1) = SignedState(CalendarProperties(Base64.getEncoder().encodeToString(ByteArray(32) { key })))

class SignedStateTest {
    @Test
    fun `round trips a user id, including awkward characters`() {
        val s = state()
        assertEquals("alice", s.verify(s.sign("alice")))
        assertEquals("a:b.c d", s.verify(s.sign("a:b.c d")))
    }

    @Test
    fun `rejects tampering, another key, garbage and expiry`() {
        val s = state()
        val good = s.sign("alice")
        val forgedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString("9999999999:bob".toByteArray()) + "." + good.substringAfter('.')
        listOf(forgedPayload, good + "x", state(2).sign("alice"), "garbage", "", "a.b.c").forEach {
            assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException>(it) { s.verify(it) }.statusCode)
        }

        val later = state().apply { clock = Clock.fixed(Instant.now().plus(Duration.ofMinutes(11)), ZoneOffset.UTC) }
        assertFailsWith<ResponseStatusException> { later.verify(good) }
    }
}
