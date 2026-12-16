package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.api.models.store.StoreInformation
import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.AhStoreClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.AhStoreResponse
import nl.klrnbk.daan.appiecal.apps.sync.util.TtlCache
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration

/**
 * Store details for event titles and locations. They are a nicety: when AH cannot tell, the answer is `null` and the
 * event is written without them, so AH's store service being down or strict never keeps a shift out of the calendar.
 */
@Service
class StoreService(
    private val client: AhStoreClient,
    private val properties: SyncProperties,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    // What AH could not tell is remembered too, shortly, so a refusing gateway is not asked again for every user.
    private class Lookup(
        val store: StoreInformation?,
    )

    private val cache = TtlCache<String, Lookup>()

    fun find(storeId: String): StoreInformation? {
        cache.get(storeId)?.let { return it.store }
        val store =
            try {
                val id = storeId.toIntOrNull() ?: throw IllegalArgumentException("store id '$storeId' is not a number")
                client.store(id).let { StoreInformation(storeId, it.address.street, address(it.address)) }
            } catch (e: Exception) {
                logger.warn("No store details for store={}; events are written without them: {}", storeId, e.message)
                null
            }
        cache.put(storeId, Lookup(store), if (store != null) properties.store.cacheTtl else FAILURE_TTL)
        return store
    }

    private fun address(a: AhStoreResponse.Address): String =
        listOf(
            "${a.street} ${a.houseNumber}${a.houseNumberExtra ?: ""}",
            "${a.postalCode} ${a.city}",
            COUNTRIES[a.countryCode].orEmpty(),
        ).filter { it.isNotBlank() }.joinToString(", ")

    private companion object {
        val FAILURE_TTL: Duration = Duration.ofMinutes(15)
        val COUNTRIES = mapOf("NLD" to "Nederland", "BEL" to "België", "DEU" to "Duitsland")
    }
}
