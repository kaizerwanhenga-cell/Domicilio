package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

val LocalDarkTheme = staticCompositionLocalOf { false }

private val TeuGostoLightColorScheme = lightColorScheme(
    primary = TgBurgundy,
    onPrimary = TgWhite,
    primaryContainer = TgBurgundySoft,
    onPrimaryContainer = TgBurgundyDark,
    secondary = TgGold,
    onSecondary = TgWhite,
    secondaryContainer = TgGoldSoft,
    onSecondaryContainer = TgTextPrimary,
    tertiary = TgGold,
    onTertiary = TgWhite,
    background = TgLightBackground,
    onBackground = TgTextPrimary,
    surface = TgLightSurface,
    onSurface = TgTextPrimary,
    surfaceVariant = TgLightSurfaceAlt,
    onSurfaceVariant = TgTextSecondary,
    surfaceContainerLowest = TgLightSurface,
    surfaceContainerLow = TgLightSurface,
    surfaceContainer = TgLightSurfaceAlt,
    surfaceContainerHigh = TgLightSurfaceHigh,
    surfaceContainerHighest = TgLightBorder,
    outline = TgLightBorder,
    outlineVariant = TgLightBorder,
    error = TgError,
    onError = TgWhite,
    errorContainer = TgErrorSoft,
    onErrorContainer = TgError
)

private val TeuGostoDarkColorScheme = darkColorScheme(
    primary = TgDarkBurgundy,
    onPrimary = TgWhite,
    primaryContainer = TgDarkBurgundySoft,
    onPrimaryContainer = TgDarkTextPrimary,
    secondary = TgDarkGold,
    onSecondary = TgDarkBackground,
    secondaryContainer = TgDarkGoldSoft,
    onSecondaryContainer = TgDarkTextPrimary,
    tertiary = TgDarkGold,
    onTertiary = TgDarkBackground,
    background = TgDarkBackground,
    onBackground = TgDarkTextPrimary,
    surface = TgDarkSurface,
    onSurface = TgDarkTextPrimary,
    surfaceVariant = TgDarkSurfaceAlt,
    onSurfaceVariant = TgDarkTextSecondary,
    surfaceContainerLowest = TgDarkBackground,
    surfaceContainerLow = TgDarkSurface,
    surfaceContainer = TgDarkSurfaceAlt,
    surfaceContainerHigh = TgDarkSurfaceHigh,
    surfaceContainerHighest = TgDarkBorder,
    outline = TgDarkBorder,
    outlineVariant = TgDarkBorder,
    error = TgDarkBurgundy,
    onError = TgWhite,
    errorContainer = TgDarkErrorSoft,
    onErrorContainer = TgDarkTextPrimary
)

val TeuGostoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TeuGostoTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) TeuGostoDarkColorScheme else TeuGostoLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TeuGostoTypography,
            shapes = TeuGostoShapes,
            content = content
        )
    }
}
