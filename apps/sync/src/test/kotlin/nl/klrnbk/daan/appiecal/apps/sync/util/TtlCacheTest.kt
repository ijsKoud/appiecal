package nl.klrnbk.daan.appiecal.apps.sync.util

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TtlCacheTest {
    private class MovableClock(var now: Instant) : Clock() {
        override fun getZone() = ZoneOffset.UTC
        override fun withZone(zone: java.time.ZoneId) = this
        override fun instant() = now
    }

    @Test
    fun `keeps a value until its time is up, each value with its own time`() {
        val clock = MovableClock(Instant.parse("2026-12-14T00:00:00Z"))
        val cache = TtlCache<String, String>(clock)
        cache.put("short", "a", Duration.ofMinutes(5))
        cache.put("long", "b", Duration.ofHours(1))

        assertEquals("a", cache.get("short"))
        clock.now = clock.now.plus(Duration.ofMinutes(10))

        assertNull(cache.get("short"))
        assertEquals("b", cache.get("long"))
        assertNull(cache.get("never"))
    }
}
