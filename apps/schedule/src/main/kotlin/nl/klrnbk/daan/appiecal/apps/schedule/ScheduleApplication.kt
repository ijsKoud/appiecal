package nl.klrnbk.daan.appiecal.apps.schedule

import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(ScheduleProperties::class)
class ScheduleApplication

fun main(args: Array<String>) {
    runApplication<ScheduleApplication>(*args)
}
