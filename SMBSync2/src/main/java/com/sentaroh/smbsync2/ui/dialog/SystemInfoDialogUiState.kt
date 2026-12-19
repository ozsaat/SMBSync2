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

import android.content.Context
import com.sentaroh.android.SMBSync2.R

/**
 * phase38f: label bundle for the storage/system-info dialog (formerly
 * rendered with the retired common_dialog.xml layout).
 */
data class SystemInfoDialogLabels(
    val title: String,
    val copy: String,
    val send: String,
    val close: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): SystemInfoDialogLabels =
            SystemInfoDialogLabels(
                title = c.getString(R.string.msgs_menu_list_storage_info),
                copy = c.getString(R.string.msgs_info_storage_copy_clipboard),
                send = c.getString(R.string.msgs_info_storage_send_btn_title),
                close = c.getString(R.string.msgs_common_dialog_close),
            )
    }
}

data class SystemInfoDialogUiState(
    val title: String,
    val message: String,
    val copyLabel: String,
    val sendLabel: String,
    val closeLabel: String,
)

/**
 * phase38f pure mapper for the storage/system-info dialog. The message
 * body is assembled by ActivityMain (listSystemInfo) and passed through;
 * all visible labels come from SystemInfoDialogLabels (resources).
 */
object SystemInfoDialogUiStateMapper {
    @JvmStatic
    fun build(
        message: String?,
        labels: SystemInfoDialogLabels,
    ): SystemInfoDialogUiState =
        SystemInfoDialogUiState(
            title = labels.title,
            message = message ?: "",
            copyLabel = labels.copy,
            sendLabel = labels.send,
            closeLabel = labels.close,
        )
}
