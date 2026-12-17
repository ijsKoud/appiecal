package nl.klrnbk.daan.appiecal.apps.sync.util

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** Values that are forgotten after their own time to live. Safe to share between threads; only held in this instance's memory. */
class TtlCache<K : Any, V : Any>(
    private val clock: Clock = Clock.systemUTC(),
) {
    private class Entry<V>(
        val value: V,
        val expiresAt: Instant,
    )

    private val entries = ConcurrentHashMap<K, Entry<V>>()

    fun get(key: K): V? {
        val entry = entries[key] ?: return null
        if (entry.expiresAt.isAfter(clock.instant())) return entry.value
        entries.remove(key, entry)
        return null
    }

    fun put(
        key: K,
        value: V,
        ttl: Duration,
    ) {
        entries[key] = Entry(value, clock.instant().plus(ttl))
    }
}
