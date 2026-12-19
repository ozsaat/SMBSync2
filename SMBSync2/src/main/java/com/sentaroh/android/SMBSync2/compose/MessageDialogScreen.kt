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

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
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
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = containerColor,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(messageDialogIcon(state.tone)),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = titleColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (state.showMessage) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = messageColor,
                        modifier =
                            Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.showDismiss) {
                        TextButton(onClick = { listener.onDismiss() }) {
                            Text(text = state.dismissText)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    TextButton(onClick = { listener.onConfirm() }) {
                        Text(text = state.confirmText)
                    }
                }
            }
        }
    }
}

private fun messageDialogIcon(tone: MessageDialogTone): Int =
    when (tone) {
        MessageDialogTone.INFO -> R.drawable.ms_info
        MessageDialogTone.WARNING -> R.drawable.ms_warning
        MessageDialogTone.ERROR, MessageDialogTone.DANGER -> R.drawable.ms_error
    }
