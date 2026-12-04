package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
data class MastiExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val secondaryBackground: Color,
    val glowBorder: Color,
    val subtleBorder: Color,
    val mutedText: Color,
    val neonPurple: Color,
    val electricPurple: Color,
    val cyanPulse: Color,
    val magentaSpark: Color,
    val safeGreen: Color,
    val warnAmber: Color,
    val dangerRose: Color
)

val LocalMastiColors = staticCompositionLocalOf {
    MastiExtendedColors(
        isDark = true,
        glassSurface = MastiCardSurface,
        secondaryBackground = MastiSecondaryBg,
        glowBorder = MastiBorderGlow,
        subtleBorder = MastiSubtleBorder,
        mutedText = MastiMutedText,
        neonPurple = MastiNeonPurple,
        electricPurple = MastiElectricPurple,
        cyanPulse = MastiCyanPulse,
        magentaSpark = MastiMagentaSpark,
        safeGreen = MastiEmeraldSafe,
        warnAmber = MastiAmberWarn,
        dangerRose = MastiRoseDanger
    )
}

private val MastiDarkColorScheme = darkColorScheme(
    primary = MastiNeonPurple,
    onPrimary = MastiSoftWhite,
    primaryContainer = MastiElectricPurple,
    onPrimaryContainer = MastiSoftWhite,
    secondary = MastiElectricPurple,
    onSecondary = MastiSoftWhite,
    secondaryContainer = MastiElevatedSurface,
    onSecondaryContainer = MastiSoftWhite,
    tertiary = MastiMagentaSpark,
    onTertiary = MastiSoftWhite,
    background = MastiMainBg,
    onBackground = MastiSoftWhite,
    surface = MastiSecondaryBg,
    onSurface = MastiSoftWhite,
    surfaceVariant = MastiElevatedSurface,
    onSurfaceVariant = MastiMutedText,
    outline = MastiBorderGlow,
    outlineVariant = MastiSubtleBorder,
    error = MastiRoseDanger,
    onError = MastiSoftWhite
)

private val MastiLightColorScheme = lightColorScheme(
    primary = MastiElectricPurple,
    onPrimary = MastiSoftWhite,
    primaryContainer = MastiLightElevatedSurface,
    onPrimaryContainer = MastiLightOnBg,
    secondary = MastiNeonPurple,
    onSecondary = MastiSoftWhite,
    secondaryContainer = MastiLightSecondaryBg,
    onSecondaryContainer = MastiLightOnBg,
    tertiary = MastiMagentaSpark,
    onTertiary = MastiSoftWhite,
    background = MastiLightBg,
    onBackground = MastiLightOnBg,
    surface = MastiLightSecondaryBg,
    onSurface = MastiLightOnBg,
    surfaceVariant = MastiLightElevatedSurface,
    onSurfaceVariant = MastiLightMutedText,
    outline = MastiElectricPurple,
    outlineVariant = MastiLightBorder,
    error = MastiRoseDanger,
    onError = MastiSoftWhite
)

private val MastiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MastiWorldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MastiDarkColorScheme else MastiLightColorScheme
    val extendedColors = if (darkTheme) {
        MastiExtendedColors(
            isDark = true,
            glassSurface = MastiCardSurface,
            secondaryBackground = MastiSecondaryBg,
            glowBorder = MastiBorderGlow,
            subtleBorder = MastiSubtleBorder,
            mutedText = MastiMutedText,
            neonPurple = MastiNeonPurple,
            electricPurple = MastiElectricPurple,
            cyanPulse = MastiCyanPulse,
            magentaSpark = MastiMagentaSpark,
            safeGreen = MastiEmeraldSafe,
            warnAmber = MastiAmberWarn,
            dangerRose = MastiRoseDanger
        )
    } else {
        MastiExtendedColors(
            isDark = false,
            glassSurface = MastiLightCardSurface,
            secondaryBackground = MastiLightSecondaryBg,
            glowBorder = MastiLightBorder,
            subtleBorder = MastiLightBorder,
            mutedText = MastiLightMutedText,
            neonPurple = MastiElectricPurple,
            electricPurple = MastiNeonPurple,
            cyanPulse = Color(0xFF0284C7),
            magentaSpark = Color(0xFFDB2777),
            safeGreen = Color(0xFF059669),
            warnAmber = Color(0xFFD97706),
            dangerRose = Color(0xFFE11D48)
        )
    }

    CompositionLocalProvider(LocalMastiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MastiTypography,
            shapes = MastiShapes,
            content = content
        )
    }
}
