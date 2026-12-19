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
 * phase38f: label bundle for the common message dialog. Resolved from
 * resources once at the Java fragment boundary so the Compose dialog
 * itself carries no hardcoded user-visible strings.
 */
data class MessageDialogLabels(
    val ok: String,
    val cancel: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): MessageDialogLabels =
            MessageDialogLabels(
                ok = c.getString(R.string.msgs_common_dialog_ok),
                cancel = c.getString(R.string.msgs_common_dialog_cancel),
            )
    }
}

enum class MessageDialogTone {
    INFO,
    WARNING,
    ERROR,
    DANGER,
}

/**
 * phase38f: immutable Compose representation of the legacy
 * common_dialog.xml dialog (title icon, title, message, OK/Cancel).
 * [messageTextColor] is the optional caller-supplied ARGB override
 * (the old setMessageTextColor passthrough); null means theme default.
 */
data class MessageDialogUiState(
    val tone: MessageDialogTone,
    val negative: Boolean,
    val title: String,
    val message: String,
    val confirmText: String,
    val dismissText: String,
    val showDismiss: Boolean,
    val titleUsesErrorColor: Boolean,
    val dangerStyle: Boolean,
    val messageTextColor: Int?,
) {
    val showMessage: Boolean
        get() = message.isNotEmpty()
}

/**
 * phase38f pure mapper: the legacy MessageDialogFragment /
 * MessageDialogAppFragment type-string and button-fallback rules. Kept
 * pure-JVM so the behaviour freeze is oracle-pinned
 * (MessageDialogUiStateMapperTest).
 *
 * Support-fragment semantics (the app's ~140 showCommonDialog sites):
 * - "I" info, "W" warning, "E" error (error-coloured title), "D"
 *   danger (error-coloured title + danger container + error message);
 * - blank custom button text falls back to the locale OK / Cancel;
 * - negative=false hides Cancel (OK/back confirm); negative=true
 *   shows Cancel (back cancels).
 *
 * Framework MessageDialogAppFragment semantics (its 3 framework hosts):
 * - only the icon follows "I"/"W"/"E"; "D" is not special there;
 * - title always uses the normal title colour, no danger styling;
 * - no custom button-text or message-colour passthrough (upstream).
 */
object MessageDialogUiStateMapper {
    @JvmStatic
    fun buildSupportDialogState(
        negative: Boolean,
        type: String?,
        title: String?,
        msgtext: String?,
        buttonTextOk: String?,
        buttonTextCancel: String?,
        messageTextColor: Int?,
        labels: MessageDialogLabels,
    ): MessageDialogUiState {
        val tone = supportTone(type)
        return buildState(
            negative = negative,
            tone = tone,
            title = safeString(title),
            message = safeString(msgtext),
            buttonTextOk = buttonTextOk,
            buttonTextCancel = buttonTextCancel,
            messageTextColor = messageTextColor,
            labels = labels,
            titleUsesErrorColor = tone == MessageDialogTone.ERROR || tone == MessageDialogTone.DANGER,
            dangerStyle = tone == MessageDialogTone.DANGER,
        )
    }

    @JvmStatic
    fun buildAppDialogState(
        negative: Boolean,
        type: String?,
        title: String?,
        msgtext: String?,
        labels: MessageDialogLabels,
    ): MessageDialogUiState {
        val tone = appTone(type)
        return buildState(
            negative = negative,
            tone = tone,
            title = safeString(title),
            message = safeString(msgtext),
            buttonTextOk = "",
            buttonTextCancel = "",
            messageTextColor = null,
            labels = labels,
            titleUsesErrorColor = false,
            dangerStyle = false,
        )
    }

    @JvmStatic
    fun supportTone(type: String?): MessageDialogTone =
        when (type) {
            "W" -> MessageDialogTone.WARNING
            "E" -> MessageDialogTone.ERROR
            "D" -> MessageDialogTone.DANGER
            else -> MessageDialogTone.INFO
        }

    @JvmStatic
    fun appTone(type: String?): MessageDialogTone =
        when (type) {
            "W" -> MessageDialogTone.WARNING
            "E" -> MessageDialogTone.ERROR
            else -> MessageDialogTone.INFO
        }

    /**
     * Back/outside-dismiss result parity with the legacy onCancel:
     * negative dialogs cancel (false), single-OK dialogs confirm (true).
     */
    @JvmStatic
    fun cancelResult(negative: Boolean): Boolean = !negative

    private fun safeString(value: String?): String = value ?: ""

    private fun buildState(
        negative: Boolean,
        tone: MessageDialogTone,
        title: String,
        message: String,
        buttonTextOk: String?,
        buttonTextCancel: String?,
        messageTextColor: Int?,
        labels: MessageDialogLabels,
        titleUsesErrorColor: Boolean,
        dangerStyle: Boolean,
    ): MessageDialogUiState {
        val okText = buttonTextOk?.takeIf { it.isNotEmpty() } ?: labels.ok
        val cancelText = buttonTextCancel?.takeIf { it.isNotEmpty() } ?: labels.cancel
        return MessageDialogUiState(
            tone = tone,
            negative = negative,
            title = title,
            message = message,
            confirmText = okText,
            dismissText = cancelText,
            showDismiss = negative,
            titleUsesErrorColor = titleUsesErrorColor,
            dangerStyle = dangerStyle,
            messageTextColor = messageTextColor,
        )
    }
}
