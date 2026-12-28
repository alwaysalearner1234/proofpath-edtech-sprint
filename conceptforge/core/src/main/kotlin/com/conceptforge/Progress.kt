package com.conceptforge

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedAnswer(val questionId: String, val misconception: String, val optionId: String)

@Serializable
data class SavedTransition(
    val misconception: String,
    val previous: String,
    val next: String,
    val questionIds: List<String>,
    val rule: String,
    val reason: String,
    val timestamp: Long,
)

/** On-disk progress. Enums are stored by name so the format stays readable and stable. */
@Serializable
data class ProgressState(
    val version: Int = CURRENT_VERSION,
    val answers: List<SavedAnswer> = emptyList(),
    val studied: List<String> = emptyList(),
    val transitions: List<SavedTransition> = emptyList(),
) {
    companion object { const val CURRENT_VERSION = 1 }
}

/** Serializes [Diagnostics] state to JSON and delegates storage to a [ProgressStorage]. */
object ProgressStore {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(state: ProgressState): String = json.encodeToString(state)
    fun decode(text: String): ProgressState = json.decodeFromString(text)

    fun save(diagnostics: Diagnostics, storage: ProgressStorage) =
        storage.write(encode(diagnostics.snapshot()))

    /** Returns null when nothing has been saved yet. Throws on corrupt or unsupported data. */
    fun loadInto(storage: ProgressStorage, clock: () -> Long = System::currentTimeMillis): Diagnostics? {
        val text = storage.read() ?: return null
        return Diagnostics.restore(decode(text), clock)
    }
}
