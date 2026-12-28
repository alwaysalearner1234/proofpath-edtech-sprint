package com.conceptforge

/** Result of an HTTP POST. [status] is the HTTP code; [body] is the raw response text. */
data class HttpResult(val status: Int, val body: String)

/**
 * Platform-supplied HTTP POST. The reusable core never opens a socket itself, so Android can inject
 * its own client. Implementations must be safe to call off the UI thread and must honor
 * [timeoutMillis].
 */
fun interface TutorTransport {
    fun post(url: String, headers: Map<String, String>, body: String, timeoutMillis: Long): HttpResult
}
