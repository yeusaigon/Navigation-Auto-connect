package vn.connectopen.nav.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class ApplePalette(
    val isDark: Boolean,
    val bgGrouped: Color,
    val bgSidebar: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val separator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentBlue: Color,
    val accentCyan: Color,
    val systemGreen: Color,
    val systemAmber: Color,
    val systemRed: Color,
    val systemIndigo: Color,
    val systemPurple: Color,
    val segmentTrack: Color,
    val segmentActive: Color,
    val segmentActiveText: Color,
    val switchOffTrack: Color
)

val AppleDarkPalette = ApplePalette(
    isDark = true,
    bgGrouped = Color(0xFF000000),
    bgSidebar = Color(0xFF141416),
    cardSurface = Color(0xFF1C1C1E),
    cardElevated = Color(0xFF2C2C2E),
    separator = Color(0x1EFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    accentBlue = Color(0xFF0A84FF),
    accentCyan = Color(0xFF32ADE6),
    systemGreen = Color(0xFF30D158),
    systemAmber = Color(0xFFFF9F0A),
    systemRed = Color(0xFFFF453A),
    systemIndigo = Color(0xFF5E5CE6),
    systemPurple = Color(0xFFBF5AF2),
    segmentTrack = Color(0xFF2C2C2E),
    segmentActive = Color(0xFF48484A),
    segmentActiveText = Color(0xFFFFFFFF),
    switchOffTrack = Color(0xFF39393D)
)

val AppleLightPalette = ApplePalette(
    isDark = false,
    bgGrouped = Color(0xFFF2F2F7),
    bgSidebar = Color(0xFFEFEFF4),
    cardSurface = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFE5E5EA),
    separator = Color(0x243C3C43),
    textPrimary = Color(0xFF1D1D1F),
    textSecondary = Color(0xFF6E6E73),
    accentBlue = Color(0xFF007AFF),
    accentCyan = Color(0xFF0A84FF),
    systemGreen = Color(0xFF34C759),
    systemAmber = Color(0xFFFF9500),
    systemRed = Color(0xFFFF3B30),
    systemIndigo = Color(0xFF5856D6),
    systemPurple = Color(0xFFAF52DE),
    segmentTrack = Color(0xFFE5E5EA),
    segmentActive = Color(0xFFFFFFFF),
    segmentActiveText = Color(0xFF1D1D1F),
    switchOffTrack = Color(0xFFD1D1D6)
)

val LocalApplePalette = staticCompositionLocalOf { AppleDarkPalette }

object CockpitColors {
    val BgPrimary: Color @Composable get() = LocalApplePalette.current.bgGrouped
    val SurfaceCard: Color @Composable get() = LocalApplePalette.current.cardSurface
    val SurfaceElevated: Color @Composable get() = LocalApplePalette.current.cardElevated
    val SurfaceStroke: Color @Composable get() = LocalApplePalette.current.separator
    val TextPrimary: Color @Composable get() = LocalApplePalette.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalApplePalette.current.textSecondary
    val AccentPrimary: Color @Composable get() = LocalApplePalette.current.accentBlue
    val AccentCyan: Color @Composable get() = LocalApplePalette.current.accentCyan
    val SuccessGreen: Color @Composable get() = LocalApplePalette.current.systemGreen
    val WarningAmber: Color @Composable get() = LocalApplePalette.current.systemAmber
    val TonalButtonBg: Color @Composable get() = LocalApplePalette.current.segmentTrack
}

@Composable
fun NavConnectTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) AppleDarkPalette else AppleLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accentBlue,
            secondary = palette.accentCyan,
            background = palette.bgGrouped,
            surface = palette.cardSurface,
            surfaceVariant = palette.cardElevated,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            secondary = palette.accentCyan,
            background = palette.bgGrouped,
            surface = palette.cardSurface,
            surfaceVariant = palette.cardElevated,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator
        )
    }

    CompositionLocalProvider(LocalApplePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
