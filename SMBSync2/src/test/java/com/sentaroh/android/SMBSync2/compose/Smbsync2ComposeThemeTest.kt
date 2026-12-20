@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * phase35 theme-bridge oracle (pure JVM — the static half of
 * smbsync2ColorScheme is Context-free by construction since the
 * phase35-review extraction). Pins the RECORDED decision in AGENTS.md:
 * AppUsedTheme 0 (Standard) -> background/surface 0xFF303030; 1 (Light)
 * -> 0xFFC0C0C0; 2 (Black) -> 0xFF000000; error <- 0xFFFF0000
 * (text_color_error in every ThemeColorList table, ThemeUtil.java).
 * Anything else (the unknown-int fallthrough) maps to Standard.
 */
class Smbsync2ComposeThemeTest {
    @Test
    fun standardThemeBackgroundSurfaceAreModeGrey() {
        val scheme = smbsync2StaticColorScheme(0)
        assertEquals(Color(0xFF303030), scheme.background)
        assertEquals(Color(0xFF303030), scheme.surface)
        assertEquals(Color(0xFFFF0000), scheme.error)
    }

    @Test
    fun lightThemeBackgroundSurfaceAreSilver() {
        val scheme = smbsync2StaticColorScheme(1)
        assertEquals(Color(0xFFC0C0C0), scheme.background)
        assertEquals(Color(0xFFC0C0C0), scheme.surface)
        assertEquals(Color(0xFFFF0000), scheme.error)
    }

    @Test
    fun blackThemeBackgroundSurfaceArePureBlack() {
        val scheme = smbsync2StaticColorScheme(2)
        assertEquals(Color(0xFF000000), scheme.background)
        assertEquals(Color(0xFF000000), scheme.surface)
        assertEquals(Color(0xFFFF0000), scheme.error)
    }

    @Test
    fun unknownThemeFallsThroughToStandard() {
        val standard = smbsync2StaticColorScheme(0)
        val unknown = smbsync2StaticColorScheme(99)
        assertEquals(standard.background, unknown.background)
        assertEquals(standard.surface, unknown.surface)
        assertEquals(standard.error, unknown.error)
    }

    @Test
    fun staticSchemesAreDistinctPerTheme() {
        assertNotEquals(
            smbsync2StaticColorScheme(0).background,
            smbsync2StaticColorScheme(1).background,
        )
        assertNotEquals(
            smbsync2StaticColorScheme(0).background,
            smbsync2StaticColorScheme(2).background,
        )
        assertNotEquals(
            smbsync2StaticColorScheme(1).background,
            smbsync2StaticColorScheme(2).background,
        )
    }

    @Test
    fun themeSettingDiscriminatorMatchesPersistedValues() {
        assertEquals(0, Smbsync2ThemeSetting.discriminator("0"))
        assertEquals(1, Smbsync2ThemeSetting.discriminator("1"))
        assertEquals(2, Smbsync2ThemeSetting.discriminator("2"))
        assertEquals(0, Smbsync2ThemeSetting.discriminator("99"))
        assertEquals(0, Smbsync2ThemeSetting.discriminator(null))
    }

