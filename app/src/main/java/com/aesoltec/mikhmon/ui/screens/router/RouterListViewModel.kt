package com.aesoltec.mikhmon.ui.screens.router

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.core.routeros.RouterOsException
import com.aesoltec.mikhmon.domain.RouterSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Chargeur générique pour les écrans qui affichent une table RouterOS
 * et exécutent des commandes simples (activer, supprimer, déconnecter...).
 */
class RouterListViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val rows: List<Map<String, String>> = emptyList(),
        val error: String? = null,
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var path: String = ""
    private var attributes: List<String> = emptyList()

    fun load(path: String, attributes: List<String> = emptyList()) {
        this.path = path
        this.attributes = attributes
        reload()
    }

    fun reload() {
        if (path.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                val rows = session.command(listOf(path) + attributes)
                _state.value = UiState(rows = rows)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.friendlyMessage())
            }
        }
    }

    /** Exécute une commande puis recharge la liste (avec message de succès optionnel). */
    fun execute(command: List<String>, successMessage: String? = null, reload: Boolean = true) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                session.command(command)
                val rows = if (reload && path.isNotBlank()) session.command(listOf(path) + attributes) else _state.value.rows
                _state.value = UiState(rows = rows, message = successMessage)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.friendlyMessage())
            }
        }
    }

    fun executeSequence(commands: List<List<String>>, successMessage: String? = null) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                commands.forEach { session.command(it) }
                val rows = if (path.isNotBlank()) session.command(listOf(path) + attributes) else emptyList()
                _state.value = UiState(rows = rows, message = successMessage)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.friendlyMessage())
            }
        }
    }

    /** Action sur mesure (résolutions d'id, nettoyages multi-étapes) puis rechargement de la liste. */
    fun runCustom(successMessage: String? = null, block: suspend (RouterSessionManager) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null)
            try {
                block(session)
                val rows = if (path.isNotBlank()) session.command(listOf(path) + attributes) else emptyList()
                _state.value = UiState(rows = rows, message = successMessage)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.friendlyMessage())
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { RouterListViewModel(session) }
        }
    }
}

fun Exception.friendlyMessage(): String = when (this) {
    is RouterOsException -> message ?: "Erreur RouterOS"
    else -> message ?: "Erreur inattendue"
}
