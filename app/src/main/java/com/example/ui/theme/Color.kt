package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Shared Brand & Semantic Accents (from PHONIX Design System)
val PhonixAmberGlow = Color(0xFFF97316)
val PhonixAmberBright = Color(0xFFFB923C)
val PhonixAmberSoft = Color(0xFFF59E0B)
val PhonixSuccess = Color(0xFF22C55E)
val PhonixDanger = Color(0xFFEF4444)

// Midnight Amber (Dark — Default)
val MidnightPrimary = Color(0xFFFFB690)
val MidnightOnPrimary = Color(0xFF552100)
val MidnightPrimaryContainer = Color(0xFFF97316)
val MidnightOnPrimaryContainer = Color(0xFF341100)
val MidnightSecondary = Color(0xFFFFB690)
val MidnightOnSecondary = Color(0xFF552100)
val MidnightSecondaryContainer = Color(0xFF743814)
val MidnightOnSecondaryContainer = Color(0xFFFFDBCA)
val MidnightTertiary = Color(0xFF93CCFF)
val MidnightOnTertiary = Color(0xFF003351)
val MidnightError = Color(0xFFFFB4AB)
val MidnightOnError = Color(0xFF690005)
val MidnightErrorContainer = Color(0xFF93000A)
val MidnightOnErrorContainer = Color(0xFFFFDAD6)
val MidnightBackground = Color(0xFF131316)
val MidnightOnBackground = Color(0xFFF4F4F6)
val MidnightSurface = Color(0xFF131316)
val MidnightOnSurface = Color(0xFFF4F4F6)
val MidnightSurfaceVariant = Color(0xFF2A2A2D)
val MidnightOnSurfaceVariant = Color(0xFFC8C2BE)
val MidnightSurfaceDim = Color(0xFF0E0E11)
val MidnightSurfaceBright = Color(0xFF39393C)
val MidnightSurfaceContainerLowest = Color(0xFF0E0E11)
val MidnightSurfaceContainerLow = Color(0xFF1B1B1E)
val MidnightSurfaceContainer = Color(0xFF1F1F22)
val MidnightSurfaceContainerHigh = Color(0xFF2A2A2D)
val MidnightSurfaceContainerHighest = Color(0xFF353438)
val MidnightOutline = Color(0xFFA78B7D)
val MidnightOutlineVariant = Color(0xFF3D3835)

// Crystal Light (Light)
val CrystalPrimary = Color(0xFF9D4300)
val CrystalOnPrimary = Color(0xFFFFFFFF)
val CrystalPrimaryContainer = Color(0xFFF97316)
val CrystalOnPrimaryContainer = Color(0xFF341100)
val CrystalSecondary = Color(0xFF8F4D27)
val CrystalOnSecondary = Color(0xFFFFFFFF)
val CrystalSecondaryContainer = Color(0xFFFDA77A)
val CrystalOnSecondaryContainer = Color(0xFF552100)
val CrystalTertiary = Color(0xFF006398)
val CrystalOnTertiary = Color(0xFFFFFFFF)
val CrystalError = Color(0xFFBA1A1A)
val CrystalOnError = Color(0xFFFFFFFF)
val CrystalErrorContainer = Color(0xFFFFDAD6)
val CrystalOnErrorContainer = Color(0xFF93000A)
val CrystalBackground = Color(0xFFFBF8F4)
val CrystalOnBackground = Color(0xFF121A2B)
val CrystalSurface = Color(0xFFFBF8F4)
val CrystalOnSurface = Color(0xFF121A2B)
val CrystalSurfaceVariant = Color(0xFFE8E0D4)
val CrystalOnSurfaceVariant = Color(0xFF475267)
val CrystalSurfaceDim = Color(0xFFE8E0D4)
val CrystalSurfaceBright = Color(0xFFFFFFFF)
val CrystalSurfaceContainerLowest = Color(0xFFFFFFFF)
val CrystalSurfaceContainerLow = Color(0xFFF6F1EA)
val CrystalSurfaceContainer = Color(0xFFEFE9DF)
val CrystalSurfaceContainerHigh = Color(0xFFE8E0D4)
val CrystalSurfaceContainerHighest = Color(0xFFDDD3C5)
val CrystalOutline = Color(0xFF7D7368)
val CrystalOutlineVariant = Color(0xFFD5C9BA)

