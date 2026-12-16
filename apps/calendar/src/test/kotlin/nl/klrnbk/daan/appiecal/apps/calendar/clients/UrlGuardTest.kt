package nl.klrnbk.daan.appiecal.apps.calendar.clients

import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UrlGuardTest {
    private val guard = UrlGuard(CalendarProperties(""))

    @Test
    fun `rejects http, loopback, private and link-local addresses`() {
        listOf(
            "http://8.8.8.8/dav",
            "https://127.0.0.1/dav",
            "https://localhost/dav",
            "https://192.168.1.10/dav",
            "https://10.0.0.1/dav",
            "https://169.254.169.254/latest/meta-data",
            "not a url",
        ).forEach { assertFailsWith<ResponseStatusException>(it) { guard.check(it) } }
    }

    @Test
    fun `accepts a public https address, and a private one when allowed`() {
        assertEquals("https://8.8.8.8/dav", guard.check("https://8.8.8.8/dav"))
        val lenient = UrlGuard(CalendarProperties("", caldavAllowPrivate = true))
        assertEquals("https://192.168.1.10/dav", lenient.check("https://192.168.1.10/dav"))
        assertEquals("http://localhost:5232/", lenient.check("http://localhost:5232/")) // local servers rarely have TLS
        assertFailsWith<ResponseStatusException> { lenient.check("ftp://localhost/") }
    }
}
