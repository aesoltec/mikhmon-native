package com.aesoltec.mikhmon.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.aesoltec.mikhmon.R

/** Thèmes Mikhmon d'origine : dark, light, blue, green, pink. */
enum class MikhmonTheme(val key: String, val primary: Color, val isDark: Boolean) {
    BLUE("blue", Color(0xFF008BC9), false),
    DARK("dark", Color(0xFF3A4149), true),
    GREEN("green", Color(0xFF4DBD74), false),
    LIGHT("light", Color(0xFF008BC9), false),
    PINK("pink", Color(0xFFE83E8C), false);

    val panelHeader: Color get() = when (this) {
        BLUE -> Color(0xFF008BC9)
        DARK -> Color(0xFF343B41)
        GREEN -> Color(0xFF57CC80)
        LIGHT -> Color(0xFFF5F6F7)
        PINK -> Color(0xFFFAB3D3)
    }

    companion object {
        fun fromKey(key: String?): MikhmonTheme = entries.firstOrNull { it.key == key } ?: BLUE
    }
}

data class MikhmonColors(
    val theme: MikhmonTheme,
    val success: Color = Color(0xFF2E7D32),
    val warning: Color = Color(0xFFF9A825),
    val danger: Color = Color(0xFFC62828),
    val online: Color = Color(0xFF2E7D32),
    val offline: Color = Color(0xFFC62828),
)

val LocalMikhmonColors = staticCompositionLocalOf { MikhmonColors(MikhmonTheme.BLUE) }

/** Police Lato, utilisée par l'interface Mikhmon d'origine. */
private val MikhmonFont = FontFamily(Font(R.font.lato_regular))

private fun latoTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = MikhmonFont),
        displayMedium = base.displayMedium.copy(fontFamily = MikhmonFont),
        displaySmall = base.displaySmall.copy(fontFamily = MikhmonFont),
        headlineLarge = base.headlineLarge.copy(fontFamily = MikhmonFont),
        headlineMedium = base.headlineMedium.copy(fontFamily = MikhmonFont),
        headlineSmall = base.headlineSmall.copy(fontFamily = MikhmonFont),
        titleLarge = base.titleLarge.copy(fontFamily = MikhmonFont),
        titleMedium = base.titleMedium.copy(fontFamily = MikhmonFont),
        titleSmall = base.titleSmall.copy(fontFamily = MikhmonFont),
        bodyLarge = base.bodyLarge.copy(fontFamily = MikhmonFont),
        bodyMedium = base.bodyMedium.copy(fontFamily = MikhmonFont),
        bodySmall = base.bodySmall.copy(fontFamily = MikhmonFont),
        labelLarge = base.labelLarge.copy(fontFamily = MikhmonFont),
        labelMedium = base.labelMedium.copy(fontFamily = MikhmonFont),
        labelSmall = base.labelSmall.copy(fontFamily = MikhmonFont),
    )
}

@Composable
fun MikhmonTheme(themeKey: String, darkSystem: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val theme = MikhmonTheme.fromKey(themeKey)
    val dark = theme.isDark
    val scheme = if (dark) {
        darkColorScheme(
            primary = theme.primary,
            secondary = theme.primary,
            background = Color(0xFF1E2226),
            surface = Color(0xFF262B31),
            surfaceVariant = Color(0xFF313840),
        )
    } else {
        lightColorScheme(
            primary = theme.primary,
            secondary = theme.primary,
            background = if (theme == MikhmonTheme.PINK) Color(0xFFFFF0F6) else Color(0xFFF4F6F9),
            surface = if (theme == MikhmonTheme.PINK) Color(0xFFFFE6F1) else Color.White,
            surfaceVariant = Color(0xFFE9EDF2),
        )
    }
    CompositionLocalProvider(LocalMikhmonColors provides MikhmonColors(theme)) {
        MaterialTheme(colorScheme = scheme, typography = latoTypography(), content = content)
    }
}