    private fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)

    private fun contrastRatio(
        a: Color,
        b: Color,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrastAtLeast(
        theme: Int,
        name: String,
        foreground: Color,
        background: Color,
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            "theme $theme $name contrast $ratio < 4.5",
            ratio >= 4.5,
        )
    }

    @Test
    fun phase41StatusPaletteHonoursThemePolarity() {
        val dark = smbsync2StaticStatusColors(0)
        val black = smbsync2StaticStatusColors(2)
        val light = smbsync2StaticStatusColors(1)
        assertEquals(dark, black)
        assertEquals(dark, smbsync2StaticStatusColors(99))
        assertNotEquals(dark.success, light.success)
        assertNotEquals(dark.warning, light.warning)
        assertNotEquals(dark.error, light.error)
        assertNotEquals(dark.info, light.info)
        assertNotEquals(dark.running, light.running)
    }

    @Test
    fun phase41StatusTokensMeetContrastContractInAllStaticThemes() {
        for (theme in listOf(0, 1, 2)) {
            val scheme = smbsync2StaticColorScheme(theme)
            val status = smbsync2StaticStatusColors(theme)
            val roles =
                listOf(
                    "success" to (status.success to status.successContainer),
                    "warning" to (status.warning to status.warningContainer),
                    "error" to (status.error to status.errorContainer),
                    "info" to (status.info to status.infoContainer),
                    "running" to (status.running to status.runningContainer),
                )
            for ((name, colors) in roles) {
                val (foreground, container) = colors
                assertContrastAtLeast(theme, "$name on background", foreground, scheme.background)
                assertContrastAtLeast(theme, "$name on surface", foreground, scheme.surface)
                assertContrastAtLeast(theme, "$name on container", foreground, container)
            }
        }
    }

    @Test
    fun phase41SpacingScaleAndRadiiArePinned() {
        assertEquals(4.dp, Smbsync2Spacing.xs)
        assertEquals(8.dp, Smbsync2Spacing.sm)
        assertEquals(12.dp, Smbsync2Spacing.md)
        assertEquals(16.dp, Smbsync2Spacing.lg)
        assertEquals(24.dp, Smbsync2Spacing.xl)
        assertEquals(32.dp, Smbsync2Spacing.xxl)
        assertEquals(16.dp, Smbsync2Spacing.screenGutter)
        assertEquals(12.dp, Smbsync2Spacing.cardGap)
        assertEquals(48.dp, Smbsync2Spacing.touchTarget)
        assertEquals(RoundedCornerShape(4.dp), Smbsync2Shapes.extraSmall)
        assertEquals(RoundedCornerShape(12.dp), Smbsync2Shapes.small)
        assertEquals(RoundedCornerShape(20.dp), Smbsync2Shapes.medium)
        assertEquals(RoundedCornerShape(28.dp), Smbsync2Shapes.large)
        assertEquals(RoundedCornerShape(28.dp), Smbsync2Shapes.extraLarge)
        assertEquals(RoundedCornerShape(percent = 50), Smbsync2PillShape)
    }

    @Test
    fun phase41TypeRampPinsSizesAndTabularNumerals() {
        assertEquals(57.sp, Smbsync2Typography.displayLarge.fontSize)
        assertEquals(45.sp, Smbsync2Typography.displayMedium.fontSize)
        assertEquals(36.sp, Smbsync2Typography.displaySmall.fontSize)
        assertEquals(28.sp, Smbsync2Typography.headlineMedium.fontSize)
        assertEquals(22.sp, Smbsync2Typography.titleLarge.fontSize)
        assertEquals(16.sp, Smbsync2Typography.titleMedium.fontSize)
        assertEquals(16.sp, Smbsync2Typography.bodyLarge.fontSize)
        assertEquals(14.sp, Smbsync2Typography.bodyMedium.fontSize)
        assertEquals(14.sp, Smbsync2Typography.labelLarge.fontSize)
        assertEquals(12.sp, Smbsync2Typography.labelMedium.fontSize)
        assertEquals(11.sp, Smbsync2Typography.labelSmall.fontSize)
        assertEquals("tnum", Smbsync2Typography.displayLarge.fontFeatureSettings)
        assertEquals("tnum", Smbsync2Typography.displayMedium.fontFeatureSettings)
        assertEquals("tnum", Smbsync2Typography.displaySmall.fontFeatureSettings)
        assertEquals("tnum", Smbsync2Typography.headlineMedium.fontFeatureSettings)
        assertEquals("tnum", Smbsync2Typography.titleLarge.fontFeatureSettings)
        assertEquals("tnum", Smbsync2Typography.titleMedium.fontFeatureSettings)
    }

    @Test
    fun phase53StatusTokensMeetContrastOnTonalContainers() {
        for (theme in listOf(0, 1, 2)) {
            val scheme = smbsync2StaticColorScheme(theme)
            val status = smbsync2StaticStatusColors(theme)
            val roles =
                listOf(
                    "success" to status.success,
                    "warning" to status.warning,
                    "error" to status.error,
                    "info" to status.info,
                    "running" to status.running,
                )
            for ((name, foreground) in roles) {
                assertContrastAtLeast(theme, "$name on surfaceContainerLow", foreground, scheme.surfaceContainerLow)
                assertContrastAtLeast(theme, "$name on surfaceContainer", foreground, scheme.surfaceContainer)
                assertContrastAtLeast(theme, "$name on surfaceContainerHigh", foreground, scheme.surfaceContainerHigh)
            }
        }
    }

    @Test
    fun phase41NeutralPillRoleMeetsContrastInAllStaticThemes() {
        for (theme in listOf(0, 1, 2)) {
            val scheme = smbsync2StaticColorScheme(theme)
            assertContrastAtLeast(
                theme,
                "neutral pill",
                scheme.onSurfaceVariant,
                scheme.surfaceContainerHigh,
            )
        }
    }
}
