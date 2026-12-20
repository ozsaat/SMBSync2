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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sentaroh.android.SMBSync2.Constants

/**
 * phase38f: shared mapping from the persisted settings_screen_theme
 * value (Constants.SMBSYNC2_SCREEN_THEME_*) to the AppUsedTheme
 * discriminator consumed by smbsync2ComposeTheme. Extracted so the
 * Java-hosted common dialogs and the Compose screens agree bit-for-bit;
 * pure-JVM pinned by MessageDialogUiStateMapperTest.
 */
object Smbsync2ThemeSetting {
    @JvmStatic
    fun discriminator(screenThemeValue: String?): Int =
        when (screenThemeValue) {
            Constants.SMBSYNC2_SCREEN_THEME_LIGHT -> 1
            Constants.SMBSYNC2_SCREEN_THEME_BLACK -> 2
            else -> 0
        }
}

/**
 * phase35 theme bridge: the AppUsedTheme/ThemeColorList -> Compose
 * MaterialTheme colour-scheme mapping (MISSION_V3 phase35 design
 * decision, recorded in AGENTS.md).
 *
 * The app's three screen themes map onto Compose schemes as follows:
 * - Standard (AppUsedTheme=0, always-dark Theme.Material3.Dark parent)
 *   and Black (=2, forced-black) share a DARK scheme; the difference is
 *   confined to `background`/`surface` (Black forces pure black, the
 *   phase33a legacy-palette honouring) — exactly the fields the M3
 *   styles MainBlack overrides on top of Main.
 * - Light (=1, Theme.Material3.Light parent) maps to a LIGHT scheme.
 *
 * Roles are seeded from the ThemeColorList frozen tables (ThemeUtil):
 * error <- text_color_error (red in every table), onBackground defaults
 * light/dark per scheme polarity. Non-surface roles ride the M3 baseline
 * palettes because the app's XML themes THEMSELVES inherit baseline M3
 * colours (phase33a re-parent: only a handful of M3 roles are overridden
 * in res) — mirroring that inheritance here keeps the bridge faithful:
 * the Compose screen and an XML screen under the same AppUsedTheme agree
 * on backgrounds AND leave the un-overridden roles at Material defaults.
 *
 * Dynamic color (settings_use_dynamic_color, API 31+): honoured via
 * dynamicDarkColorScheme/dynamicLightColorScheme when the pref is ON —
 * the Compose counterpart of
 * Smbsync2Application.applyDynamicColorIfEnabled's overlay; below API 31
 * (or pref OFF) the static schemes apply, mirroring
 * DynamicColors.applyToActivityIfAvailable's no-op tiers.
 *
 * The bridge takes the theme as an INT parameter (the AppUsedTheme
 * discriminator: 0=standard, 1=light, 2=black) so the caller needs NO
 * ThemeColorList/GlobalParameters dependency — keeping this file free
 * of Context-bound plumbing and @Preview-able.
 */
@Composable
fun smbsync2ColorScheme(
    usedTheme: Int,
    dynamicColor: Boolean,
): androidx.compose.material3.ColorScheme {
    val dynamicAvailable = android.os.Build.VERSION.SDK_INT >= 31
    return if (dynamicColor && dynamicAvailable) {
        val context = androidx.compose.ui.platform.LocalContext.current
        if (usedTheme == 1) {
            androidx.compose.material3.dynamicLightColorScheme(context)
        } else if (usedTheme == 2) {
            androidx.compose.material3.dynamicDarkColorScheme(context).copy(
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
            )
        } else {
            androidx.compose.material3.dynamicDarkColorScheme(context)
        }
    } else {
        smbsync2StaticColorScheme(usedTheme)
    }
}

/**
 * phase35: the STATIC half of the theme bridge, extracted PURE (no
 * @Composable, no Context, no Build.VERSION read) so a pure-JVM oracle
 * can pin the recorded mapping (Smbsync2ComposeThemeTest): AppUsedTheme
 * 0 -> dark background/surface 0xFF303030, 1 -> light 0xFFC0C0C0, 2 ->
 * black 0xFF000000; error <- 0xFFFF0000 (text_color_error in every
 * ThemeColorList table, ThemeUtil); every other role rides the M3
 * baseline palette (mirroring the XML themes' phase33a inheritance).
 */
fun smbsync2StaticColorScheme(usedTheme: Int): androidx.compose.material3.ColorScheme {
    val darkScheme =
        darkColorScheme(
            background = Color(0xFF303030),
            surface = Color(0xFF303030),
            error = Color(0xFFFF0000),
        )
    val blackScheme =
        darkColorScheme(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            error = Color(0xFFFF0000),
        )
    val lightScheme =
        lightColorScheme(
            background = Color(0xFFC0C0C0),
            surface = Color(0xFFC0C0C0),
            error = Color(0xFFFF0000),
        )
    return if (usedTheme == 1) {
        lightScheme
    } else if (usedTheme == 2) {
        blackScheme
    } else {
        darkScheme
    }
}

