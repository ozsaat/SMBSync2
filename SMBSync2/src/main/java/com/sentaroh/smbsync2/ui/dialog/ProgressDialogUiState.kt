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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class ProgressDialogUiState(
    val title: String,
    val message: String,
    val progress: Int,
    val cancelText: String,
    val cancelEnabled: Boolean,
) {
    val showMessage: Boolean
        get() = message.isNotEmpty()
}

/**
 * phase50 pure mapper for the Compose progress dialog replacing the
 * retired progress_bar_dlg_fragment.xml layout. Progress values are
 * clamped to the legacy 0..100 horizontal ProgressBar range; null
 * arguments normalize like the legacy text-view defaults.
 */
object ProgressDialogUiStateMapper {
    @JvmStatic
    fun clampProgress(progress: Int): Int = progress.coerceIn(0, 100)

    @JvmStatic
    fun fraction(progress: Int): Float = clampProgress(progress) / 100f

    @JvmStatic
    fun normalizeText(text: String?): String = text ?: ""

    @JvmStatic
    fun build(
        title: String?,
        message: String?,
        progress: Int,
        cancelText: String?,
        cancelEnabled: Boolean,
    ): ProgressDialogUiState =
        ProgressDialogUiState(
            title = normalizeText(title),
            message = normalizeText(message),
            progress = clampProgress(progress),
            cancelText = normalizeText(cancelText),
            cancelEnabled = cancelEnabled,
        )
}

/**
 * phase50 Compose state bridge for the legacy ProgressBarDialogFragment
 * contract: the Java fragment keeps the Bundle keys/NotifyEvent logic
 * and pushes updateMsgText/updateProgress through this controller.
 */
class ProgressDialogController(
    title: String?,
    message: String?,
    cancelText: String?,
) {
    var state by
        mutableStateOf(
            ProgressDialogUiStateMapper.build(
                title = title,
                message = message,
                progress = 0,
                cancelText = cancelText,
                cancelEnabled = true,
            ),
        )
        private set

    fun updateMessage(message: String?) {
        state = state.copy(message = ProgressDialogUiStateMapper.normalizeText(message))
    }

    fun updateProgress(progress: Int) {
        state = state.copy(progress = ProgressDialogUiStateMapper.clampProgress(progress))
    }

    fun cancelPressed(pressedText: String?) {
        state =
            state.copy(
                cancelText = ProgressDialogUiStateMapper.normalizeText(pressedText),
                cancelEnabled = false,
            )
    }
}
