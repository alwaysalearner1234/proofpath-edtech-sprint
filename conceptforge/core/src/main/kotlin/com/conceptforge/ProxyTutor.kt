package com.conceptforge

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Configuration for a backend proxy that holds the provider API key. The client never sees or embeds
 * a provider key. [appToken] is optional proxy authentication and must come from secure storage or
 * environment, never from source.
 */
data class ProxyConfig(
    val endpoint: String,
    val model: String = "gpt-4o-mini",
    val appToken: String? = null,
) {
    companion object {
        const val ENV_ENDPOINT = "CONCEPTFORGE_TUTOR_PROXY_URL"
        const val ENV_MODEL = "CONCEPTFORGE_TUTOR_MODEL"
        const val ENV_APP_TOKEN = "CONCEPTFORGE_TUTOR_APP_TOKEN"

        /** HTTPS only, except plain HTTP on localhost for development. */
        fun isSecure(endpoint: String): Boolean {
            val lower = endpoint.lowercase()
            if (lower.startsWith("https://")) return true
            if (!lower.startsWith("http://")) return false
            return lower.startsWith("http://localhost") ||
                lower.startsWith("http://127.0.0.1") ||
                lower.startsWith("http://[::1]")
        }

        /** Returns null when no proxy is configured, so the app stays offline by default. */
        fun fromEnv(env: Map<String, String> = System.getenv()): ProxyConfig? {
            val endpoint = env[ENV_ENDPOINT]?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (!isSecure(endpoint)) return null
            val model = env[ENV_MODEL]?.trim()?.takeIf { it.isNotEmpty() } ?: "gpt-4o-mini"
            val token = env[ENV_APP_TOKEN]?.trim()?.takeIf { it.isNotEmpty() }
            return ProxyConfig(endpoint, model, token)
        }
    }
}

/** Asynchronous, cancellable tutor. Safe to call from the Android main thread inside a lifecycle scope. */
interface AsyncTutor {
    suspend fun explain(prompt: String, source: Source): TutorReply
}

/**
 * Calls a backend proxy that speaks the OpenAI chat-completions shape and adds the provider key
 * server-side. A reply is trusted only if it cites [Source.id]; otherwise the caller keeps the
 * deterministic offline note. Timeouts and transport errors become [TutorReply.Abstain].
 */
class GroundedTutor(
    private val transport: TutorTransport,
    private val config: ProxyConfig,
    private val timeoutMillis: Long = 15_000,
) : AsyncTutor {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun explain(prompt: String, source: Source): TutorReply {
        val result = try {
            withTimeout(timeoutMillis) {
                withContext(Dispatchers.IO) {
                    transport.post(config.endpoint, headers(), buildRequest(prompt, source), timeoutMillis)
                }
            }
        } catch (t: TimeoutCancellationException) {
            return TutorReply.Abstain("Tutor request timed out after ${timeoutMillis}ms.")
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            return TutorReply.Abstain("Tutor request failed: ${t.message ?: t::class.simpleName}")
        }
        if (result.status !in 200..299) return TutorReply.Abstain("Tutor proxy returned HTTP ${result.status}.")
        val content = extractContent(result.body)?.trim().orEmpty()
        if (content.isEmpty()) return TutorReply.Abstain("Tutor proxy returned an empty or malformed reply.")
        if (!content.contains("SOURCE: ${source.id}")) return TutorReply.Abstain("Reply did not cite ${source.id}.")
        return TutorReply.Grounded(content, source.id, source.url)
    }

    private fun headers(): Map<String, String> = config.appToken
        ?.takeIf { it.isNotBlank() }
        ?.let { mapOf("Authorization" to "Bearer $it") }
        ?: emptyMap()

    private fun buildRequest(prompt: String, source: Source): String {
        val system = "You are a concise tutor for linear regression and gradient descent. " +
            "Answer using ONLY the supplied source. If the source is insufficient, say so. " +
            "End with a final line exactly: SOURCE: ${source.id}"
        val user = "Source id: ${source.id}\nTitle: ${source.title}\nPublisher: ${source.publisher}\n" +
            "Note: ${source.note}\n\nLearner evidence: $prompt"
        val root = buildJsonObject {
            put("model", config.model)
            put("temperature", 0.2)
            putJsonArray("messages") {
                addJsonObject { put("role", "system"); put("content", system) }
                addJsonObject { put("role", "user"); put("content", user) }
            }
        }
        return root.toString()
    }

    private fun extractContent(body: String): String? = runCatching {
        json.parseToJsonElement(body).jsonObject["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
    }.getOrNull()
}
