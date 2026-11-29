package com.tonial.controlefinanceiro.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val GrafiteLightColorScheme = lightColorScheme(
    primary = GrafitePrimary,        // #FF8A3D (laranja de ação)
    onPrimary = GrafiteOnPrimary,    // texto escuro sobre o laranja
    primaryContainer = GrafitePrimarySoft,
    onPrimaryContainer = GrafiteInk,

    secondary = GrafiteSecondary,
    onSecondary = GrafiteSurface,
    secondaryContainer = GrafiteSurface200,
    onSecondaryContainer = GrafiteInk,

    tertiary = GrafiteTertiary,
    onTertiary = Color.White,
    tertiaryContainer = GrafiteSurface200,
    onTertiaryContainer = GrafiteInk,

    background = GrafiteSurface,     // #F3F3F1 (fundo grafite claro)
    onBackground = GrafiteInk,

    surface = GrafiteSurface,
    onSurface = GrafiteInk,

    surfaceVariant = GrafiteSurface200,
    onSurfaceVariant = GrafiteInkMuted,

    surfaceContainer = GrafiteSurface,
    surfaceContainerLow = GrafiteSurface,
    surfaceContainerLowest = GrafiteSurface,
    surfaceContainerHigh = GrafiteSurface200,
    surfaceContainerHighest = GrafiteSurface300,

    surfaceTint = Color.Transparent,

    outline = GrafiteTertiary,
    outlineVariant = GrafiteBorder
)

private val GrafiteDarkColorScheme = darkColorScheme(
    primary = GrafitePrimary,        // mesmo laranja de ação do claro
    onPrimary = GrafiteOnPrimary,
    primaryContainer = GrafitePrimarySoftDark,
    onPrimaryContainer = GrafiteInkDark,

    secondary = GrafiteSecondaryDark,
    onSecondary = GrafiteSurfaceDark,
    secondaryContainer = GrafiteBorderDark,
    onSecondaryContainer = GrafiteInkDark,

    tertiary = GrafiteInkMutedDark,
    onTertiary = GrafiteSurfaceDark,
    tertiaryContainer = GrafiteSurface200Dark,
    onTertiaryContainer = GrafiteInkDark,

    background = GrafiteSurfaceDark, // #232528 (grafite)
    onBackground = GrafiteInkDark,

    surface = GrafiteSurfaceDark,
    onSurface = GrafiteInkDark,

    surfaceVariant = GrafiteSurface200Dark,
    onSurfaceVariant = GrafiteInkMutedDark,

    surfaceContainer = GrafiteSurface200Dark,
    surfaceContainerLow = GrafiteSurfaceContainerLowDark,
    surfaceContainerLowest = GrafiteSurfaceContainerLowestDark,
    surfaceContainerHigh = GrafiteSurfaceContainerHighDark,
    surfaceContainerHighest = GrafiteSurfaceContainerHighestDark,

    surfaceTint = Color.Transparent,

    outline = GrafiteTertiary,
    outlineVariant = GrafiteBorderDark
)

// "Rounded Eight": 8dp em todos os níveis, inclusive extraSmall/extraLarge
// (FloatingActionButton usa o token extraLarge — sem isso ele cairia no círculo padrão do M3).
val GrafiteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun ControleFinanceiroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GrafiteDarkColorScheme else GrafiteLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window

            // Barra de status segue o esquema ativo em vez de ficar hardcoded em laranja.
            window.statusBarColor = colorScheme.primary.toArgb()

            // Ícones escuros sobre o laranja claro, nos dois modos.
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GrafiteShapes,
        content = content
    )
}
