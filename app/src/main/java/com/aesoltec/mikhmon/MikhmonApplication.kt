package com.aesoltec.mikhmon

import android.app.Application
import android.content.Context
import com.aesoltec.mikhmon.core.security.SecureStore
import com.aesoltec.mikhmon.data.LogoRepository
import com.aesoltec.mikhmon.data.PreferencesRepository
import com.aesoltec.mikhmon.data.RouterProfileRepository
import com.aesoltec.mikhmon.data.VoucherTemplateStore
import com.aesoltec.mikhmon.domain.RouterSessionManager
import com.aesoltec.mikhmon.ui.i18n.LangRepository

/** Conteneur de dépendances manuel de l'application. */
class AppContainer(context: Context) {
    private val secureStore = SecureStore(context)
    val profileRepository = RouterProfileRepository(secureStore)
    val preferences = PreferencesRepository(context)
    val session = RouterSessionManager()
    val lang = LangRepository(context)
    val voucherTemplates = VoucherTemplateStore(context)
    val logos = LogoRepository(context)
}

class MikhmonApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
