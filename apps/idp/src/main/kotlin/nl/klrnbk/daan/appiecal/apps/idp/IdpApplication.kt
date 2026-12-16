package nl.klrnbk.daan.appiecal.apps.idp

import nl.klrnbk.daan.appiecal.apps.idp.config.EntraProperties
import nl.klrnbk.daan.appiecal.apps.idp.config.IdpProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(IdpProperties::class, EntraProperties::class)
class IdpApplication

fun main(args: Array<String>) {
    runApplication<IdpApplication>(*args)
}
