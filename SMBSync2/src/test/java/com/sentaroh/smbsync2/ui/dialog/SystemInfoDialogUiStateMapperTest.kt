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
import org.junit.Test

/**
 * phase38f oracle for the storage/system-info Compose dialog mapper:
 * labels flow verbatim from SystemInfoDialogLabels and a null message
 * normalises to empty.
 */
class SystemInfoDialogUiStateMapperTest {
    private fun labels(): SystemInfoDialogLabels =
        SystemInfoDialogLabels(
            title = "System info",
            copy = "Copy",
            send = "Send",
            close = "Close",
        )

    @Test
    fun build_mapsAllLabelsAndMessage() {
        val state = SystemInfoDialogUiStateMapper.build("line1\nline2", labels())
        assertEquals("System info", state.title)
        assertEquals("line1\nline2", state.message)
        assertEquals("Copy", state.copyLabel)
        assertEquals("Send", state.sendLabel)
        assertEquals("Close", state.closeLabel)
    }

    @Test
    fun build_nullMessageNormalisesToEmpty() {
        val state = SystemInfoDialogUiStateMapper.build(null, labels())
        assertEquals("", state.message)
    }
}
