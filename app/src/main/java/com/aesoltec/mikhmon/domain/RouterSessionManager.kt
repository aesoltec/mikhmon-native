package com.aesoltec.mikhmon.domain

import com.aesoltec.mikhmon.core.routeros.RouterOsClient
import com.aesoltec.mikhmon.core.routeros.RouterOsException
import com.aesoltec.mikhmon.data.model.RouterProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface RouterSessionState {
    data object Disconnected : RouterSessionState
    data class Connecting(val profile: RouterProfile) : RouterSessionState
    data class Connected(val profile: RouterProfile, val identity: String) : RouterSessionState
    data class Failed(val profile: RouterProfile, val message: String) : RouterSessionState
}

/**
 * Session RouterOS unique partagée par les écrans: une seule connexion socket,
 * les commandes sont sérialisées par un verrou.
 */
class RouterSessionManager {

    private val mutex = Mutex()
    private var client: RouterOsClient? = null
    private var identity: String = ""

    private val _state = MutableStateFlow<RouterSessionState>(RouterSessionState.Disconnected)
    val state: StateFlow<RouterSessionState> = _state

    val connectedProfile: RouterProfile?
        get() = (state.value as? RouterSessionState.Connected)?.profile

    suspend fun connect(profile: RouterProfile): Result<String> = mutex.withLock {
        disconnectLocked()
        _state.value = RouterSessionState.Connecting(profile)
        try {
            val result = withContext(Dispatchers.IO) {
                val candidate = RouterOsClient(
                    host = profile.host,
                    port = profile.port,
                    useTls = profile.useTls,
                    allowInsecureTls = profile.allowInsecureTls,
                )
                try {
                    candidate.connect(profile.username, profile.password)
                    val identityRows = candidate.command("/system/identity/print")
                    client = candidate
                    identityRows.firstOrNull()?.get("name") ?: profile.name
                } catch (e: Exception) {
                    runCatching { candidate.close() }
                    throw e
                }
            }
            identity = result
            _state.value = RouterSessionState.Connected(profile, result)
            Result.success(result)
        } catch (e: Exception) {
            _state.value = RouterSessionState.Failed(profile, e.message ?: "Connexion impossible")
            Result.failure(e)
        }
    }

    suspend fun command(words: List<String>): List<Map<String, String>> = mutex.withLock {
        val active = client ?: throw IllegalStateException("Non connecté au routeur.")
        try {
            withContext(Dispatchers.IO) { active.command(words) }
        } catch (e: RouterOsException) {
            if (e.isConnectionError) disconnectLocked()
            throw e
        }
    }

    suspend fun command(path: String, vararg attributes: String): List<Map<String, String>> =
        command(listOf(path) + attributes)

    suspend fun disconnect() = mutex.withLock { disconnectLocked() }

    private fun disconnectLocked() {
        runCatching { client?.close() }
        client = null
        identity = ""
        _state.value = RouterSessionState.Disconnected
    }
}
