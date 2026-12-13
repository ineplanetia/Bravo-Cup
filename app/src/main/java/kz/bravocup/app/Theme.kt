package kz.bravocup.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF6A3DF5),
    onPrimary = Color.White,
    secondary = Color(0xFFFF4081),
    tertiary = Color(0xFF00B8D4),
    background = Color(0xFFF3EFFF),
    surface = Color.White,
    onBackground = Color(0xFF1B1830),
    onSurface = Color(0xFF1B1830),
    surfaceVariant = Color(0xFFE6DFFF),
    onSurfaceVariant = Color(0xFF3A3560)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9B7BFF),
    onPrimary = Color(0xFF14092E),
    secondary = Color(0xFFFF6FA5),
    tertiary = Color(0xFF3DE0F5),
    background = Color(0xFF110E1F),
    surface = Color(0xFF1D1A2B),
    onBackground = Color(0xFFF2EFFF),
    onSurface = Color(0xFFF2EFFF),
    surfaceVariant = Color(0xFF2A2548),
    onSurfaceVariant = Color(0xFFD9D3F5)
)

@Composable
fun BravoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
