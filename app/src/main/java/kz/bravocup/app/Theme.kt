package kz.bravocup.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B3DF5),
    onPrimary = Color.White,
    secondary = Color(0xFFFFB400),
    background = Color(0xFFF6F4FF),
    surface = Color.White,
    onBackground = Color(0xFF1B1830),
    onSurface = Color(0xFF1B1830),
    surfaceVariant = Color(0xFFE9E4FF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFC857),
    onPrimary = Color(0xFF1B1B1B),
    secondary = Color(0xFF8E7CFF),
    background = Color(0xFF12101C),
    surface = Color(0xFF1D1A2B),
    onBackground = Color(0xFFF2EFFF),
    onSurface = Color(0xFFF2EFFF),
    surfaceVariant = Color(0xFF2A2640)
)

@Composable
fun BravoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
