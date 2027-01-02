@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
without restriction, including without limitation the rights to use,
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

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.util.Base64
import android.view.Window
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sentaroh.android.SMBSync2.CommonUtilities
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.smbsync2.ui.about.LocalDocumentLabels
import com.sentaroh.smbsync2.ui.about.LocalDocumentUiState
import com.sentaroh.smbsync2.ui.about.LocalDocumentUiStateMapper
import android.graphics.Color as AndroidColor

/**
 * phase52: in-app local document viewer for About links and bundled help
 * assets. The Markdown asset is converted with the existing MarkdownJ
 * pipeline (phase33) and rendered in a Compose-hosted WebView with all
 * navigation blocked: local viewing only, no browser hand-off.
 */
object LocalDocumentHost {
    @JvmStatic
    fun showDocument(
        activity: Activity,
        applicationTheme: Int,
        title: String?,
        asset: String?,
        usedTheme: Int,
        dynamicColor: Boolean,
        textZoomPercent: Int,
    ) {
        if (asset.isNullOrEmpty()) return
        val labels = LocalDocumentLabels.fromContext(activity)
        Thread {
            val html = CommonUtilities.convertMakdownToHtml(activity, asset)
            val state = LocalDocumentUiStateMapper.build(title, html, labels, html.isEmpty())
            if (activity.isFinishing || activity.isDestroyed) return@Thread
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                show(activity, applicationTheme, state, usedTheme, dynamicColor, textZoomPercent)
            }
        }.start()
    }

    @JvmStatic
    fun show(
        activity: Activity,
        applicationTheme: Int,
        state: LocalDocumentUiState,
        usedTheme: Int,
        dynamicColor: Boolean,
        textZoomPercent: Int,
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
                localDocumentScreen(
                    state = state,
                    textZoomPercent = textZoomPercent,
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
}

@Composable
fun localDocumentScreen(
    state: LocalDocumentUiState,
    textZoomPercent: Int,
    onClose: () -> Unit,
) {
    val backgroundArgb = MaterialTheme.colorScheme.surface.toArgb()
    val foregroundArgb = MaterialTheme.colorScheme.onSurface.toArgb()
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
                if (state.errorNotice.isNotEmpty()) {
                    Text(
                        text = state.errorNotice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (state.html.isNotEmpty()) {
                    AndroidView(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        factory = { context ->
                            WebView(context).apply {
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.blockNetworkLoads = true
                                settings.javaScriptEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient =
                                    object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                        ): Boolean = true

                                        @Deprecated("Deprecated in Java")
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            url: String?,
                                        ): Boolean = true
                                    }
                            }
                        },
                        update = { webView ->
                            webView.setBackgroundColor(backgroundArgb)
                            webView.settings.textZoom = textZoomPercent
                            val document = wrapLocalDocumentHtml(state.html, foregroundArgb, backgroundArgb)
                            val encoded = Base64.encodeToString(document.toByteArray(), Base64.NO_WRAP)
                            webView.loadData(encoded, "text/html", "base64")
                        },
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onClose) {
                        Text(text = state.closeLabel)
                    }
                }
            }
        }
    }
}

internal fun wrapLocalDocumentHtml(
    bodyHtml: String,
    foregroundArgb: Int,
    backgroundArgb: Int,
): String {
    val foreground = String.format("#%06X", foregroundArgb and 0xFFFFFF)
    val background = String.format("#%06X", backgroundArgb and 0xFFFFFF)
    return "<!DOCTYPE html><html><head>" +
        "<meta charset=\"utf-8\"/>" +
        "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>" +
        "<meta http-equiv=\"Content-Security-Policy\" " +
        "content=\"default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'\"/>" +
        "<style>" +
        "html,body{margin:0;padding:0;background:$background;color:$foreground;}" +
        "body{font-family:sans-serif;font-size:16px;line-height:1.45;padding:2px;color:$foreground;}" +
        "h1,h2,h3,h4{color:$foreground;line-height:1.25;}" +
        "a{color:$foreground;}" +
        "pre,code{white-space:pre-wrap;word-wrap:break-word;}" +
        "</style></head><body>" +
        bodyHtml +
        "</body></html>"
}
