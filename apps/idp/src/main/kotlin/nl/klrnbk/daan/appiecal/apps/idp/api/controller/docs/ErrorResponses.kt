package nl.klrnbk.daan.appiecal.apps.idp.api.controller.docs

import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse

private const val PROBLEM = "application/problem+json"

/** The user has no Entra login yet. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "404",
    description = "No Entra login is linked to this user",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(
                    value = """{"type":"about:blank","title":"Not Found","status":404,"detail":"No Entra login is linked to this user","instance":"/v1/token/access-token/me"}""",
                ),
            ],
        ),
    ],
)
annotation class NotLinkedResponse

/** Entra rejected the stored login; the front-end should send the user through the login again. Recognise it by `code`. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "409",
    description = "Entra no longer accepts the stored login: the user must log in again (`code` is `entra-relink-required`)",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(
                    value = """{"type":"about:blank","title":"Entra login must be renewed","status":409,"detail":"Entra no longer accepts the stored login; log in again","instance":"/v1/token/access-token/me","code":"entra-relink-required"}""",
                ),
            ],
        ),
    ],
)
annotation class RelinkRequiredResponse

/** Entra is down and the token had already expired. Passes by itself. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "503",
    description = "Entra cannot be reached and the token has expired; try again later",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(
                    value = """{"type":"about:blank","title":"Service Unavailable","status":503,"detail":"Could not refresh the Entra token; try again later","instance":"/v1/token/access-token/me"}""",
                ),
            ],
        ),
    ],
)
annotation class EntraUnavailableResponse
