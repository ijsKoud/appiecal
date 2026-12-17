package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

/** The GraphQL request for one store's name and address. */
class AhStoreQuery(
    storeId: Int,
) {
    val operationName: String = "StoresInformation"
    val variables: Map<String, Any> = mapOf("id" to storeId)
    val query: String =
        """
        query StoresInformation(${"$"}id: Int!) {
          storesInformation(id: ${"$"}id) {
              id
              name
              address {
                city
                countryCode
                houseNumber
                houseNumberExtra
                postalCode
                street
              }
              storeType
          }
        }
        """.trimIndent()
}
