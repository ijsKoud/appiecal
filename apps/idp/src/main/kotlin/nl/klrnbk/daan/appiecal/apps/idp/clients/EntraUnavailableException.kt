package nl.klrnbk.daan.appiecal.apps.idp.clients

/** Entra did not answer or answered 5xx. Worth trying again later. */
class EntraUnavailableException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
