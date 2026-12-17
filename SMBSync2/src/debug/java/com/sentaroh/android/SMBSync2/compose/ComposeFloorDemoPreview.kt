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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

/**
 * phase35: the @Preview wrappers for the debug-only Compose-floor demo.
 * Lives in the DEBUG source set (ui-tooling-preview is a
 * debugImplementation-classpath artifact — main sources cannot import
 * @Preview or release compilation breaks; see the pointer comment in
 * Smbsync2ComposeTheme.kt). Deleted or kept with the component at the
 * phase38 decision point.
 */
@Preview(name = "Standard (dark)", showBackground = true)
@Composable
fun composeFloorDemoPreviewStandard() {
    smbsync2ComposeTheme(usedTheme = 0, dynamicColor = false) {
        composeFloorDemoScreen()
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
fun composeFloorDemoPreviewLight() {
    smbsync2ComposeTheme(usedTheme = 1, dynamicColor = false) {
        composeFloorDemoScreen()
    }
}

@Preview(name = "Black", showBackground = true)
@Composable
fun composeFloorDemoPreviewBlack() {
    smbsync2ComposeTheme(usedTheme = 2, dynamicColor = false) {
        composeFloorDemoScreen()
    }
}
