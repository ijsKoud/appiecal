package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.AhStoreQuery
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.AhStoreResponse
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException

/** AH's public store information. It is not ours to control, so callers treat a failure as "no store details". */
@Component
class AhStoreClient(
    @Qualifier("storeRestClient") private val client: RestClient,
) {
    fun store(storeId: Int): AhStoreResponse.Store =
        upstream("AH store") {
            client
                .post()
                .uri("/gql")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(AhStoreQuery(storeId))
                .exchange { _, response ->
                    val status = response.statusCode.value()
                    when {
                        response.statusCode.is2xxSuccessful ->
                            response.bodyTo(AhStoreResponse::class.java)?.data?.storesInformation
                                ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH knows no store $storeId")
                        response.statusCode.is5xxServerError -> throw Retryable("AH store answered $status")
                        // 403 is AH's bot protection turning the request away: the headers (user agent, client version) need updating.
                        else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH store answered $status")
                    }
                }!!
        }
}