val MidnightAmberColorScheme = darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = MidnightOnPrimary,
    primaryContainer = MidnightPrimaryContainer,
    onPrimaryContainer = MidnightOnPrimaryContainer,
    secondary = MidnightSecondary,
    onSecondary = MidnightOnSecondary,
    secondaryContainer = MidnightSecondaryContainer,
    onSecondaryContainer = MidnightOnSecondaryContainer,
    tertiary = MidnightTertiary,
    onTertiary = MidnightOnTertiary,
    error = MidnightError,
    onError = MidnightOnError,
    errorContainer = MidnightErrorContainer,
    onErrorContainer = MidnightOnErrorContainer,
    background = MidnightBackground,
    onBackground = MidnightOnBackground,
    surface = MidnightSurface,
    onSurface = MidnightOnSurface,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MidnightOnSurfaceVariant,
    surfaceDim = MidnightSurfaceDim,
    surfaceBright = MidnightSurfaceBright,
    surfaceContainerLowest = MidnightSurfaceContainerLowest,
    surfaceContainerLow = MidnightSurfaceContainerLow,
    surfaceContainer = MidnightSurfaceContainer,
    surfaceContainerHigh = MidnightSurfaceContainerHigh,
    surfaceContainerHighest = MidnightSurfaceContainerHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineVariant,
)

val CrystalLightColorScheme = lightColorScheme(
    primary = CrystalPrimary,
    onPrimary = CrystalOnPrimary,
    primaryContainer = CrystalPrimaryContainer,
    onPrimaryContainer = CrystalOnPrimaryContainer,
    secondary = CrystalSecondary,
    onSecondary = CrystalOnSecondary,
    secondaryContainer = CrystalSecondaryContainer,
    onSecondaryContainer = CrystalOnSecondaryContainer,
    tertiary = CrystalTertiary,
    onTertiary = CrystalOnTertiary,
    error = CrystalError,
    onError = CrystalOnError,
    errorContainer = CrystalErrorContainer,
    onErrorContainer = CrystalOnErrorContainer,
    background = CrystalBackground,
    onBackground = CrystalOnBackground,
    surface = CrystalSurface,
    onSurface = CrystalOnSurface,
    surfaceVariant = CrystalSurfaceVariant,
    onSurfaceVariant = CrystalOnSurfaceVariant,
    surfaceDim = CrystalSurfaceDim,
    surfaceBright = CrystalSurfaceBright,
    surfaceContainerLowest = CrystalSurfaceContainerLowest,
    surfaceContainerLow = CrystalSurfaceContainerLow,
    surfaceContainer = CrystalSurfaceContainer,
    surfaceContainerHigh = CrystalSurfaceContainerHigh,
    surfaceContainerHighest = CrystalSurfaceContainerHighest,
    outline = CrystalOutline,
    outlineVariant = CrystalOutlineVariant,
)

@Immutable
data class PhonixExtendedColors(
    val isDark: Boolean,
    val amberGlow: Color,
    val amberBright: Color,
    val amberSoft: Color,
    val success: Color,
    val danger: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val dockSurface: Color,
    val ambientTopGlow: Color,
    val ambientBottomGlow: Color,
)

val MidnightExtendedColors = PhonixExtendedColors(
    isDark = true,
    amberGlow = PhonixAmberGlow,
    amberBright = PhonixAmberBright,
    amberSoft = PhonixAmberSoft,
    success = PhonixSuccess,
    danger = PhonixDanger,
    glassSurface = Color(0xCC1F1F22),
    glassSurfaceElevated = Color(0xE02A2A2D),
    glassBorder = Color(0x26FFFFFF),
    glassHighlight = Color(0x14FFFFFF),
    dockSurface = Color(0xE61B1B1E),
    ambientTopGlow = Color(0x2EF97316),
    ambientBottomGlow = Color(0x1A93CCFF),
)

val CrystalExtendedColors = PhonixExtendedColors(
    isDark = false,
    amberGlow = PhonixAmberGlow,
    amberBright = PhonixAmberBright,
    amberSoft = PhonixAmberSoft,
    success = Color(0xFF16A34A),
    danger = Color(0xFFDC2626),
    glassSurface = Color(0xD9FFFFFF),
    glassSurfaceElevated = Color(0xF2FFFFFF),
    glassBorder = Color(0x24121A2B),
    glassHighlight = Color(0xB3FFFFFF),
    dockSurface = Color(0xEBFFFFFF),
    ambientTopGlow = Color(0x24F97316),
    ambientBottomGlow = Color(0x14006398),
)
