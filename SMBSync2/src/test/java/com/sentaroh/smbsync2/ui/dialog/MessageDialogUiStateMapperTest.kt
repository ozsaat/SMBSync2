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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase38f oracle for the common-dialog Compose mapper: preserves the
 * legacy MessageDialogFragment / MessageDialogAppFragment type-string,
 * button-fallback, cancel-result and colour-flag semantics.
 */
class MessageDialogUiStateMapperTest {
    private fun labels(): MessageDialogLabels = MessageDialogLabels(ok = "OK-L", cancel = "Cancel-L")

    @Test
    fun supportTones_mapAllLegacyTypeCodes() {
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.supportTone("I"))
        assertEquals(MessageDialogTone.WARNING, MessageDialogUiStateMapper.supportTone("W"))
        assertEquals(MessageDialogTone.ERROR, MessageDialogUiStateMapper.supportTone("E"))
        assertEquals(MessageDialogTone.DANGER, MessageDialogUiStateMapper.supportTone("D"))
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.supportTone("?"))
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.supportTone(null))
    }

    @Test
    fun appTones_ignoreDangerAndUnknown() {
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.appTone("I"))
        assertEquals(MessageDialogTone.WARNING, MessageDialogUiStateMapper.appTone("W"))
        assertEquals(MessageDialogTone.ERROR, MessageDialogUiStateMapper.appTone("E"))
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.appTone("D"))
        assertEquals(MessageDialogTone.INFO, MessageDialogUiStateMapper.appTone(null))
    }

    @Test
    fun supportState_titleErrorAndDangerFlags() {
        val info = MessageDialogUiStateMapper.buildSupportDialogState(false, "I", "t", "m", "", "", null, labels())
        assertEquals(MessageDialogTone.INFO, info.tone)
        assertFalse(info.titleUsesErrorColor)
        assertFalse(info.dangerStyle)

        val warn = MessageDialogUiStateMapper.buildSupportDialogState(false, "W", "t", "m", "", "", null, labels())
        assertEquals(MessageDialogTone.WARNING, warn.tone)
        assertFalse(warn.titleUsesErrorColor)
        assertFalse(warn.dangerStyle)

        val error = MessageDialogUiStateMapper.buildSupportDialogState(false, "E", "t", "m", "", "", null, labels())
        assertEquals(MessageDialogTone.ERROR, error.tone)
        assertTrue(error.titleUsesErrorColor)
        assertFalse(error.dangerStyle)

        val danger = MessageDialogUiStateMapper.buildSupportDialogState(false, "D", "t", "m", "", "", null, labels())
        assertEquals(MessageDialogTone.DANGER, danger.tone)
        assertTrue(danger.titleUsesErrorColor)
        assertTrue(danger.dangerStyle)
    }

    @Test
    fun appState_neverUsesErrorTitleOrDangerStyle() {
        val expectedTones =
            listOf(
                "I" to MessageDialogTone.INFO,
                "W" to MessageDialogTone.WARNING,
                "E" to MessageDialogTone.ERROR,
                "D" to MessageDialogTone.INFO,
                "?" to MessageDialogTone.INFO,
                "" to MessageDialogTone.INFO,
            )
        for ((type, expectedTone) in expectedTones) {
            val state = MessageDialogUiStateMapper.buildAppDialogState(true, type, "t", "m", labels())
            assertEquals(expectedTone, state.tone)
            assertFalse(state.titleUsesErrorColor)
            assertFalse(state.dangerStyle)
            assertNull(state.messageTextColor)
            assertEquals("OK-L", state.confirmText)
            assertEquals("Cancel-L", state.dismissText)
        }
    }

    @Test
    fun appState_normalizesNullsAndDismissFlags() {
        val positive = MessageDialogUiStateMapper.buildAppDialogState(false, "I", null, null, labels())
        assertEquals("", positive.title)
        assertEquals("", positive.message)
        assertFalse(positive.showMessage)
        assertFalse(positive.showDismiss)
        assertEquals(true, MessageDialogUiStateMapper.cancelResult(positive.negative))

        val negative = MessageDialogUiStateMapper.buildAppDialogState(true, "W", "Title", "Body", labels())
        assertEquals("Title", negative.title)
        assertEquals("Body", negative.message)
        assertTrue(negative.showMessage)
        assertTrue(negative.showDismiss)
        assertEquals(false, MessageDialogUiStateMapper.cancelResult(negative.negative))
    }

    @Test
    fun buttonTexts_blankFallsBackToLabels_customPassesThrough() {
        val blank =
            MessageDialogUiStateMapper.buildSupportDialogState(
                true,
                "W",
                "t",
                "m",
                "",
                "",
                null,
                labels(),
            )
        assertEquals("OK-L", blank.confirmText)
        assertEquals("Cancel-L", blank.dismissText)
        assertTrue(blank.showDismiss)

        val nulls =
            MessageDialogUiStateMapper.buildSupportDialogState(
                true,
                "W",
                "t",
                "m",
                null,
                null,
                null,
                labels(),
            )
        assertEquals("OK-L", nulls.confirmText)
        assertEquals("Cancel-L", nulls.dismissText)

        val custom =
            MessageDialogUiStateMapper.buildSupportDialogState(
                true,
                "D",
                "t",
                "m",
                "Confirm-L",
                "Back-L",
                null,
                labels(),
            )
        assertEquals("Confirm-L", custom.confirmText)
        assertEquals("Back-L", custom.dismissText)
        assertTrue(custom.showDismiss)
    }

    @Test
    fun negativeFlag_controlsDismissButtonAndCancelResult() {
        val positive =
            MessageDialogUiStateMapper.buildSupportDialogState(false, "I", "t", "m", "", "", null, labels())
        assertFalse(positive.negative)
        assertFalse(positive.showDismiss)
        assertEquals(true, MessageDialogUiStateMapper.cancelResult(positive.negative))

        val negative =
            MessageDialogUiStateMapper.buildSupportDialogState(true, "W", "t", "m", "", "", null, labels())
        assertTrue(negative.negative)
        assertTrue(negative.showDismiss)
        assertEquals(false, MessageDialogUiStateMapper.cancelResult(negative.negative))
    }

    @Test
    fun messageAndTitle_nullNormalized_emptyMessageHidden() {
        val state = MessageDialogUiStateMapper.buildSupportDialogState(true, "I", null, null, "", "", null, labels())
        assertEquals("", state.title)
        assertEquals("", state.message)
        assertFalse(state.showMessage)

        val withMessage =
            MessageDialogUiStateMapper.buildSupportDialogState(true, "I", "Title", "Body", "", "", null, labels())
        assertEquals("Title", withMessage.title)
        assertEquals("Body", withMessage.message)
        assertTrue(withMessage.showMessage)
    }

    @Test
    fun messageTextColor_passthroughOnlyOnSupportBuilder() {
        val support =
            MessageDialogUiStateMapper.buildSupportDialogState(
                true,
                "E",
                "t",
                "m",
                "",
                "",
                0xFF00FF00.toInt(),
                labels(),
            )
        assertEquals(0xFF00FF00.toInt(), support.messageTextColor)

        val app = MessageDialogUiStateMapper.buildAppDialogState(true, "E", "t", "m", labels())
        assertNull(app.messageTextColor)
    }
}
