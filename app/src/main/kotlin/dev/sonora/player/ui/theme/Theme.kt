package dev.sonora.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SonoraColorScheme = darkColorScheme(
    primary = primaryDark,
    secondary = secondaryDark,
    tertiary = tertiaryDark,
    background = androidx.compose.ui.graphics.Color.Black,
    surface = androidx.compose.ui.graphics.Color.Black,
    onBackground = androidx.compose.ui.graphics.Color.White,
    onSurface = androidx.compose.ui.graphics.Color.White,
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF999999),
    outline = androidx.compose.ui.graphics.Color(0xFF292929)
)

@Composable
fun SONORATheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonoraColorScheme,
        typography = Typography,
        content = content
    )
}