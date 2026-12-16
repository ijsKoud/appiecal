package nl.klrnbk.daan.appiecal.apps.idp.datasource

/** How a stored Entra login is doing. */
enum class LinkState {
    /** Tokens work. */
    LINKED,

    /** The last refresh failed for a reason that may pass (network, Entra down); it is tried again. */
    DEGRADED,

    /** Entra rejected the refresh token. Only a new login helps. */
    NEEDS_RELINK,
}
