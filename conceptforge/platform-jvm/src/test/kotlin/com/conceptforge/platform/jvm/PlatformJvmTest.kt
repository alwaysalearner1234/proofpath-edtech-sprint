package com.conceptforge.platform.jvm

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmFileStorageTest {
    @Test fun writesAndReadsNestedFile() {
        val dir = Files.createTempDirectory("cf-store")
        val path = dir.resolve("nested/progress.json")
        val storage = JvmFileStorage(path)
        assertNull(storage.read())
        storage.write("{\"ok\":true}")
        assertTrue(Files.exists(path))
        assertEquals("{\"ok\":true}", storage.read())
        Files.deleteIfExists(path)
        Files.deleteIfExists(path.parent)
        Files.deleteIfExists(dir)
    }
}

class JavaHttpTransportTest {
    @Test fun postsAndReturnsStatusAndBody() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/echo") { exchange ->
            val body = exchange.requestBody.readBytes().decodeToString()
            val out = "echo:$body".toByteArray()
            exchange.sendResponseHeaders(201, out.size.toLong())
            exchange.responseBody.use { it.write(out) }
        }
        server.start()
        try {
            val port = server.address.port
            val result = JavaHttpTransport().post("http://127.0.0.1:$port/echo", emptyMap(), "hi", 5000)
            assertEquals(201, result.status)
            assertEquals("echo:hi", result.body)
        } finally {
            server.stop(0)
        }
    }
}
