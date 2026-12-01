package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TallerExtendedColors(
    val border: Color,
    val surfaceElevated: Color,
    val onlineText: Color,
    val onlineContainer: Color,
    val offlineText: Color,
    val offlineContainer: Color,
    val warningText: Color,
    val warningContainer: Color,
    val whatsApp: Color
)

private val DarkExtended = TallerExtendedColors(
    border = DarkBorder,
    surfaceElevated = DarkSurfaceElevated,
    onlineText = StatusOnline,
    onlineContainer = StatusOnlineContainerDark,
    offlineText = StatusOffline,
    offlineContainer = StatusOfflineContainerDark,
    warningText = StatusWarning,
    warningContainer = StatusWarningContainerDark,
    whatsApp = WhatsAppGreen
)

private val LightExtended = TallerExtendedColors(
    border = LightBorder,
    surfaceElevated = LightSurfaceElevated,
    onlineText = StatusOnlineTextLight,
    onlineContainer = StatusOnlineContainerLight,
    offlineText = StatusOfflineTextLight,
    offlineContainer = StatusOfflineContainerLight,
    warningText = StatusWarningTextLight,
    warningContainer = StatusWarningContainerLight,
    whatsApp = WhatsAppGreen
)

val LocalTallerColors = staticCompositionLocalOf { DarkExtended }

private val DarkIndustrialScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = SteelSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = SteelContainerDark,
    onSecondaryContainer = SteelOnContainerDark,
    tertiary = StatusOnline,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceHighlight,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusOffline,
    onError = Color.White,
    errorContainer = StatusOfflineContainerDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LightIndustrialScheme = lightColorScheme(
    primary = AmberLightPrimary,
    onPrimary = AmberLightOnPrimary,
    primaryContainer = AmberContainerLight,
    onPrimaryContainer = AmberOnContainerLight,
    secondary = SteelLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = SteelContainerLight,
    onSecondaryContainer = SteelOnContainerLight,
    tertiary = StatusOnlineTextLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = Color(0xFFDDE3EC),
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = StatusOfflineTextLight,
    onError = Color.White,
    errorContainer = StatusOfflineContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val TallerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CierreTallerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkIndustrialScheme else LightIndustrialScheme
    val extended = if (darkTheme) DarkExtended else LightExtended

    CompositionLocalProvider(LocalTallerColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = TallerShapes,
            content = content
        )
    }
}
