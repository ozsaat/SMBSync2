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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

@Composable
fun smbsync2ComposeTheme(
    usedTheme: Int,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = smbsync2ColorScheme(usedTheme, dynamicColor),
        content = content,
    )
}

/**
 * phase35 throwaway proof component (debug-only entry point:
 * ActivityMain.aboutSMBSync's debuggable-gated demo button; the file
 * itself ships in main until the phase38 decision point). Exercises
 * toolchain (@Composable compilation, plugin codegen), theme bridging
 * (scheme roles through MaterialTheme) and a spread of M3 widgets the
 * later screens will use (Text, Surface, Button, Switch, TextField).
 */
@Composable
fun composeFloorDemoScreen() {
    var checked by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Compose floor demo",
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Surface(
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "background: applied theme bridge")
                Text(
                    text = "error colour",
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = "sync-started sample",
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = { checked = it })
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("sample input") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { }) {
            Text("sample button")
        }
    }
}

// (@Preview wrappers live in the debug source set —
// src/debug/java/com/sentaroh/android/SMBSync2/compose/
// ComposeFloorDemoPreview.kt — because ui-tooling-preview is a
// debugImplementation-classpath artifact; annotating main sources with
// @Preview would fail release compilation.)
