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
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.GlobalWorkArea
import com.sentaroh.android.SMBSync2.compose.components.smbsync2DialogCard
import com.sentaroh.android.Utilities.ThemeUtil
import com.sentaroh.smbsync2.ui.dialog.ProgressDialogController
import com.sentaroh.smbsync2.ui.dialog.ProgressDialogUiState
import com.sentaroh.smbsync2.ui.dialog.ProgressDialogUiStateMapper
import android.graphics.Color as AndroidColor

/**
 * phase50: Java-facing cancel callback for the Compose progress dialog.
 * The fragment owns the NotifyEvent dispatch and component contract.
 */
interface ProgressDialogListener {
    fun onCancel()
}

object ProgressDialogHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        controller: ProgressDialogController,
        usedTheme: Int,
        dynamicColor: Boolean,
        listener: ProgressDialogListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state = controller.state
            smbsync2ComposeTheme(
                usedTheme = usedTheme,
                dynamicColor = dynamicColor,
            ) {
                progressDialogScreen(
                    state = state,
                    listener = listener,
                )
            }
        }
        return composeView
    }
}

@Composable
fun progressDialogScreen(
    state: ProgressDialogUiState,
    listener: ProgressDialogListener,
) {
    smbsync2DialogCard(
        title = state.title,
        message = "",
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { ProgressDialogUiStateMapper.fraction(state.progress) },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                if (state.showMessage) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        actions = {
            TextButton(
                onClick = { listener.onCancel() },
                enabled = state.cancelEnabled,
            ) {
                Text(text = state.cancelText)
            }
        },
    )
}

/**
 * phase50: replaces CommonDialog.showProgressSpinIndicator's raw
 * framework dialog + legacy XML layout with a Compose indeterminate
 * spinner hosted in a ComponentDialog. The static helper still returns
 * the Dialog preloaded so callers' existing pd.show()/dismiss()
 * contract is unchanged.
 */
object ProgressSpinDialogHost {
    @JvmStatic
    fun create(activity: Activity): Dialog {
        val gp = GlobalWorkArea.getGlobalParameters(activity)
        val usedTheme = Smbsync2ThemeSetting.discriminator(gp.settingScreenTheme)
        val dialog = ComponentDialog(activity, ThemeUtil.getAppTheme(activity))
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(false)
        val composeView = ComposeView(activity)
        composeView.setContent {
            smbsync2ComposeTheme(
                usedTheme = usedTheme,
                dynamicColor = gp.settingUseDynamicColor,
            ) {
                progressSpinDialogScreen()
            }
        }
        dialog.setContentView(composeView)
        val window = dialog.window
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            window.setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
        }
        return dialog
    }
}

@Composable
fun progressSpinDialogScreen() {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Box(
            modifier = Modifier.padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp),
                strokeWidth = 4.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
