package nl.klrnbk.daan.appiecal.apps.schedule.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** AH sends and expects local times without an offset, always in this zone. */
val AH_ZONE: ZoneId = ZoneId.of("Europe/Amsterdam")

private val AH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

/** For AH's `startDate` and `endDate` arguments. */
fun Instant.toAhString(): String = AH_FORMAT.format(atZone(AH_ZONE))

/** A time from AH's answer. */
fun parseAh(value: String): Instant = LocalDateTime.parse(value, AH_FORMAT).atZone(AH_ZONE).toInstant()
