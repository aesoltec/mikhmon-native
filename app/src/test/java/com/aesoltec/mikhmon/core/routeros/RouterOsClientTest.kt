package com.aesoltec.mikhmon.core.routeros

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.security.MessageDigest
import kotlin.concurrent.thread

/**
 * Test du transport RouterOS contre un faux routeur local qui parle le protocole
 * binaire (phrases préfixées par leur longueur).
 */
class RouterOsClientTest {

    private fun OutputStream.writeWord(word: String) {
        val bytes = word.toByteArray(Charsets.UTF_8)
        require(bytes.size < 0x80) { "mot de test trop long" }
        write(bytes.size)
        write(bytes)
    }

    private fun OutputStream.writeSentence(vararg words: String) {
        words.forEach { writeWord(it) }
        write(0)
        flush()
    }

    private fun InputStream.readWord(): String? {
        val first = read()
        if (first < 0) return null
        require(first < 0x80) { "longueur de test non gérée" }
        if (first == 0) return ""
        val bytes = ByteArray(first)
        var offset = 0
        while (offset < first) {
            val read = read(bytes, offset, first - offset)
            if (read < 0) return null
            offset += read
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun InputStream.readSentence(): List<String> {
        val words = mutableListOf<String>()
        while (true) {
            val word = readWord() ?: return words
            if (word.isEmpty()) return words
            words += word
        }
    }

    /** Lance un faux routeur en thread et propage ses erreurs d'assertion au test. */
    private fun withFakeRouter(
        handler: (InputStream, OutputStream) -> Unit,
        block: (RouterOsClient) -> Unit,
    ) {
        val server = ServerSocket(0)
        var serverError: Throwable? = null
        val serverThread = thread {
            try {
                server.accept().use { socket -> handler(socket.getInputStream(), socket.getOutputStream()) }
            } catch (e: Throwable) {
                serverError = e
            }
        }
        val client = RouterOsClient("127.0.0.1", server.localPort)
        try {
            block(client)
        } finally {
            client.close()
            server.close()
            serverThread.join(5_000)
            serverError?.let { throw it }
        }
    }

    @Test
    fun connectsSendsCommandsAndParsesRows() = withFakeRouter(
        handler = { input, output ->
            // Login moderne (RouterOS >= 6.43)
            assertEquals(listOf("/login", "=name=admin", "=password=secret"), input.readSentence())
            output.writeSentence("!done")
            // Commande de lecture
            assertEquals(listOf("/system/identity/print"), input.readSentence())
            output.writeSentence("!re", "=name=TestRouter", "=uptime=1w2d")
            output.writeSentence("!done")
            // Commande en erreur
            input.readSentence()
            output.writeSentence("!trap", "=message=no such item", "=category=2")
            output.writeSentence("!done")
        },
    ) { client ->
        client.connect("admin", "secret")
        val rows = client.command("/system/identity/print")
        assertEquals(1, rows.size)
        assertEquals("TestRouter", rows.first()["name"])
        assertEquals("1w2d", rows.first()["uptime"])
        try {
            client.command("/ip/hotspot/user/add", "=name=x")
            fail("Une erreur RouterOS était attendue")
        } catch (e: RouterOsException) {
            assertEquals("no such item", e.message)
            assertEquals("2", e.category)
        }
    }

    @Test
    fun commandReturnsScalarRetForCountOnly() = withFakeRouter(
        handler = { input, output ->
            input.readSentence()
            output.writeSentence("!done")
            assertEquals(listOf("/ip/hotspot/user/print", "=count-only="), input.readSentence())
            output.writeSentence("!done", "=ret=42")
        },
    ) { client ->
        client.connect("admin", "secret")
        val rows = client.command("/ip/hotspot/user/print", "=count-only=")
        assertEquals("42", rows.first()["ret"])
    }

    @Test
    fun supportsLegacyMd5ChallengeLogin() {
        val challenge = "0123456789abcdef0123456789abcdef"
        withFakeRouter(
            handler = { input, output ->
                input.readSentence()
                output.writeSentence("!done", "=ret=$challenge")
                val second = input.readSentence()
                val digest = MessageDigest.getInstance("MD5").digest(
                    byteArrayOf(0) + "secret".toByteArray() +
                        challenge.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                )
                val expected = "=response=00" + digest.joinToString("") { "%02x".format(it) }
                assertEquals(listOf("/login", "=name=admin", expected), second)
                output.writeSentence("!done")
            },
        ) { client ->
            client.connect("admin", "secret")
            assertTrue(client.isConnected)
        }
    }
}
