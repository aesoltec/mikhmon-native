package com.aesoltec.mikhmon.core.routeros

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate

/**
 * Transport de l'API binaire RouterOS (TCP/8728 ou API-SSL/8729).
 *
 * Le protocole est composé de "phrases": une suite de mots terminée par un mot vide.
 * Chaque mot est préfixé par sa longueur encodée sur 1 à 5 octets.
 *
 * La session reste ouverte pour exécuter plusieurs commandes successives.
 */
class RouterOsClient(
    private val host: String,
    private val port: Int = DEFAULT_PORT,
    private val useTls: Boolean = false,
    /** Accepte un certificat non vérifiable (auto-signé). Désactivé par défaut. */
    private val allowInsecureTls: Boolean = false,
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 20_000,
) : Closeable {

    private var socket: Socket? = null
    private var input: BufferedInputStream? = null
    private var output: BufferedOutputStream? = null

    val isConnected: Boolean
        get() = socket?.let { it.isConnected && !it.isClosed } == true

    /**
     * Ouvre la connexion et s'authentifie. Gère le login moderne (RouterOS >= 6.43)
     * et l'ancien défi MD5 (RouterOS < 6.43).
     */
    @Synchronized
    fun connect(username: String, password: String) {
        check(!isConnected) { "Une connexion est déjà ouverte." }
        val raw = Socket()
        try {
            raw.connect(InetSocketAddress(host, port), connectTimeoutMs)
            raw.soTimeout = readTimeoutMs
            raw.tcpNoDelay = true
            val connected: Socket = if (useTls) wrapTls(raw) else raw
            socket = connected
            input = BufferedInputStream(connected.getInputStream())
            output = BufferedOutputStream(connected.getOutputStream())

            writeSentence(listOf("/login", "=name=$username", "=password=$password"))
            val login = readReply()
            when {
                login.type == "!trap" || login.type == "!fatal" ->
                    throw RouterOsException(login.message ?: "Échec d'authentification RouterOS")

                login.attributes["ret"] != null -> {
                    // RouterOS < 6.43: défi MD5.
                    val challenge = login.attributes.getValue("ret")
                    val digest = MessageDigest.getInstance("MD5")
                        .digest(byteArrayOf(0) + password.toByteArray(Charsets.UTF_8) + challenge.hexToBytes())
                    val response = digest.toHexString()
                    writeSentence(listOf("/login", "=name=$username", "=response=00$response"))
                    val second = readReply()
                    if (second.type == "!trap" || second.type == "!fatal") {
                        throw RouterOsException(second.message ?: "Échec d'authentification RouterOS")
                    }
                }
            }
        } catch (e: Exception) {
            runCatching { raw.close() }
            socket = null
            input = null
            output = null
            throw when (e) {
                is RouterOsException -> e
                is IOException -> RouterOsException("Connexion impossible à $host:$port : ${e.message}", cause = e, isConnectionError = true)
                else -> e
            }
        }
    }

    /** Exécute une commande et retourne toutes les lignes `!re` de la réponse. */
    @Synchronized
    fun command(words: List<String>): List<Map<String, String>> {
        check(isConnected) { "Non connecté au routeur." }
        try {
            writeSentence(words)
            return readCommandReply()
        } catch (e: IOException) {
            throw RouterOsException("Connexion perdue : ${e.message}", cause = e, isConnectionError = true)
        }
    }

    fun command(vararg words: String): List<Map<String, String>> = command(words.toList())

    // ------------------------------------------------------------------ lecture

    private fun readCommandReply(): List<Map<String, String>> {
        val rows = mutableListOf<Map<String, String>>()
        while (true) {
            val reply = readReply()
            when (reply.type) {
                "!re" -> rows += reply.attributes
                "!done" -> {
                    // Réponses scalaires (count-only, action) : RouterOS renvoie la valeur dans `ret`.
                    if (rows.isEmpty()) {
                        reply.attributes["ret"]?.let { rows += mapOf("ret" to it) }
                    }
                    return rows
                }
                "!trap", "!fatal" -> throw RouterOsException(
                    reply.message ?: "Commande RouterOS refusée", reply.trapCategory
                )
                else -> Unit
            }
        }
    }

    private class Reply(
        val type: String?,
        val attributes: Map<String, String>,
    ) {
        val message: String? get() = attributes["message"]
        val trapCategory: String? get() = attributes["category"]
    }

    private fun readReply(): Reply {
        val attributes = linkedMapOf<String, String>()
        var type: String? = null
        while (true) {
            val size = readLength()
            if (size == 0) return Reply(type, attributes)
            val word = readWord(size)
            when {
                word.startsWith("!") -> type = word
                word.startsWith("=") -> {
                    val split = word.indexOf('=', 1)
                    if (split > 1) attributes[word.substring(1, split)] = word.substring(split + 1)
                }
                word.startsWith(".tag") -> Unit // réponse étiquetée: non utilisé ici
            }
        }
    }

    private fun readWord(size: Int): String {
        val bytes = ByteArray(size)
        var offset = 0
        val stream = input ?: throw RouterOsException("Connexion fermée.", isConnectionError = true)
        while (offset < size) {
            val read = stream.read(bytes, offset, size - offset)
            if (read < 0) throw RouterOsException("Le routeur a fermé la connexion.", isConnectionError = true)
            offset += read
        }
        return bytes.toString(Charsets.UTF_8)
    }

    private fun readLength(): Int {
        val first = readByte()
        return when {
            first and 0x80 == 0 -> first
            first and 0xC0 == 0x80 -> ((first and 0x3F) shl 8) or readByte()
            first and 0xE0 == 0xC0 -> ((first and 0x1F) shl 16) or (readByte() shl 8) or readByte()
            first and 0xF0 == 0xE0 -> ((first and 0x0F) shl 24) or (readByte() shl 16) or (readByte() shl 8) or readByte()
            first == 0xF0 -> (readByte() shl 24) or (readByte() shl 16) or (readByte() shl 8) or readByte()
            else -> throw RouterOsException("Préfixe de longueur RouterOS invalide.")
        }
    }

    private fun readByte(): Int {
        val stream = input ?: throw RouterOsException("Connexion fermée.", isConnectionError = true)
        val value = stream.read()
        if (value < 0) throw RouterOsException("Le routeur a fermé la connexion.", isConnectionError = true)
        return value
    }

    // ---------------------------------------------------------------- écriture

    private fun writeSentence(words: List<String>) {
        val stream = output ?: throw RouterOsException("Connexion fermée.")
        words.forEach { word ->
            val bytes = word.toByteArray(Charsets.UTF_8)
            writeLength(bytes.size)
            stream.write(bytes)
        }
        stream.write(0)
        stream.flush()
    }

    private fun writeLength(length: Int) {
        val stream = output ?: throw RouterOsException("Connexion fermée.")
        when {
            length < 0x80 -> stream.write(length)
            length < 0x4000 -> {
                stream.write((length shr 8) or 0x80)
                stream.write(length)
            }
            length < 0x200000 -> {
                stream.write((length shr 16) or 0xC0)
                stream.write(length shr 8)
                stream.write(length)
            }
            length < 0x10000000 -> {
                stream.write((length shr 24) or 0xE0)
                stream.write(length shr 16)
                stream.write(length shr 8)
                stream.write(length)
            }
            else -> {
                stream.write(0xF0)
                stream.write(length shr 24)
                stream.write(length shr 16)
                stream.write(length shr 8)
                stream.write(length)
            }
        }
    }

    // ------------------------------------------------------------------- TLS

    private fun wrapTls(raw: Socket): SSLSocket {
        val factory: SSLSocketFactory = if (allowInsecureTls) insecureFactory() else SSLContext.getDefault().socketFactory
        val ssl = factory.createSocket(raw, host, port, true) as SSLSocket
        if (!allowInsecureTls) {
            val params = ssl.sslParameters
            params.endpointIdentificationAlgorithm = "HTTPS"
            ssl.sslParameters = params
        }
        ssl.startHandshake()
        return ssl
    }

    private fun insecureFactory(): SSLSocketFactory {
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        val context = SSLContext.getInstance("TLS")
        context.init(null, trustAll, null)
        return context.socketFactory
    }

    // ------------------------------------------------------------------ fermeture

    @Synchronized
    override fun close() {
        runCatching { socket?.close() }
        socket = null
        input = null
        output = null
    }

    companion object {
        const val DEFAULT_PORT = 8728
        const val DEFAULT_TLS_PORT = 8729

        private fun ByteArray.toHexString() = joinToString("") { "%02x".format(it) }
        private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
