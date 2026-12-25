package com.calmtodo.app.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.calmtodo.app.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = BrandIndigoSoft,
    onPrimaryContainer = BrandIndigo,
    secondary = AccentSage,
    onSecondary = Color.White,
    secondaryContainer = AccentSageSoft,
    onSecondaryContainer = AccentSage,
    tertiary = AccentAmber,
    onTertiary = Color.White,
    tertiaryContainer = AccentAmberSoft,
    onTertiaryContainer = AccentAmber,
    error = AccentCoral,
    onError = Color.White,
    errorContainer = AccentCoralSoft,
    onErrorContainer = AccentCoral,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = LightOutline
)

private val DarkColors = darkColorScheme(
    primary = BrandIndigoDark,
    onPrimary = Color(0xFF101538),
    primaryContainer = BrandIndigoDarkContainer,
    onPrimaryContainer = Color(0xFFD5DAFF),
    secondary = Color(0xFF6ED2A0),
    onSecondary = Color(0xFF0A2B1B),
    secondaryContainer = Color(0xFF183628),
    onSecondaryContainer = Color(0xFFA7E8C5),
    tertiary = Color(0xFFF6B756),
    onTertiary = Color(0xFF332000),
    tertiaryContainer = Color(0xFF382914),
    onTertiaryContainer = Color(0xFFFBD89A),
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF3B0E0E),
    errorContainer = Color(0xFF3D1A1A),
    onErrorContainer = Color(0xFFFFC1C1),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline
)

@Composable
fun CalmTodoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CalmTypography,
        shapes = CalmShapes,
        content = content
    )
}
