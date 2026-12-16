package nl.klrnbk.daan.appiecal.apps.idp.clients

/** Entra answered 4xx: it will not accept this code or refresh token, retrying does not help. */
class EntraRejectedException(
    val error: String,
    description: String?,
) : RuntimeException("Entra rejected the request: $error${description?.let { " ($it)" } ?: ""}") {
    /** The user must log in again, as opposed to a mistake in our own request such as `invalid_client`. */
    val needsLogin get() = error in LOGIN_ERRORS

    private companion object {
        val LOGIN_ERRORS = setOf("invalid_grant", "interaction_required", "consent_required", "login_required")
    }
}
