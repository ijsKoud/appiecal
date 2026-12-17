package nl.klrnbk.daan.appiecal.apps.sync.api.controller.docs

import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse

private const val PROBLEM = "application/problem+json"

/** The user has to do something before their calendar can be synced. The front-end recognises the cause by `code`. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "409",
    description =
        "The user has to act first: `code` is `entra-not-linked` or `entra-relink-required` (AH login), " +
            "`calendar-not-linked`, `calendar-not-ready` (no calendar selected, or link again) or `calendar-rejected` (the calendar server refused the credentials)",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(
                    value = """{"type":"about:blank","title":"The user cannot be synced yet","status":409,"detail":"The user has not linked a calendar","instance":"/v1/sync/manual","code":"calendar-not-linked"}""",
                ),
            ],
        ),
    ],
)
annotation class UserBlockedResponse

/** A service this one depends on is down or answered something unusable. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "503",
    description = "The schedule or calendar service cannot be reached; try again later (a 502 means a service answered something unusable, or some events could not be written or removed)",
    content = [
        Content(
            mediaType = PROBLEM,
            examples = [
                ExampleObject(value = """{"type":"about:blank","title":"Service Unavailable","status":503,"detail":"The calendar service is not available; try again later","instance":"/v1/sync/manual"}"""),
            ],
        ),
    ],
)
annotation class UpstreamUnavailableResponse
