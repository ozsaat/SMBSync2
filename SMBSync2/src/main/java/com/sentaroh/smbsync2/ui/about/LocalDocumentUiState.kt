@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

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

import android.content.Context
import com.sentaroh.android.SMBSync2.R

/**
 * phase52: label bundle and pure mapper for the in-app local
 * documentation viewer (About links and bundled help assets). No network
 * or external browser hand-off: the host renders asset HTML only and
 * blocks navigation.
 */
data class LocalDocumentLabels(
    val close: String,
    val loadError: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): LocalDocumentLabels =
            LocalDocumentLabels(
                close = c.getString(R.string.msgs_common_dialog_close),
                loadError = c.getString(R.string.msgs_local_document_load_error),
            )
    }
}

data class LocalDocumentUiState(
    val title: String,
    val html: String,
    val closeLabel: String,
    val errorNotice: String,
)

object LocalDocumentUiStateMapper {
    @JvmStatic
    @JvmOverloads
    fun build(
        title: String?,
        html: String?,
        labels: LocalDocumentLabels,
        failed: Boolean = false,
    ): LocalDocumentUiState =
        LocalDocumentUiState(
            title = title ?: "",
            html = html ?: "",
            closeLabel = labels.close,
            errorNotice = if (failed) labels.loadError else "",
        )
}
