package com.conceptforge.platform.jvm

import com.conceptforge.ProgressStorage
import java.nio.file.Files
import java.nio.file.Path

/** JVM file-backed storage for desktop and tests. Android supplies a Context-backed adapter. */
class JvmFileStorage(val path: Path) : ProgressStorage {
    override fun read(): String? = if (Files.exists(path)) Files.readString(path) else null

    override fun write(text: String) {
        path.toAbsolutePath().parent?.let { Files.createDirectories(it) }
        Files.writeString(path, text)
    }
}
