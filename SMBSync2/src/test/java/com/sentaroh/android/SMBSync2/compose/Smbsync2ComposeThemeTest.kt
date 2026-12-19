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

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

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
}
