package com.aesoltec.mikhmon.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.AppContainer
import com.aesoltec.mikhmon.core.routeros.RouterOsClient
import com.aesoltec.mikhmon.data.model.RouterProfile
import com.aesoltec.mikhmon.domain.RouterSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** État global: accès administrateur Mikhmon, langue, thème, profils et session RouterOS. */
class AppViewModel(private val container: AppContainer) : ViewModel() {

    private val _adminLoggedIn = MutableStateFlow(false)
    val adminLoggedIn: StateFlow<Boolean> = _adminLoggedIn.asStateFlow()

    private val _language = MutableStateFlow(container.preferences.language)
    val language: StateFlow<String> = _language.asStateFlow()

    private val _theme = MutableStateFlow(container.preferences.theme)
    val theme: StateFlow<String> = _theme.asStateFlow()

    private val _profiles = MutableStateFlow(container.profileRepository.loadAll())
    val profiles: StateFlow<List<RouterProfile>> = _profiles.asStateFlow()

    val sessionState: StateFlow<RouterSessionState> = container.session.state
    val lang = container.lang
    val session = container.session
    val preferences = container.preferences
    val voucherTemplates = container.voucherTemplates
    val logos = container.logos

    /** Profil du routeur actuellement connecté. */
    val activeProfile: RouterProfile?
        get() = (sessionState.value as? RouterSessionState.Connected)?.profile

    fun loginAdmin(username: String, password: String): Boolean {
        val ok = username.trim() == container.preferences.adminUsername &&
            container.preferences.verifyAdminPassword(password)
        _adminLoggedIn.value = ok
        return ok
    }

    fun logoutAdmin() {
        _adminLoggedIn.value = false
        viewModelScope.launch { container.session.disconnect() }
    }

    fun setLanguage(code: String) {
        container.preferences.language = code
        _language.value = code
    }

    fun setTheme(key: String) {
        container.preferences.theme = key
        _theme.value = key
    }

    fun refreshProfiles() {
        _profiles.value = container.profileRepository.loadAll()
    }

    fun saveProfile(profile: RouterProfile) {
        container.profileRepository.upsert(profile)
        refreshProfiles()
    }

    fun deleteProfile(id: String) {
        container.profileRepository.delete(id)
        refreshProfiles()
    }

    fun connect(profile: RouterProfile, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = container.session.connect(profile)
            if (result.isSuccess) container.preferences.lastProfileId = profile.id
            onResult(result)
        }
    }

    /** Teste une configuration sans remplacer la session active. */
    fun testConnection(profile: RouterProfile, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val client = RouterOsClient(
                        host = profile.host,
                        port = profile.port,
                        useTls = profile.useTls,
                        allowInsecureTls = profile.allowInsecureTls,
                    )
                    try {
                        client.connect(profile.username, profile.password)
                        client.command("/system/identity/print").firstOrNull()?.get("name") ?: profile.name
                    } finally {
                        client.close()
                    }
                }
            }
            onResult(result)
        }
    }

    fun disconnect() {
        viewModelScope.launch { container.session.disconnect() }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppViewModel(container) }
        }
    }
}
