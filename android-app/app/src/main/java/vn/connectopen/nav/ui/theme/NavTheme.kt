package vn.connectopen.nav.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CockpitColors {
    val BgPrimary = Color(0xFF000000)
    val SurfaceCard = Color(0xFF13161E)
    val SurfaceElevated = Color(0xFF1B202B)
    val SurfaceStroke = Color(0x26FFFFFF)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF98A0AD)
    val AccentPrimary = Color(0xFF0EA5E9)
    val AccentBlue = Color(0xFF2563EB)
    val AccentCyan = Color(0xFF32ADE6)
    val SuccessGreen = Color(0xFF22C55E)
    val WarningAmber = Color(0xFFF59E0B)
    val TonalButtonBg = Color(0xFF1E222D)
}

private val CockpitColorScheme = darkColorScheme(
    primary = CockpitColors.AccentPrimary,
    secondary = CockpitColors.AccentCyan,
    background = CockpitColors.BgPrimary,
    surface = CockpitColors.SurfaceCard,
    surfaceVariant = CockpitColors.SurfaceElevated,
    onPrimary = Color.White,
    onBackground = CockpitColors.TextPrimary,
    onSurface = CockpitColors.TextPrimary,
    onSurfaceVariant = CockpitColors.TextSecondary,
    outline = CockpitColors.SurfaceStroke
)

@Composable
fun NavConnectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CockpitColorScheme,
        content = content
    )
}
