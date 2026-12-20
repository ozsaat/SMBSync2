@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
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
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.compose.components.smbsync2ListItem
import com.sentaroh.android.SMBSync2.compose.components.smbsync2SettingsGroupCard
import com.sentaroh.smbsync2.ui.about.AboutDocument
import com.sentaroh.smbsync2.ui.about.AboutHelpTopic
import com.sentaroh.smbsync2.ui.about.AboutUiState
import com.sentaroh.smbsync2.ui.about.AboutUtility
import android.graphics.Color as AndroidColor

/**
 * phase52: Java-facing listener for the Compose About page. Documents and
 * help entries open the in-app local document viewer; utilities dispatch
 * to the existing ActivityMain actions.
 */
interface AboutDialogListener {
    fun onOpenAsset(
        title: String,
        asset: String,
    )

    fun onUtility(utility: AboutUtility)
}

object AboutDialogHost {
    @JvmStatic
    fun show(
        activity: Activity,
        applicationTheme: Int,
        state: AboutUiState,
        usedTheme: Int,
        dynamicColor: Boolean,
        listener: AboutDialogListener,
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
                aboutDialogScreen(
                    state = state,
                    listener =
                        object : AboutDialogListener {
                            override fun onOpenAsset(
                                title: String,
                                asset: String,
                            ) {
                                listener.onOpenAsset(title, asset)
                            }

                            override fun onUtility(utility: AboutUtility) {
                                dialog.dismiss()
                                listener.onUtility(utility)
                            }
                        },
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
fun aboutDialogScreen(
    state: AboutUiState,
    listener: AboutDialogListener,
    onClose: () -> Unit,
) {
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
                        painter = painterResource(R.drawable.ms_info),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.versionText.isNotEmpty()) {
                            Text(
                                text = state.versionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 12.dp),
                ) {
                    smbsync2SettingsGroupCard(title = state.informationTitle) {
                        for ((index, document) in state.documents.withIndex()) {
                            aboutLinkRow(
                                title = document.title,
                                iconRes = aboutDocumentIcon(document.document),
                                onClick = { listener.onOpenAsset(document.title, document.asset) },
                            )
                            if (index < state.documents.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    smbsync2SettingsGroupCard(title = state.helpTitle) {
                        for ((index, help) in state.helpTopics.withIndex()) {
                            aboutLinkRow(
                                title = help.title,
                                iconRes = aboutHelpIcon(help.topic),
                                onClick = { listener.onOpenAsset(help.title, help.asset) },
                            )
                            if (index < state.helpTopics.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                    if (state.utilities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        smbsync2SettingsGroupCard(title = state.utilitiesTitle) {
                            for ((index, utility) in state.utilities.withIndex()) {
                                aboutLinkRow(
                                    title = utility.label,
                                    iconRes = aboutUtilityIcon(utility.utility),
                                    onClick = { listener.onUtility(utility.utility) },
                                )
                                if (index < state.utilities.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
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

@Composable
private fun aboutLinkRow(
    title: String,
    iconRes: Int,
    onClick: () -> Unit,
) {
    smbsync2ListItem(
        headline = title,
        onClick = onClick,
        headlineMaxLines = Int.MAX_VALUE,
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ms_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

private fun aboutDocumentIcon(document: AboutDocument): Int =
    when (document) {
        AboutDocument.FUNCTIONS,
        AboutDocument.PRIVACY,
        AboutDocument.CHANGE_LOG,
        AboutDocument.OSS_NOTICES,
        -> {
            R.drawable.ms_file_open
        }
    }

private fun aboutHelpIcon(topic: AboutHelpTopic): Int =
    when (topic) {
        AboutHelpTopic.TASK,
        AboutHelpTopic.EDIT_TASK_LIST,
        AboutHelpTopic.SCHEDULE,
        AboutHelpTopic.CONFLICT_POLICY,
        AboutHelpTopic.FOLDER_INTERNAL,
        AboutHelpTopic.FOLDER_SDCARD,
        AboutHelpTopic.FOLDER_USB,
        AboutHelpTopic.FOLDER_SMB,
        AboutHelpTopic.FOLDER_ZIP,
        -> {
            R.drawable.ms_help
        }
    }

private fun aboutUtilityIcon(utility: AboutUtility): Int =
    when (utility) {
        AboutUtility.BATTERY_OPTIMIZATION -> {
            R.drawable.ms_settings
        }

        AboutUtility.SYSTEM_INFO -> {
            R.drawable.ms_info
        }

        AboutUtility.DB_MAINTENANCE -> {
            R.drawable.ms_delete
        }

        AboutUtility.USB_UUID_LIST -> {
            R.drawable.ms_usb
        }

        AboutUtility.SELECT_STORAGE -> {
            R.drawable.ms_sd_card
        }
    }
