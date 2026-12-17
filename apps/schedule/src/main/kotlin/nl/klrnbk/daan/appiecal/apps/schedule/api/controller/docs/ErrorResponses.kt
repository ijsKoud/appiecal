package nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs

import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse

private const val PROBLEM = "application/problem+json"

/** The period is backwards or longer than allowed. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description = "end-date is not after start-date, or the period is longer than allowed",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(value = """{"type":"about:blank","title":"Bad Request","status":400,"detail":"The period may be at most 92 days","instance":"/v1/schedule/me"}"""),
            ],
        ),
    ],
)
annotation class InvalidPeriodResponse

/** The user has no working AH login. The front-end recognises it by `code` and sends the user through the login. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "409",
    description = "The user has no working AH login: `code` is `entra-not-linked` or `entra-relink-required`",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(
                    value = """{"type":"about:blank","title":"AH login required","status":409,"detail":"The AH login of the user no longer works; log in again","instance":"/v1/sync/alice","code":"entra-relink-required"}""",
                ),
            ],
        ),
    ],
)
annotation class LoginRequiredResponse

/** AH or the idp service is down or answered something we cannot use. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "503",
    description = "AH or the idp service cannot be reached; try again later (a 502 means they answered something unusable)",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(value = """{"type":"about:blank","title":"Service Unavailable","status":503,"detail":"AH cannot be reached right now; try again later","instance":"/v1/sync/alice"}"""),
            ],
        ),
    ],
)
annotation class UpstreamUnavailableResponse
