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

package com.sentaroh.android.SMBSync2.compose.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.Smbsync2Spacing
import com.sentaroh.android.SMBSync2.compose.smbsync2StatusColors

/**
 * phase50 shared dialog surface: the single-window Material 3 alert
 * card used by the Compose message dialog, progress dialogs and the
 * settings edit/picker dialogs. Deliberately NOT the M3 AlertDialog
 * composable when hosted inside a DialogFragment's ComponentDialog
 * (that would stack a second window); callers that are already inside
 * a Compose tree use [smbsync2AlertDialog], whose Dialog wrapper is a
 * ComponentDialog subclass and therefore keeps the ComponentDialog
 * hosting contract (including SecureFlagPolicy).
 */
@Composable
fun smbsync2DialogCard(
    title: String,
    modifier: Modifier = Modifier,
    message: String = "",
    @DrawableRes iconRes: Int? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    messageColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(Smbsync2Spacing.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (iconRes != null) {
                        Image(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.width(Smbsync2Spacing.sm))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = titleColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (message.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(Smbsync2Spacing.lg))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = messageColor,
                        modifier =
                            Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                    )
                }
                if (content != null) {
                    Spacer(modifier = Modifier.height(Smbsync2Spacing.lg))
                    content()
                }
                Spacer(modifier = Modifier.height(Smbsync2Spacing.xl))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

/**
 * phase50 Compose-tree alert dialog: one ComponentDialog-backed window
 * (androidx.compose.ui.window.Dialog's DialogWrapper extends
 * ComponentDialog) rendering the shared [smbsync2DialogCard]. Secure
 * surfaces pass SecureFlagPolicy.SecureOn.
 */
@Composable
fun smbsync2AlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = "",
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    @DrawableRes iconRes: Int? = null,
    danger: Boolean = false,
    confirmEnabled: Boolean = true,
    securePolicy: SecureFlagPolicy = SecureFlagPolicy.Inherit,
    properties: DialogProperties = DialogProperties(securePolicy = securePolicy),
    content: (@Composable () -> Unit)? = null,
) {
    val containerColor =
        if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val titleColor =
        if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val messageColor =
        if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val confirmColor =
        if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        smbsync2DialogCard(
            title = title,
            modifier = modifier,
            message = message,
            iconRes = iconRes,
            containerColor = containerColor,
            titleColor = titleColor,
            messageColor = messageColor,
            content = content,
        ) {
            if (dismissText != null && onDismiss != null) {
                TextButton(onClick = onDismiss) {
                    Text(text = dismissText)
                }
                Spacer(modifier = Modifier.width(Smbsync2Spacing.sm))
            }
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = confirmColor),
            ) {
                Text(text = confirmText)
            }
        }
    }
}

enum class Smbsync2BannerTone {
    INFO,
    WARNING,
    ERROR,
}

@DrawableRes
fun smbsync2BannerIconRes(tone: Smbsync2BannerTone): Int =
    when (tone) {
        Smbsync2BannerTone.INFO -> R.drawable.ms_info
        Smbsync2BannerTone.WARNING -> R.drawable.ms_warning
        Smbsync2BannerTone.ERROR -> R.drawable.ms_error
    }

/**
 * phase50 shared inline message/error banner: live-region tonal surface
 * driven by the semantic status tokens (ERROR keeps the M3 error pair
 * used by the existing editor validation summaries).
 */
@Composable
fun smbsync2MessageBanner(
    message: String,
    tone: Smbsync2BannerTone,
    modifier: Modifier = Modifier,
) {
    val status = smbsync2StatusColors()
    val container =
        when (tone) {
            Smbsync2BannerTone.INFO -> status.infoContainer
            Smbsync2BannerTone.WARNING -> status.warningContainer
            Smbsync2BannerTone.ERROR -> MaterialTheme.colorScheme.errorContainer
        }
    val content =
        when (tone) {
            Smbsync2BannerTone.INFO -> status.info
            Smbsync2BannerTone.WARNING -> status.warning
            Smbsync2BannerTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        }
    val iconRes = smbsync2BannerIconRes(tone)
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Smbsync2Spacing.md, vertical = Smbsync2Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = content,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * phase50 shared snackbar host: M3 SnackbarHost with the app's rounded
 * shape and inverse-surface tonal pair, used for undo/action feedback.
 */
@Composable
fun smbsync2SnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            modifier = Modifier.padding(Smbsync2Spacing.md),
            shape = MaterialTheme.shapes.small,
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = MaterialTheme.colorScheme.inversePrimary,
        )
    }
}
