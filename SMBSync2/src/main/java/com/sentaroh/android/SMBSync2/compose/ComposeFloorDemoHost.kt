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

import android.app.Activity
import android.view.Window
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_BLACK
import com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_LIGHT

/**
 * phase35: the Java->Compose host seam for the debug-only Compose-floor
 * demo (ActivityMain.showComposeFloorDemo is its only caller). A themed
 * full-screen Dialog whose sole content is a ComposeView running the
 * demo screen inside the phase35 theme bridge.
 *
 * @param applicationTheme the XML theme resid GlobalParameters selected
 *   (R.style.Main/MainLight/MainBlack) — applied to the Dialog window
 *   the same way every app dialog does it, so window chrome (status bar
 *   backdrop, dim) matches the About dialog under the same pref.
 * @param screenThemeValue the persisted settings_screen_theme VALUE
 *   (constants SMBSYNC2_SCREEN_THEME_*), mapped to the AppUsedTheme
 *   discriminator the bridge expects.
 * @param dynamicColor settings_use_dynamic_color pref, see
 *   smbsync2ColorScheme for the tiering.
 */
object ComposeFloorDemoHost {
    @JvmStatic
    fun show(
        activity: Activity,
        applicationTheme: Int,
        screenThemeValue: String,
        dynamicColor: Boolean,
    ) {
        // ComponentDialog, NOT plain android.app.Dialog: ComposeView's
        // onAttach resolves ViewTreeLifecycleOwner/ViewModelStoreOwner —
        // plain Dialog windows carry NONE (the first on-device walkthrough
        // of this phase crashed exactly there: IllegalStateException
        // "ViewTreeLifecycleOwner not found from ComposeView").
        // androidx.activity.ComponentDialog (activity 1.10.1, pulled by
        // activity-compose) implements LifecycleOwner /
        // OnBackPressedDispatcherOwner / SavedStateRegistryOwner and sets
        // the view-tree owners on its window; it subclasses
        // android.app.Dialog so the themed-dialog behaviour is unchanged.
        val dialog = ComponentDialog(activity, applicationTheme)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val composeView = ComposeView(activity)
        composeView.setContent {
            smbsync2ComposeTheme(
                usedTheme =
                    when (screenThemeValue) {
                        SMBSYNC2_SCREEN_THEME_LIGHT -> 1
                        SMBSYNC2_SCREEN_THEME_BLACK -> 2
                        else -> 0
                    },
                dynamicColor = dynamicColor,
            ) {
                composeFloorDemoScreen()
            }
        }
        dialog.setContentView(composeView)
        dialog.setOnCancelListener { dialog.dismiss() }
        dialog.show()
    }
}
