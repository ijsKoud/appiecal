package nl.klrnbk.daan.appiecal.apps.sync.config

import nl.klrnbk.security.ServiceTokens
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.web.client.RestClient

/** One `RestClient` per service this one calls. The calls to our own services carry this service's token. */
@Configuration
class RestClientsConfig {
    @Bean
    fun scheduleRestClient(
        builder: RestClient.Builder,
        tokens: ServiceTokens,
        properties: SyncProperties,
    ): RestClient = builder.baseUrl(properties.scheduleUrl).requestInterceptor(tokens.interceptor(REGISTRATION)).build()

    @Bean
    fun calendarRestClient(
        builder: RestClient.Builder,
        tokens: ServiceTokens,
        properties: SyncProperties,
    ): RestClient = builder.baseUrl(properties.calendarUrl).requestInterceptor(tokens.interceptor(REGISTRATION)).build()

    // Looks like AH's own web page, as the gateway wants. Never gets a token: it is a public service.
    @Bean
    fun storeRestClient(
        builder: RestClient.Builder,
        properties: SyncProperties,
    ): RestClient =
        builder
            .baseUrl(properties.store.url)
            .defaultHeaders {
                it.set("origin", "https://ah.nl")
                it.set(HttpHeaders.REFERER, "https://ah.nl/winkels")
                it.set("x-client-name", "ah-store")
                it.set("x-client-version", properties.store.clientVersion)
                it.set("x-client-platform-type", "web")
                it.set(HttpHeaders.USER_AGENT, properties.store.userAgent)
            }.build()

    private companion object {
        /** The `spring.security.oauth2.client.registration` of this service's own identity. */
        const val REGISTRATION = "appiecal"
    }
}
