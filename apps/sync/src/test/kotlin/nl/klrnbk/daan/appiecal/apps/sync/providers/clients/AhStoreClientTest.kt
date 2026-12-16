package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import nl.klrnbk.daan.appiecal.apps.sync.config.RestClientsConfig
import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val URL = "https://ah.example/gql"
private const val STORE =
    """{"data":{"storesInformation":{"id":1148,"name":"AH","address":{"street":"Dorpsstraat","city":"Utrecht","postalCode":"3511 AB","countryCode":"NLD","houseNumber":"12","houseNumberExtra":"a"}}}}"""

class AhStoreClientTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val properties =
        SyncProperties("https://schedule.invalid", "https://calendar.invalid", store = SyncProperties.Store(url = "https://ah.example", userAgent = "UA/1", clientVersion = "9.9"))
    private val client = AhStoreClient(RestClientsConfig().storeRestClient(builder, properties))

    @Test
    fun `asks for the store with the configured browser headers`() {
        server
            .expect(requestTo(URL))
            .andExpect(header("user-agent", "UA/1"))
            .andExpect(header("x-client-version", "9.9"))
            .andExpect(header("origin", "https://ah.nl"))
            .andExpect(jsonPath("$.variables.id").value(1148))
            .andRespond(withSuccess(STORE, MediaType.APPLICATION_JSON))

        val store = client.store(1148)

        assertEquals("Dorpsstraat", store.address.street)
        assertEquals("a", store.address.houseNumberExtra)
    }

    @Test
    fun `a store AH does not know, and a request AH turns away, are errors for the caller to soften`() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""{"data":{"storesInformation":null}}""", MediaType.APPLICATION_JSON))
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.FORBIDDEN))

        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { client.store(1) }.statusCode)
        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { client.store(2) }.statusCode)
    }
}
