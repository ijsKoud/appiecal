package nl.klrnbk.daan.appiecal.apps.calendar

import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(CalendarProperties::class)
class CalendarApplication

fun main(args: Array<String>) {
    runApplication<CalendarApplication>(*args)
}
