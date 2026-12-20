@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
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

package com.sentaroh.smbsync2.ui.dialog

import android.content.Context
import com.sentaroh.android.SMBSync2.R

/**
 * phase51: label bundle for the in-app local text/log viewer. Replaces
 * the former ACTION_VIEW hand-off to an external text viewer.
 */
data class TextFileViewerLabels(
    val copy: String,
    val copyCompleted: String,
    val close: String,
    val truncatedNotice: String,
    val readErrorNotice: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): TextFileViewerLabels =
            TextFileViewerLabels(
                copy = c.getString(R.string.msgs_info_storage_copy_clipboard),
                copyCompleted = c.getString(R.string.msgs_info_storage_copy_completed),
                close = c.getString(R.string.msgs_common_dialog_close),
                truncatedNotice = c.getString(R.string.msgs_log_file_viewer_truncated),
                readErrorNotice = c.getString(R.string.msgs_log_file_viewer_read_error),
            )
    }
}

data class TextFileViewerUiState(
    val title: String,
    val content: String,
    val copyLabel: String,
    val copyCompletedLabel: String,
    val closeLabel: String,
    val notice: String,
)

/**
 * phase51 pure mapper for the local text/log viewer. File reads stay in
 * the host; this mapper only normalises nulls and binds the labels.
 */
object TextFileViewerUiStateMapper {
    @JvmStatic
    @JvmOverloads
    fun build(
        title: String?,
        content: String?,
        labels: TextFileViewerLabels,
        notice: String? = null,
    ): TextFileViewerUiState =
        TextFileViewerUiState(
            title = title ?: "",
            content = content ?: "",
            copyLabel = labels.copy,
            copyCompletedLabel = labels.copyCompleted,
            closeLabel = labels.close,
            notice = notice ?: "",
        )
}
