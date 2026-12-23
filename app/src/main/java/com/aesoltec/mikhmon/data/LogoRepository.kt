package com.aesoltec.mikhmon.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/**
 * Logo Hotspot propre à chaque routeur, stocké dans le dossier privé de
 * l'application (équivalent de img/logo-<session>.png pour les vouchers).
 */
class LogoRepository(private val context: Context) {

    fun file(profileId: String): File = File(context.filesDir, "logo-${safeName(profileId)}.png")

    fun exists(profileId: String): Boolean = file(profileId).exists()

    fun load(profileId: String): Bitmap? {
        val file = file(profileId)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    /** Décode l'image choisie, la réduit à 512 px max et l'écrit en PNG. */
    fun save(profileId: String, uri: Uri): Boolean {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) } }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
        var sample = 1
        while (bounds.outWidth / sample > MAX_SIZE || bounds.outHeight / sample > MAX_SIZE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = runCatching {
            resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull() ?: return false
        return runCatching {
            file(profileId).outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }.getOrDefault(false)
    }

    fun delete(profileId: String): Boolean = file(profileId).delete()

    private fun safeName(value: String) = value.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private companion object { const val MAX_SIZE = 512 }
}