/**
 * phase41 "Quiet Confidence" design-token table (recorded here, no new
 * doc files):
 *
 * Surfaces (per phase35 bridge): background -> surface -> tonal
 * container ladder. Cards sit on `surfaceContainerLow` (or
 * `surfaceContainer` for grouped settings), 20dp corners, flat (no
 * shadow). Accent colour stays reserved for primary actions, selection
 * and status.
 *
 * Spacing (4dp base): xs 4, sm 8, md 12, lg 16 (screen gutter + card
 * padding), xl 24, xxl 32; screenGutter 16; cardGap 12; touchTarget 48.
 *
 * Radii (`Smbsync2Shapes`): extraSmall 4dp, small 12dp (controls), medium
 * 20dp (cards), large 28dp (sheets/dialogs), extraLarge 28dp; chips use
 * `Smbsync2PillShape` (percent-50 full pill).
 *
 * Type (`Smbsync2Typography`): displayLarge/displayMedium/displaySmall
 * (57/45/36sp, bold) and headlineMedium (28sp, semibold) for screen
 * headers and hero numbers; titleLarge (22sp, semibold) for top bars;
 * titleMedium (16sp, semibold) for section headers and card titles;
 * bodyLarge (16sp) for list rows; bodyMedium (14sp) for metadata;
 * labelLarge (14sp) for buttons; labelMedium (12sp) and labelSmall
 * (11sp) for compact labels and status chips. Every role not listed
 * above inherits the M3 default. Tabular numerals (`tnum`) are applied
 * to displayLarge/displayMedium/displaySmall/headlineMedium/titleLarge/
 * titleMedium for counts and times.
 */
object Smbsync2Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenGutter = 16.dp
    val cardGap = 12.dp
    val touchTarget = 48.dp
}

val Smbsync2PillShape = RoundedCornerShape(percent = 50)

val Smbsync2Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

private val Smbsync2TabularStyle = TextStyle(fontFeatureSettings = "tnum")

val Smbsync2Typography =
    Typography(
        displayLarge =
            Smbsync2TabularStyle.copy(
                fontSize = 57.sp,
                lineHeight = 64.sp,
                letterSpacing = (-0.25).sp,
                fontWeight = FontWeight.Bold,
            ),
        displayMedium =
            Smbsync2TabularStyle.copy(
                fontSize = 45.sp,
                lineHeight = 52.sp,
                fontWeight = FontWeight.Bold,
            ),
        displaySmall =
            Smbsync2TabularStyle.copy(
                fontSize = 36.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
            ),
        headlineMedium =
            Smbsync2TabularStyle.copy(
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        titleLarge =
            Smbsync2TabularStyle.copy(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        titleMedium =
            Smbsync2TabularStyle.copy(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        bodyLarge =
            TextStyle(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
        bodyMedium =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
            ),
        labelLarge =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
                fontWeight = FontWeight.Medium,
            ),
        labelMedium =
            TextStyle(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium,
            ),
        labelSmall =
            TextStyle(
                fontSize = 11.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium,
            ),
    )

/**
 * phase41 semantic status palette. Five semantic roles (success,
 * warning, error, info, running) as foreground `*` plus tonal
 * `*Container` tokens. Contrast-checked in the pure-JVM oracle
 * (Smbsync2ComposeThemeTest): every foreground token is >= 4.5:1
 * against its static theme background/surface AND against its own
 * container.
 *
 * Theme mapping honours AppUsedTheme: 1 (Light) uses the light palette;
 * 0 (Standard dark), 2 (Black) and the unknown fallthrough use the dark
 * palette. Dynamic colour keeps the semantic hues (harmonising them
 * from the wallpaper would break the contrast contract) and selects the
 * palette by scheme polarity — dark for AppUsedTheme 0/2, light for 1 —
 * matching the dynamic scheme's own polarity.
 */
data class Smbsync2StatusColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val running: Color,
    val runningContainer: Color,
)

private val Smbsync2DarkStatusColors =
    Smbsync2StatusColors(
        success = Color(0xFFA5D6A7),
        successContainer = Color(0xFF2E4B32),
        warning = Color(0xFFFFE082),
        warningContainer = Color(0xFF4D4024),
        error = Color(0xFFFF8A80),
        errorContainer = Color(0xFF5A2A2A),
        info = Color(0xFF90CAF9),
        infoContainer = Color(0xFF24415A),
        running = Color(0xFF80DEEA),
        runningContainer = Color(0xFF214A4F),
    )

private val Smbsync2LightStatusColors =
    Smbsync2StatusColors(
        success = Color(0xFF0B3D16),
        successContainer = Color(0xFFBFD9C2),
        warning = Color(0xFF5A3800),
        warningContainer = Color(0xFFE3D3AE),
        error = Color(0xFF8B0018),
        errorContainer = Color(0xFFE6C0C2),
        info = Color(0xFF0A3D7A),
        infoContainer = Color(0xFFB8CFE6),
        running = Color(0xFF00454A),
        runningContainer = Color(0xFFB4D6DA),
    )

fun smbsync2StaticStatusColors(usedTheme: Int): Smbsync2StatusColors =
    if (usedTheme == 1) Smbsync2LightStatusColors else Smbsync2DarkStatusColors

val LocalSmbsync2StatusColors =
    staticCompositionLocalOf { Smbsync2DarkStatusColors }

@Composable
fun smbsync2StatusColors(): Smbsync2StatusColors = LocalSmbsync2StatusColors.current

@Composable
fun smbsync2ComposeTheme(
    usedTheme: Int,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSmbsync2StatusColors provides smbsync2StaticStatusColors(usedTheme),
    ) {
        MaterialTheme(
            colorScheme = smbsync2ColorScheme(usedTheme, dynamicColor),
            typography = Smbsync2Typography,
            shapes = Smbsync2Shapes,
            content = content,
        )
    }
}

// phase38 decision point: the phase35 Compose-floor demo component and
// its @Preview wrappers are deleted now that real Compose screens exist.
// @Preview wrappers for future screens, if added, live in the debug
// source set (ui-tooling-preview stays a debugImplementation artifact —
// annotating main sources with @Preview would fail release compilation).
