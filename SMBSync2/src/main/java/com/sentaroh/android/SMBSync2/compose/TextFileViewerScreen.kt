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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.PersistableBundle
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentDialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.smbsync2.ui.dialog.TextFileViewerLabels
import com.sentaroh.smbsync2.ui.dialog.TextFileViewerUiState
import com.sentaroh.smbsync2.ui.dialog.TextFileViewerUiStateMapper
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.Callable
import android.graphics.Color as AndroidColor

/**
 * phase51: in-app local text/log viewer. Log files stay on-device:
 * reading, viewing and copying use local storage and the clipboard only
 * (no ACTION_VIEW, share picker or e-mail hand-off).
 */
object TextFileViewerHost {
    @JvmStatic
    fun showFile(
        activity: Activity,
        applicationTheme: Int,
        title: String?,
        path: String?,
        usedTheme: Int,
        dynamicColor: Boolean,
    ) {
        if (path == null || path.isEmpty()) return
        showSource(activity, applicationTheme, title, Callable { FileInputStream(path) }, usedTheme, dynamicColor, null)
    }

    @JvmStatic
    fun showSource(
        activity: Activity,
        applicationTheme: Int,
        title: String?,
        source: Callable<InputStream>,
        usedTheme: Int,
        dynamicColor: Boolean,
        onUnavailable: Runnable?,
    ) {
        val labels = TextFileViewerLabels.fromContext(activity)
        Thread {
            val result = readText(source)
            if (activity.isFinishing || activity.isDestroyed) return@Thread
            val notice =
                when {
                    result.failed -> labels.readErrorNotice
                    result.truncated -> labels.truncatedNotice
                    else -> ""
                }
            val state = TextFileViewerUiStateMapper.build(title, result.content, labels, notice)
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (result.failed && onUnavailable != null) {
                    onUnavailable.run()
                } else {
                    show(activity, applicationTheme, state, usedTheme, dynamicColor)
                }
            }
        }.start()
    }

    @JvmStatic
    fun show(
        activity: Activity,
        applicationTheme: Int,
        state: TextFileViewerUiState,
        usedTheme: Int,
        dynamicColor: Boolean,
    ) {
        val dialog = ComponentDialog(activity, applicationTheme)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCanceledOnTouchOutside(false)
        val composeView = ComposeView(activity)
        composeView.setContent {
            smbsync2ComposeTheme(
                usedTheme = usedTheme,
                dynamicColor = dynamicColor,
            ) {
                textFileViewerScreen(
                    state = state,
                    onClose = { dialog.dismiss() },
                )
            }
        }
        dialog.setContentView(composeView)
        val window = dialog.window
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        }
        dialog.setOnCancelListener { dialog.dismiss() }
        dialog.show()
    }

    private data class ReadResult(
        val content: String,
        val truncated: Boolean,
        val failed: Boolean,
    )

    private fun readText(source: Callable<InputStream>): ReadResult {
        val builder = StringBuilder()
        var truncated = false
        try {
            source.call().use { input ->
                InputStreamReader(input, Charsets.UTF_8).use { reader ->
                    val buffer = CharArray(8192)
                    while (builder.length < MAX_VIEW_CHARS) {
                        val want = minOf(buffer.size, MAX_VIEW_CHARS - builder.length)
                        val count = reader.read(buffer, 0, want)
                        if (count < 0) break
                        builder.append(buffer, 0, count)
                    }
                    if (builder.length >= MAX_VIEW_CHARS && reader.read() >= 0) {
                        truncated = true
                    }
                }
            }
        } catch (e: Exception) {
            return ReadResult(builder.toString(), truncated, true)
        }
        return ReadResult(builder.toString(), truncated, false)
    }

    private const val MAX_VIEW_CHARS = 4 * 1024 * 1024
}

@Composable
fun textFileViewerScreen(
    state: TextFileViewerUiState,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ms_file_open),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                if (state.notice.isNotEmpty()) {
                    Text(
                        text = state.notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text(
                        text = state.content,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText(state.title, state.content)
                            if (Build.VERSION.SDK_INT >= 33) {
                                clip.description.setExtras(PersistableBundle())
                                clip.description.extras?.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                            }
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, state.copyCompletedLabel, Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Text(text = state.copyLabel)
                    }
                    TextButton(onClick = onClose) {
                        Text(text = state.closeLabel)
                    }
                }
            }
        }
    }
}
