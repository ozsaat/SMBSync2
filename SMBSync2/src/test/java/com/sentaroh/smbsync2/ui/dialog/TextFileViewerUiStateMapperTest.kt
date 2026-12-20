@file:Suppress("ktlint:standard:package-name")

package com.sentaroh.smbsync2.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Test

class TextFileViewerUiStateMapperTest {
    private fun labels(): TextFileViewerLabels =
        TextFileViewerLabels(
            copy = "Copy",
            copyCompleted = "Copied",
            close = "Close",
            truncatedNotice = "Truncated",
            readErrorNotice = "Read error",
        )

    @Test
    fun build_mapsLabelsAndContent() {
        val state = TextFileViewerUiStateMapper.build("log.txt", "line1\nline2", labels(), "Truncated")
        assertEquals("log.txt", state.title)
        assertEquals("line1\nline2", state.content)
        assertEquals("Copy", state.copyLabel)
        assertEquals("Copied", state.copyCompletedLabel)
        assertEquals("Close", state.closeLabel)
        assertEquals("Truncated", state.notice)
    }

    @Test
    fun build_nullTitleAndContentNormaliseToEmpty() {
        val state = TextFileViewerUiStateMapper.build(null, null, labels())
        assertEquals("", state.title)
        assertEquals("", state.content)
        assertEquals("", state.notice)
    }
}
