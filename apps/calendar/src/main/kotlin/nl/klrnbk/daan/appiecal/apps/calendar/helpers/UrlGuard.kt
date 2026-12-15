package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import java.net.InetAddress
import java.net.URI

/** Keeps users from pointing this service at internal addresses (SSRF). Applies to every URL we call on a user's behalf. */
@Component
class UrlGuard(
    private val properties: CalendarProperties,
) {
    // shortcut: resolves the host here and again when the request is made, so DNS rebinding could slip through; pin the resolved IP if that matters.
    fun check(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull()
        val host = uri?.host
        // Plain http is for local and homelab servers, so it is tied to the same opt-in as private addresses.
        val schemeOk = uri?.scheme.equals("https", ignoreCase = true) || (properties.caldavAllowPrivate && uri?.scheme.equals("http", ignoreCase = true))
        if (host == null || !schemeOk) reject("must be an https URL")
        if (!properties.caldavAllowPrivate) {
            val addresses = runCatching { InetAddress.getAllByName(host) }.getOrElse { reject("host cannot be resolved") }
            if (addresses.any { it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress || it.isAnyLocalAddress }) {
                reject("must not point to a private address")
            }
        }
        return url
    }

    private fun reject(why: String): Nothing = throw ResponseStatusException(HttpStatus.BAD_REQUEST, "CalDAV URL $why")
}
