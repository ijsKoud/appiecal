package nl.klrnbk.daan.appiecal.apps.sync.api.controller

/** The scope every route needs; the token subject (`authentication.name`) is the app user id. */
const val USE = "hasAuthority('SCOPE_klrnbk:appiecal')"

/** [USE] plus a service-account token: for the CronJob and the other services. */
const val SERVICE = "$USE and hasAuthority('SCOPE_goauthentik.io/service-account')"
