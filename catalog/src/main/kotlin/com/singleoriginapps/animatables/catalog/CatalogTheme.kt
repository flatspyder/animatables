package com.singleoriginapps.animatables.catalog

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF4D6354), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6DE), onPrimaryContainer = Color(0xFF1E2D22),
    secondary = Color(0xFF62615A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E5DE), onSecondaryContainer = Color(0xFF24231F),
    tertiary = Color(0xFF8D5843), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF4DFD6), onTertiaryContainer = Color(0xFF381C11),
    background = Color(0xFFF8F7F4), onBackground = Color(0xFF1E221F),
    surface = Color(0xFFF8F7F4), onSurface = Color(0xFF1E221F),
    surfaceVariant = Color(0xFFDFE1DC), onSurfaceVariant = Color(0xFF545B55),
    surfaceTint = Color(0xFF4D6354),
    surfaceBright = Color(0xFFFAF9F6), surfaceDim = Color(0xFFD4D3CC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFEEEA),
    surfaceContainer = Color(0xFFE7E6E0),
    surfaceContainerHigh = Color(0xFFE1E0DA),
    surfaceContainerHighest = Color(0xFFDAD9D2),
    outline = Color(0xFF727973), outlineVariant = Color(0xFFD5D8D3),
    inverseSurface = Color(0xFF2C302D), inverseOnSurface = Color(0xFFF0EFEA),
    inversePrimary = Color(0xFFB1CBB8),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFB1CBB8), onPrimary = Color(0xFF1D3324),
    primaryContainer = Color(0xFF33483A), onPrimaryContainer = Color(0xFFDCE6DE),
    secondary = Color(0xFFC8C6BC), onSecondary = Color(0xFF2F2E28),
    secondaryContainer = Color(0xFF3E3D37), onSecondaryContainer = Color(0xFFE7E5DC),
    tertiary = Color(0xFFE5B4A0), onTertiary = Color(0xFF4A2516),
    tertiaryContainer = Color(0xFF543225), onTertiaryContainer = Color(0xFFF7E1D8),
    background = Color(0xFF131614), onBackground = Color(0xFFE2E6E3),
    surface = Color(0xFF131614), onSurface = Color(0xFFE2E6E3),
    surfaceVariant = Color(0xFF414842), onSurfaceVariant = Color(0xFFB6BDB7),
    surfaceTint = Color(0xFFB1CBB8),
    surfaceBright = Color(0xFF39403A), surfaceDim = Color(0xFF131614),
    surfaceContainerLowest = Color(0xFF0E110F),
    surfaceContainerLow = Color(0xFF1B1F1C),
    surfaceContainer = Color(0xFF242925),
    surfaceContainerHigh = Color(0xFF2C322D),
    surfaceContainerHighest = Color(0xFF363D37),
    outline = Color(0xFF8C938D), outlineVariant = Color(0xFF3C443E),
    inverseSurface = Color(0xFFE2E6E3), inverseOnSurface = Color(0xFF2C302D),
    inversePrimary = Color(0xFF4D6354),
)

@Composable
internal fun CatalogTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(colorScheme = if (dark) Dark else Light, content = content)
}
