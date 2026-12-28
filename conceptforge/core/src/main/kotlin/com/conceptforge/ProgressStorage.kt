package com.conceptforge

/**
 * Platform storage for saved progress. The core never touches the filesystem. Android uses
 * `context.filesDir`; desktop and tests use `JvmFileStorage` or an in-memory fake. Implementations
 * must be safe to call off the UI thread.
 */
interface ProgressStorage {
    /** Returns the saved JSON, or null when nothing has been saved yet. */
    fun read(): String?

    fun write(text: String)
}
