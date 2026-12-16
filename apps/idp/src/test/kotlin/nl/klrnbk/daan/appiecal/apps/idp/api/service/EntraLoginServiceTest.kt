package nl.klrnbk.daan.appiecal.apps.idp.api.service

import nl.klrnbk.daan.appiecal.apps.idp.config.EntraProperties
import kotlin.test.Test
import kotlin.test.assertEquals

class EntraLoginServiceTest {
    @Test
    fun `builds the login url with every parameter`() {
        val properties = EntraProperties("https://login.example/page", "https://entra.example", "tenant-1", "client-1", "openid offline_access", "http://localhost")

        assertEquals(
            "https://login.example/page?client_id=client-1&tenant_id=tenant-1&scope=openid%20offline_access" +
                "&redirect_uri=http://localhost&response_mode=query&response_type=code&prompt=login",
            EntraLoginService(properties).loginUrl(),
        )
    }
}
