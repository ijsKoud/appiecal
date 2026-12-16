package nl.klrnbk.daan.appiecal.apps.sync

import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(SyncProperties::class)
class SyncApplication

fun main(args: Array<String>) {
    runApplication<SyncApplication>(*args)
}
