package nl.klrnbk.daan.appiecal.apps.sync.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** The shifts' own time zone: a week starts on Monday there. */
val AH_ZONE: ZoneId = ZoneId.of("Europe/Amsterdam")

/** From the start of this week's Monday up to [weeks] weeks later, in AH's time zone. */
fun syncWindow(
    now: Instant,
    weeks: Long,
): Pair<Instant, Instant> {
    val monday = now.atZone(AH_ZONE).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    // Calendar days, not 24-hour days: a week with a clock change must still end at midnight.
    return monday.atStartOfDay(AH_ZONE).toInstant() to monday.plusWeeks(weeks).atStartOfDay(AH_ZONE).toInstant()
}
