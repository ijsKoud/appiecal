package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

/** AH's answer to [AhStoreQuery]. */
data class AhStoreResponse(
    val data: Data? = null,
) {
    data class Data(
        val storesInformation: Store? = null,
    )

    data class Store(
        val id: Int,
        val name: String? = null,
        val address: Address,
    )

    data class Address(
        val street: String,
        val city: String,
        val postalCode: String,
        val countryCode: String,
        val houseNumber: String,
        val houseNumberExtra: String? = null,
    )
}
