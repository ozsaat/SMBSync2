@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2StatusTone
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2ListItem
import com.sentaroh.android.SMBSync2.compose.components.smbsync2SettingsGroupCard
import com.sentaroh.android.SMBSync2.compose.components.statusPill
import com.sentaroh.smbsync2.ui.settings.ApplicationPasswordPanelMapper
import com.sentaroh.smbsync2.ui.settings.ApplicationPasswordPanelState
import com.sentaroh.smbsync2.ui.settings.ApplicationPasswordPanelViewModel
import com.sentaroh.smbsync2.ui.settings.PasswordPanelToggle
import android.graphics.Color as AndroidColor

interface ApplicationPasswordPanelListener {
    fun onCreatePassword()

    fun onChangePassword()

    fun onRemovePasswordConfirmed()

    fun onToggleChanged(
        toggle: PasswordPanelToggle,
        checked: Boolean,
    )
}

/**
 * phase44: Java-facing host for the application-password panel. The panel
 * is rendered by Compose inside a ComponentDialog (never a plain
 * android.app.Dialog) whose window keeps the phase30 credential-surface
 * FLAG_SECURE hardening, so screenshots and recents thumbnails of the
 * password panel stay blocked.
 */
object ApplicationPasswordPanelHost {
    @JvmStatic
    fun show(
        activity: Activity,
        applicationTheme: Int,
        screenThemeValue: String,
        dynamicColor: Boolean,
        viewModel: ApplicationPasswordPanelViewModel,
        listener: ApplicationPasswordPanelListener,
    ) {
        val dialog = ComponentDialog(activity, applicationTheme)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.setCanceledOnTouchOutside(true)
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme = Smbsync2ThemeSetting.discriminator(screenThemeValue),
                dynamicColor = dynamicColor,
            ) {
                applicationPasswordPanelScreen(
                    state = state,
                    listener = listener,
                    onDismiss = { dialog.dismiss() },
                )
            }
        }
        dialog.setContentView(composeView)
        val window = dialog.window
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        }
        dialog.show()
    }
}

@Composable
fun applicationPasswordPanelScreen(
    state: ApplicationPasswordPanelState,
    listener: ApplicationPasswordPanelListener,
    onDismiss: () -> Unit,
) {
    var confirmRemove by remember { mutableStateOf(false) }
    val created = state.passwordCreated
    val statusLabel =
        ApplicationPasswordPanelMapper.statusText(
            created = created,
            createdLabel = stringResource(R.string.settings_security_application_password_created),
            notCreatedLabel = stringResource(R.string.settings_security_application_password_not_created),
        )
    val statusTone = if (created) Smbsync2StatusTone.SUCCESS else Smbsync2StatusTone.NEUTRAL
    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val maxPanelHeight = maxHeight * 0.92f
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxPanelHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_security_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.settings_security_application_password_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.msgs_common_dialog_close))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ms_info),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        statusPill(
                            label = statusLabel,
                            tone = statusTone,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (confirmRemove) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.settings_security_application_password_confirm_remove),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = { confirmRemove = false }) {
                                    Text(text = stringResource(R.string.msgs_common_dialog_cancel))
                                }
                                Button(
                                    onClick = {
                                        confirmRemove = false
                                        listener.onRemovePasswordConfirmed()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(text = stringResource(R.string.settings_security_application_password_label_remove))
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { listener.onCreatePassword() },
                                enabled = ApplicationPasswordPanelMapper.canCreate(state),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_security_application_password_label_create),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FilledTonalButton(
                                onClick = { listener.onChangePassword() },
                                enabled = ApplicationPasswordPanelMapper.canModify(state),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_security_application_password_label_change),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(
                            onClick = { confirmRemove = true },
                            enabled = ApplicationPasswordPanelMapper.canModify(state),
                            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_security_application_password_label_remove),
                                color =
                                    if (ApplicationPasswordPanelMapper.canModify(state)) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    },
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                sectionHeader(
                    title = stringResource(R.string.settings_security_application_password_protect_title),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                smbsync2SettingsGroupCard(modifier = Modifier.fillMaxWidth()) {
                    passwordToggleRow(
                        state = state,
                        toggle = PasswordPanelToggle.AUTH_TIMEOUT,
                        title = stringResource(R.string.settings_security_use_auth_timeout_title),
                        listener = listener,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    passwordToggleRow(
                        state = state,
                        toggle = PasswordPanelToggle.APP_STARTUP,
                        title =
                            stringResource(
                                R.string.settings_security_application_password_use_app_startup_title,
                            ),
                        listener = listener,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    passwordToggleRow(
                        state = state,
                        toggle = PasswordPanelToggle.EDIT_TASK,
                        title =
                            stringResource(
                                R.string.settings_security_application_password_use_edit_task_title,
                            ),
                        listener = listener,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    passwordToggleRow(
                        state = state,
                        toggle = PasswordPanelToggle.EXPORT_TASK,
                        title =
                            stringResource(
                                R.string.settings_security_application_password_use_export_task_title,
                            ),
                        listener = listener,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    passwordToggleRow(
                        state = state,
                        toggle = PasswordPanelToggle.INIT_SMB_ACCOUNT,
                        title =
                            stringResource(
                                R.string.settings_security_init_smb_account_password_title,
                            ),
                        listener = listener,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun passwordToggleRow(
    state: ApplicationPasswordPanelState,
    toggle: PasswordPanelToggle,
    title: String,
    listener: ApplicationPasswordPanelListener,
) {
    val checked = ApplicationPasswordPanelMapper.toggleChecked(state, toggle)
    val enabled = ApplicationPasswordPanelMapper.toggleEnabled(state, toggle)
    val rowAction = { if (enabled) listener.onToggleChanged(toggle, !checked) }
    smbsync2ListItem(
        headline = title,
        onClick = rowAction,
        enabled = enabled,
        headlineColor =
            if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            },
        headlineMaxLines = Int.MAX_VALUE,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = { value -> if (enabled) listener.onToggleChanged(toggle, value) },
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = title },
            )
        },
    )
}
