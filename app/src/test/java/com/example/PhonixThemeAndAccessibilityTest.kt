package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrystalLightColorScheme
import com.example.ui.theme.MidnightAmberColorScheme
import com.example.ui.theme.PhonixAmberGlow
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixTypography
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies WCAG 2.1 contrast ratios for both Midnight Amber and Crystal Light palettes,
 * accessible minimum touch targets (48dp), and readable typography scales.
 */
class PhonixThemeAndAccessibilityTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun midnightAmber_meetsWcagAaContrastOnPrimarySurfaces() {
        val scheme = MidnightAmberColorScheme
        assertTrue(
            "Midnight onBackground/background should exceed 7:1",
            contrastRatio(scheme.onBackground, scheme.background) >= 7.0,
        )
        assertTrue(
            "Midnight onSurface/surfaceContainer should exceed 7:1",
            contrastRatio(scheme.onSurface, scheme.surfaceContainer) >= 7.0,
        )
        assertTrue(
            "Midnight onSurfaceVariant/surfaceContainer should exceed 4.5:1",
            contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) >= 4.5,
        )
        assertTrue(
            "Midnight primary/background should exceed 4.5:1",
            contrastRatio(scheme.primary, scheme.background) >= 4.5,
        )
        assertTrue(
            "Dark text on amber button should exceed 4.5:1",
            contrastRatio(Color(0xFF280D00), PhonixAmberGlow) >= 4.5,
        )
    }

    @Test
    fun crystalLight_meetsWcagAaContrastAndRemainsReadable() {
        val scheme = CrystalLightColorScheme
        assertTrue(
            "Crystal onBackground/background should exceed 7:1",
            contrastRatio(scheme.onBackground, scheme.background) >= 7.0,
        )
        assertTrue(
            "Crystal onSurface/surfaceContainer should exceed 7:1",
            contrastRatio(scheme.onSurface, scheme.surfaceContainer) >= 7.0,
        )
        assertTrue(
            "Crystal onSurfaceVariant/surfaceContainer should exceed 4.5:1",
            contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) >= 4.5,
        )
        assertTrue(
            "Crystal burnt-amber primary on background should exceed 4.5:1",
            contrastRatio(scheme.primary, scheme.background) >= 4.5,
        )
        assertTrue(
            "Crystal burnt-amber primary on surfaceContainer should exceed 4.5:1",
            contrastRatio(scheme.primary, scheme.surfaceContainer) >= 4.5,
        )
        assertTrue(
            "Crystal onPrimary on primary should exceed 4.5:1",
            contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5,
        )
    }

    @Test
    fun touchTargetsAndTypography_meetAndroidAccessibilityStandards() {
        assertTrue("Touch target must be at least 48dp", PhonixDimens.TouchTargetMin.value >= 48f)
        assertTrue("Body text must be at least 14sp", PhonixTypography.bodyMedium.fontSize.value >= 14f)
        assertTrue("Display headline must scale cleanly", PhonixTypography.displayLarge.fontSize.value >= 32f)
    }
}
