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

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.smbsync2DialogCard
import com.sentaroh.smbsync2.ui.dialog.MessageDialogTone
import com.sentaroh.smbsync2.ui.dialog.MessageDialogUiState

/**
 * phase38f: Java-facing listener for the Compose message dialog. The
 * Java fragments own the DialogFragment lifecycle and NotifyEvent
 * dispatch; the Compose layer only forwards the button results.
 */
interface MessageDialogListener {
    fun onConfirm()

    fun onDismiss()
}

/**
 * phase38f: hosts the Material3 alert-dialog surface in the
 * DialogFragment's own ComponentDialog window. Deliberately NOT the
 * androidx.compose.material3.AlertDialog wrapper: that composable opens
 * a second dialog window, which would stack two windows on top of the
 * DialogFragment's own window and break the legacy onCancel parity.
 * One window, Material3 alert-dialog styling, preserved semantics.
 * phase50: the shared smbsync2DialogCard renders the surface/actions.
 */
object MessageDialogHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        state: MessageDialogUiState,
        usedTheme: Int,
        dynamicColor: Boolean,
        listener: MessageDialogListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            smbsync2ComposeTheme(
                usedTheme = usedTheme,
                dynamicColor = dynamicColor,
            ) {
                messageDialogScreen(
                    state = state,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun messageDialogScreen(
    state: MessageDialogUiState,
    listener: MessageDialogListener,
) {
    val containerColor =
        if (state.dangerStyle) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val titleColor =
        when {
            state.dangerStyle -> MaterialTheme.colorScheme.onErrorContainer
            state.titleUsesErrorColor -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        }
    val messageColor =
        state.messageTextColor?.let { Color(it) }
            ?: if (state.dangerStyle) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
    smbsync2DialogCard(
        title = state.title,
        iconRes = messageDialogIcon(state.tone),
        message = if (state.showMessage) state.message else "",
        containerColor = containerColor,
        titleColor = titleColor,
        messageColor = messageColor,
    ) {
        if (state.showDismiss) {
            TextButton(onClick = { listener.onDismiss() }) {
                Text(text = state.dismissText)
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        TextButton(
            onClick = { listener.onConfirm() },
            colors =
                ButtonDefaults.textButtonColors(
                    contentColor =
                        if (state.dangerStyle) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                ),
        ) {
            Text(text = state.confirmText)
        }
    }
}

private fun messageDialogIcon(tone: MessageDialogTone): Int =
    when (tone) {
        MessageDialogTone.INFO -> R.drawable.ms_info
        MessageDialogTone.WARNING -> R.drawable.ms_warning
        MessageDialogTone.ERROR, MessageDialogTone.DANGER -> R.drawable.ms_error
    }
