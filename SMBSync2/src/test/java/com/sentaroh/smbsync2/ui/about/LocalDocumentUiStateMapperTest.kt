@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so, subject to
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

package com.sentaroh.smbsync2.ui.about

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalDocumentUiStateMapperTest {
    private fun labels(): LocalDocumentLabels =
        LocalDocumentLabels(
            close = "Close",
            loadError = "Load failed",
        )

    @Test
    fun build_mapsHtmlAndLabels() {
        val state = LocalDocumentUiStateMapper.build("Help", "<p>body</p>", labels())
        assertEquals("Help", state.title)
        assertEquals("<p>body</p>", state.html)
        assertEquals("Close", state.closeLabel)
        assertEquals("", state.errorNotice)
    }

    @Test
    fun build_nullNormalisesAndFailureExposesErrorNotice() {
        val state = LocalDocumentUiStateMapper.build(null, null, labels(), failed = true)
        assertEquals("", state.title)
        assertEquals("", state.html)
        assertEquals("Close", state.closeLabel)
        assertEquals("Load failed", state.errorNotice)
    }
}
