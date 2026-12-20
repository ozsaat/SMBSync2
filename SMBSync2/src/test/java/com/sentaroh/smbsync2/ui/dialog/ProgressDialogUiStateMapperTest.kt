@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to the
following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase50 oracle for the Compose progress-dialog mapper (legacy
 * ProgressBarDialogFragment 0..100 range, null normalization and
 * cancel-button state).
 */
class ProgressDialogUiStateMapperTest {
    @Test
    fun progressClampsToLegacyHorizontalRange() {
        assertEquals(0, ProgressDialogUiStateMapper.clampProgress(-5))
        assertEquals(0, ProgressDialogUiStateMapper.clampProgress(0))
        assertEquals(42, ProgressDialogUiStateMapper.clampProgress(42))
        assertEquals(100, ProgressDialogUiStateMapper.clampProgress(100))
        assertEquals(100, ProgressDialogUiStateMapper.clampProgress(140))
        assertEquals(0f, ProgressDialogUiStateMapper.fraction(-1), 0f)
        assertEquals(0.42f, ProgressDialogUiStateMapper.fraction(42), 0.0001f)
        assertEquals(1f, ProgressDialogUiStateMapper.fraction(140), 0f)
    }

    @Test
    fun buildNormalizesNullStringsAndClampsProgress() {
        val state =
            ProgressDialogUiStateMapper.build(
                title = null,
                message = null,
                progress = 130,
                cancelText = null,
                cancelEnabled = true,
            )
        assertEquals("", state.title)
        assertEquals("", state.message)
        assertFalse(state.showMessage)
        assertEquals(100, state.progress)
        assertEquals("", state.cancelText)
        assertTrue(state.cancelEnabled)
    }

    @Test
    fun buildPreservesMessageVisibilityAndCancelState() {
        val visible =
            ProgressDialogUiStateMapper.build(
                title = "Title",
                message = "file.txt",
                progress = 55,
                cancelText = "Cancel",
                cancelEnabled = true,
            )
        assertTrue(visible.showMessage)
        assertEquals("file.txt", visible.message)
        assertEquals(55, visible.progress)
        assertTrue(visible.cancelEnabled)

        val pressed =
            ProgressDialogUiStateMapper.build(
                title = "Title",
                message = "file.txt",
                progress = 55,
                cancelText = "Canceling",
                cancelEnabled = false,
            )
        assertEquals("Canceling", pressed.cancelText)
        assertFalse(pressed.cancelEnabled)
    }

    @Test
    fun controllerUpdatesMessageProgressAndCancelState() {
        val controller = ProgressDialogController("Title", null, "Cancel")
        assertFalse(controller.state.showMessage)
        assertEquals("", controller.state.message)
        assertTrue(controller.state.cancelEnabled)

        controller.updateMessage("file.txt")
        controller.updateProgress(150)
        assertTrue(controller.state.showMessage)
        assertEquals("file.txt", controller.state.message)
        assertEquals(100, controller.state.progress)

        controller.updateMessage(null)
        controller.updateProgress(-5)
        assertFalse(controller.state.showMessage)
        assertEquals("", controller.state.message)
        assertEquals(0, controller.state.progress)

        controller.cancelPressed("Canceling")
        assertEquals("Canceling", controller.state.cancelText)
        assertFalse(controller.state.cancelEnabled)

        controller.cancelPressed(null)
        assertEquals("", controller.state.cancelText)
        assertFalse(controller.state.cancelEnabled)
    }
}
