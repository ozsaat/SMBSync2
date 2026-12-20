@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2BannerTone
import com.sentaroh.android.SMBSync2.compose.components.Smbsync2StatusTone
import com.sentaroh.android.SMBSync2.compose.components.primaryActionButton
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.smbsync2MessageBanner
import com.sentaroh.android.SMBSync2.compose.components.statusPill
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorUiState
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorViewModel
import com.sentaroh.smbsync2.ui.motion.Smbsync2Motion

interface SyncTaskEditorListener {
    fun onFormChanged(form: SyncTaskEditorFormState)

    fun onMasterFolderClick()

    fun onTargetFolderClick()

    fun onSwapClick()

    fun onEditWifiAddressList()

    fun onEditFileFilter()

    fun onEditDirFilter()

    fun onConflictPolicyHelpClick()

    fun onHelpClick()

    fun onOkClick()

    fun onCancelClick()

    fun onFolderEditorFormChanged(form: SyncFolderEditorFormState)

    fun onFolderEditorSearchHost()

    fun onFolderEditorSelectShare()

    fun onFolderEditorListRemoteDirectory()

    fun onFolderEditorListLocalDirectory(folderType: String)

    fun onFolderEditorSelectSdcard()

    fun onFolderEditorSelectUsb()

    fun onFolderEditorSelectZipFile()

    fun onFolderEditorHelp(folderType: String)

    fun onFolderEditorWarning(warning: String)

    fun onFolderEditorOk()

    fun onFolderEditorCancel()
}

object SyncTaskEditorHost {
    @JvmStatic
    fun createView(
        activity: Activity,
        screenThemeValue: String,
        dynamicColor: Boolean,
        labels: SyncTaskEditorLabels,
        folderLabels: SyncFolderEditorLabels,
        viewModel: SyncTaskEditorViewModel,
        listener: SyncTaskEditorListener,
    ): ComposeView {
        val composeView = ComposeView(activity)
        composeView.setContent {
            val state by viewModel.uiState.collectAsState()
            val folderState by viewModel.folderEditorState.collectAsState()
            smbsync2ComposeTheme(
                usedTheme =
                    when (screenThemeValue) {
                        Constants.SMBSYNC2_SCREEN_THEME_LIGHT -> 1
                        Constants.SMBSYNC2_SCREEN_THEME_BLACK -> 2
                        else -> 0
                    },
                dynamicColor = dynamicColor,
            ) {
                syncTaskEditorScreen(
                    state = state,
                    labels = labels,
                    listener = listener,
                )
                folderState?.let { folderUiState ->
                    syncFolderEditorSheet(
                        state = folderUiState,
                        labels = folderLabels,
                        listener = listener,
                    )
                }
            }
        }
        return composeView
    }
}

@Composable
fun syncTaskEditorScreen(
    state: SyncTaskEditorUiState,
    labels: SyncTaskEditorLabels,
    listener: SyncTaskEditorListener,
) {
    val form = state.form
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.advancedError) {
        if (state.advancedError) advancedExpanded = true
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Smbsync2Spacing.screenGutter,
                            top = Smbsync2Spacing.sm,
                            end = Smbsync2Spacing.sm,
                            bottom = Smbsync2Spacing.sm,
                        ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.titleSub.isNotEmpty()) {
                            Text(
                                text = state.titleSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { listener.onHelpClick() }) {
                        Icon(
                            painter = painterResource(R.drawable.ms_help),
                            contentDescription = labels.help,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
            if (state.message.isNotEmpty()) {
                validationSummary(state.message)
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = Smbsync2Spacing.screenGutter,
                            top = Smbsync2Spacing.xs,
                            end = Smbsync2Spacing.screenGutter,
                            bottom = Smbsync2Spacing.lg,
                        ),
                verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.cardGap),
            ) {
                basicsCard(
                    state = state,
                    form = form,
                    labels = labels,
                    onFormChanged = { listener.onFormChanged(it) },
                )
                foldersCard(
                    state = state,
                    labels = labels,
                    listener = listener,
                )
                syncOptionsCard(
                    state = state,
                    form = form,
                    labels = labels,
                    onFormChanged = { listener.onFormChanged(it) },
                    listener = listener,
                )
                advancedCard(
                    state = state,
                    form = form,
                    labels = labels,
                    expanded = advancedExpanded,
                    onToggle = { advancedExpanded = !advancedExpanded },
                    onFormChanged = { listener.onFormChanged(it) },
                    listener = listener,
                )
            }
            editorActionBar(
                okEnabled = state.okEnabled,
                labels = labels,
                listener = listener,
            )
        }
    }
}

@Composable
private fun validationSummary(message: String) {
    smbsync2MessageBanner(
        message = message,
        tone = Smbsync2BannerTone.ERROR,
        modifier =
            Modifier.padding(
                start = Smbsync2Spacing.screenGutter,
                end = Smbsync2Spacing.screenGutter,
                bottom = Smbsync2Spacing.sm,
            ),
    )
}

@Composable
private fun editorActionBar(
    okEnabled: Boolean,
    labels: SyncTaskEditorLabels,
    listener: SyncTaskEditorListener,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Smbsync2Spacing.screenGutter, vertical = Smbsync2Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.md),
            ) {
                OutlinedButton(
                    onClick = { listener.onCancelClick() },
                    modifier = Modifier.weight(1f).heightIn(min = Smbsync2Spacing.touchTarget),
                    shape = MaterialTheme.shapes.small,
                    contentPadding =
                        PaddingValues(
                            horizontal = Smbsync2Spacing.lg,
                            vertical = Smbsync2Spacing.sm,
                        ),
                ) {
                    Text(
                        text = labels.cancel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                primaryActionButton(
                    text = labels.ok,
                    onClick = { listener.onOkClick() },
                    enabled = okEnabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun basicsCard(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.sectionBasics)
            if (state.taskNameVisible) {
                OutlinedTextField(
                    value = form.taskName,
                    onValueChange = { onFormChanged(form.copy(taskName = it)) },
                    enabled = state.taskNameEnabled,
                    label = { Text(text = labels.taskNameHint) },
                    singleLine = true,
                    isError = state.taskNameError.isNotEmpty(),
                    supportingText =
                        if (state.taskNameError.isNotEmpty()) {
                            {
                                Text(
                                    text = state.taskNameError,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = labels.syncTypeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            dropdownField(
                options = state.syncTypeOptions,
                selectedIndex = form.syncTypeIndex,
                onSelect = { onFormChanged(form.copy(syncTypeIndex = it)) },
            )
            checkRow(labels.active, form.auto, enabled = state.autoEnabled) {
                onFormChanged(form.copy(auto = it))
            }
            checkRow(labels.testMode, form.testMode) {
                onFormChanged(form.copy(testMode = it))
            }
        }
    }
}

@Composable
private fun foldersCard(
    state: SyncTaskEditorUiState,
    labels: SyncTaskEditorLabels,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.sectionFolders)
            folderCard(
                roleLabel = labels.masterLabel,
                path = state.masterFolder.path,
                iconRes = state.masterFolder.iconRes,
                disabled = state.masterFolder.disabled,
                errorDescription = state.foldersError,
                onClick = { listener.onMasterFolderClick() },
            )
            if (state.swapVisible) {
                OutlinedButton(
                    onClick = { listener.onSwapClick() },
                    enabled = state.swapEnabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = Smbsync2Spacing.lg, vertical = Smbsync2Spacing.sm),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_rotate_right),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = labels.changeMasterTarget,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = Smbsync2Spacing.sm),
                    )
                }
            }
            folderCard(
                roleLabel = labels.targetLabel,
                path = state.targetFolder.path,
                iconRes = state.targetFolder.iconRes,
                disabled = state.targetFolder.disabled,
                errorDescription = state.foldersError,
                onClick = { listener.onTargetFolderClick() },
            )
            inlineError(state.foldersError)
        }
    }
}

@Composable
private fun syncOptionsCard(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.optionsTitle)
            checkRow(labels.syncWhenCharging, form.syncWhenCharging) {
                onFormChanged(form.copy(syncWhenCharging = it))
            }
            checkRow(labels.masterRootDirFile, form.processRootDirFile) {
                onFormChanged(form.copy(processRootDirFile = it))
            }
            checkRow(labels.confirmRequired, form.confirmOverride) {
                onFormChanged(form.copy(confirmOverride = it))
            }
            if (state.wifiConditionVisible) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = labels.wifiConditionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = labels.wifiSpinnerTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                dropdownField(
                    options = labels.wifiOptions,
                    selectedIndex = form.wifiOptionIndex,
                    onSelect = { onFormChanged(form.copy(wifiOptionIndex = it)) },
                )
                if (state.wifiAddressRowVisible) {
                    Text(
                        text = labels.wifiAddressListLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { listener.onEditWifiAddressList() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
                        shape = MaterialTheme.shapes.small,
                        contentPadding =
                            PaddingValues(
                                horizontal = Smbsync2Spacing.lg,
                                vertical = Smbsync2Spacing.sm,
                            ),
                    ) {
                        Text(
                            text = state.wifiAddressInfo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inlineError(state.wifiError)
                    if (state.skipIfSsidVisible) {
                        checkRow(labels.skipIfSsidInvalid, form.skipIfSsidInvalid) {
                            onFormChanged(form.copy(skipIfSsidInvalid = it))
                        }
                    }
                }
                if (state.allowGlobalIpVisible) {
                    checkRow(labels.allowGlobalIpAddress, form.allowGlobalIpAddress) {
                        onFormChanged(form.copy(allowGlobalIpAddress = it))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            filterSection(
                state = state,
                form = form,
                labels = labels,
                onFormChanged = onFormChanged,
                listener = listener,
            )
        }
    }
}

@Composable
private fun filterSection(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
        Text(
            text = labels.filterTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.showFileFilterSection) {
            checkRow(labels.fileTypeSpecific, form.fileTypeSpecific) {
                val checked = it
                onFormChanged(form.copy(fileTypeSpecific = checked))
            }
            if (state.fileTypeDetailVisible) {
                Column(
                    modifier = Modifier.padding(start = Smbsync2Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
                ) {
                    Text(
                        text = labels.fileNameFilterLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    checkRow(labels.fileTypeAudio, form.fileTypeAudio) {
                        onFormChanged(form.copy(fileTypeAudio = it))
                    }
                    checkRow(labels.fileTypeImage, form.fileTypeImage) {
                        onFormChanged(form.copy(fileTypeImage = it))
                    }
                    checkRow(labels.fileTypeVideo, form.fileTypeVideo) {
                        onFormChanged(form.copy(fileTypeVideo = it))
                    }
                    OutlinedButton(
                        onClick = { listener.onEditFileFilter() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
                        shape = MaterialTheme.shapes.small,
                        contentPadding =
                            PaddingValues(
                                horizontal = Smbsync2Spacing.lg,
                                vertical = Smbsync2Spacing.sm,
                            ),
                    ) {
                        Text(
                            text = state.fileFilterInfo,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inlineError(state.fileFilterError)
                    Text(
                        text = labels.fileSizeFilterLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dropdownField(
                        options = labels.fileSizeTypeOptions,
                        selectedIndex = form.fileSizeTypeIndex,
                        onSelect = { onFormChanged(form.copy(fileSizeTypeIndex = it)) },
                    )
                    if (state.fileSizeValueVisible) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
                        ) {
                            OutlinedTextField(
                                value = form.fileSizeValue,
                                onValueChange = { value ->
                                    val digits = value.filter { it.isDigit() }.take(5)
                                    onFormChanged(form.copy(fileSizeValue = digits))
                                },
                                label = { Text(text = labels.fileSizeSizeHint) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = state.fileSizeError.isNotEmpty(),
                                supportingText =
                                    if (state.fileSizeError.isNotEmpty()) {
                                        {
                                            Text(
                                                text = state.fileSizeError,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                modifier = Modifier.weight(1f),
                            )
                            dropdownField(
                                options = labels.fileSizeUnitOptions,
                                selectedIndex = form.fileSizeUnitIndex,
                                onSelect = { onFormChanged(form.copy(fileSizeUnitIndex = it)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        inlineError(state.fileSizeError)
                    }
                    Text(
                        text = labels.fileDateFilterLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dropdownField(
                        options = labels.fileDateTypeOptions,
                        selectedIndex = form.fileDateTypeIndex,
                        onSelect = { onFormChanged(form.copy(fileDateTypeIndex = it)) },
                    )
                    if (state.fileDateValueVisible) {
                        OutlinedTextField(
                            value = form.fileDateValue,
                            onValueChange = { value ->
                                val digits = value.filter { it.isDigit() }.take(3)
                                onFormChanged(form.copy(fileDateValue = digits))
                            },
                            label = { Text(text = labels.fileDateHint) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = state.fileDateError.isNotEmpty(),
                            supportingText =
                                if (state.fileDateError.isNotEmpty()) {
                                    {
                                        Text(
                                            text = state.fileDateError,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                } else {
                                    null
                                },
                            modifier = Modifier.width(180.dp),
                        )
                    } else {
                        inlineError(state.fileDateError)
                    }
                }
            }
        }
        checkRow(labels.subDirectorySpecific, form.dirFilterSpecific) {
            onFormChanged(form.copy(dirFilterSpecific = it))
        }
        if (state.dirFilterDetailVisible) {
            Column(
                modifier = Modifier.padding(start = Smbsync2Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
            ) {
                Text(
                    text = labels.directoryNameFilterLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { listener.onEditDirFilter() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
                    shape = MaterialTheme.shapes.small,
                    contentPadding =
                        PaddingValues(
                            horizontal = Smbsync2Spacing.lg,
                            vertical = Smbsync2Spacing.sm,
                        ),
                ) {
                    Text(
                        text = state.dirFilterInfo,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inlineError(state.dirFilterError)
            }
        } else {
            inlineError(state.dirFilterError)
        }
    }
}

@Composable
private fun advancedCard(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    expanded: Boolean,
    onToggle: () -> Unit,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    val motionEnabled = rememberSmbsync2MotionEnabled()
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(
                title = labels.sectionAdvanced,
                modifier =
                    Modifier
                        .heightIn(min = Smbsync2Spacing.touchTarget)
                        .toggleable(value = expanded, role = Role.Button, onValueChange = { onToggle() })
                        .semantics {
                            stateDescription =
                                if (expanded) labels.collapseAdvanced else labels.expandAdvanced
                        },
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
                    ) {
                        if (state.advancedError) {
                            Icon(
                                painter = painterResource(R.drawable.ms_error),
                                contentDescription =
                                    state.maxFileNameLengthError.takeIf { it.isNotEmpty() },
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Icon(
                            painter =
                                painterResource(
                                    if (expanded) R.drawable.ms_expand_less else R.drawable.ms_expand_more,
                                ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
            AnimatedVisibility(
                visible = expanded,
                enter =
                    if (motionEnabled) {
                        fadeIn(tween(Smbsync2Motion.SELECTION_MS)) +
                            expandVertically(tween(Smbsync2Motion.EXPAND_MS))
                    } else {
                        EnterTransition.None
                    },
                exit =
                    if (motionEnabled) {
                        fadeOut(tween(Smbsync2Motion.SELECTION_MS)) +
                            shrinkVertically(tween(Smbsync2Motion.EXPAND_MS))
                    } else {
                        ExitTransition.None
                    },
            ) {
                advancedOptions(
                    state = state,
                    form = form,
                    labels = labels,
                    onFormChanged = onFormChanged,
                    listener = listener,
                )
            }
        }
    }
}

@Composable
private fun advancedOptions(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs)) {
        checkRow(labels.syncSubDir, form.syncSubDir, enabled = state.syncSubDirEnabled) {
            onFormChanged(form.copy(syncSubDir = it))
        }
        checkRow(labels.syncEmptyDir, form.syncEmptyDir) {
            onFormChanged(form.copy(syncEmptyDir = it))
        }
        checkRow(labels.syncHiddenDir, form.syncHiddenDir) {
            onFormChanged(form.copy(syncHiddenDir = it))
        }
        checkRow(labels.syncHiddenFile, form.syncHiddenFile) {
            onFormChanged(form.copy(syncHiddenFile = it))
        }
        if (state.showProcessOverride) {
            checkRow(labels.processOverride, form.processOverride) {
                onFormChanged(form.copy(processOverride = it))
            }
        }
        if (state.showUseExtendedFilter1) {
            checkRow(labels.useExtendedFilter1, form.useExtendedFilter1) {
                onFormChanged(form.copy(useExtendedFilter1 = it))
            }
        }
        checkRow(labels.useDirectoryFilterV2, form.useDirectoryFilterV2) {
            onFormChanged(form.copy(useDirectoryFilterV2 = it))
        }
        if (state.showDeleteFirst) {
            checkRow(labels.deleteFirstWhenMirror, form.deleteFirst) {
                onFormChanged(form.copy(deleteFirst = it))
            }
        }
        if (state.showEnsureTargetExactMirror) {
            checkRow(labels.ensureTargetExactMirror, form.ensureTargetExactMirror) {
                onFormChanged(form.copy(ensureTargetExactMirror = it))
            }
        }
        if (state.advancedNetworkVisible) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = labels.networkAdvOptions,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            checkRow(labels.retryIfError, form.retryIfError) {
                onFormChanged(form.copy(retryIfError = it))
            }
            checkRow(labels.useSmallIo, form.useSmallIo) {
                onFormChanged(form.copy(useSmallIo = it))
            }
            checkRow(labels.doNotUseRename, form.doNotUseRenameWhenSmbFileWrite) {
                onFormChanged(form.copy(doNotUseRenameWhenSmbFileWrite = it))
            }
        }
        if (state.showDoNotReset) {
            checkRow(labels.doNotResetFileLastMod, form.doNotResetFileLastMod) {
                onFormChanged(form.copy(doNotResetFileLastMod = it))
            }
        }
        if (state.showUseSmbsyncLastMod) {
            checkRow(labels.useSmbsyncLastMod, form.useSmbsyncLastMod) {
                onFormChanged(form.copy(useSmbsyncLastMod = it))
            }
        }
        if (state.showDiffUseFileSize) {
            checkRow(labels.diffUseFileSize, form.diffUseFileSize) {
                onFormChanged(form.copy(diffUseFileSize = it))
            }
            checkRow(
                labels.diffFileSizeGtTarget,
                form.diffFileSizeGtTarget,
                enabled = state.diffFileSizeGtTargetEnabled,
            ) {
                onFormChanged(form.copy(diffFileSizeGtTarget = it))
            }
        }
        if (state.showDiffUseLastModTime) {
            checkRow(labels.diffUseLastModTime, form.diffUseLastModTime) {
                onFormChanged(form.copy(diffUseLastModTime = it))
            }
        }
        if (state.showDiffTimeDependent) {
            Column(
                modifier = Modifier.padding(start = Smbsync2Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
            ) {
                Text(
                    text = labels.allowanceLastModTime,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                dropdownField(
                    options = SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST.map { it.toString() },
                    selectedIndex = form.diffTimeIndex,
                    onSelect = { onFormChanged(form.copy(diffTimeIndex = it)) },
                )
                if (state.showNeverOverwrite) {
                    checkRow(labels.neverOverwriteTargetNewer, form.neverOverwriteTargetNewer) {
                        onFormChanged(form.copy(neverOverwriteTargetNewer = it))
                    }
                }
                if (state.showIgnoreDstDifference) {
                    checkRow(labels.ignoreDstDifference, form.ignoreDstDifference) {
                        onFormChanged(form.copy(ignoreDstDifference = it))
                    }
                }
                if (state.showOffsetDst) {
                    Text(
                        text = labels.offsetOfDst,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dropdownField(
                        options = SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST.map { it.toString() },
                        selectedIndex = form.dstOffsetIndex,
                        onSelect = { onFormChanged(form.copy(dstOffsetIndex = it)) },
                    )
                }
            }
        }
        if (state.showIgnoreUnusable) {
            checkRow(labels.ignoreUnusableCharacters, form.ignoreUnusableCharacters) {
                onFormChanged(form.copy(ignoreUnusableCharacters = it))
            }
        }
        if (state.showIgnore0Byte) {
            checkRow(labels.ignore0ByteFile, form.ignore0ByteFile) {
                onFormChanged(form.copy(ignore0ByteFile = it))
            }
        }
        if (state.showMaxFileNameLength) {
            Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs)) {
                Text(
                    text = labels.maxFileNameLength,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = form.maxFileNameLengthText,
                    onValueChange = { value ->
                        val digits = value.filter { it.isDigit() }.take(3)
                        onFormChanged(form.copy(maxFileNameLengthText = digits))
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.maxFileNameLengthError.isNotEmpty(),
                    modifier = Modifier.width(140.dp),
                )
                inlineError(state.maxFileNameLengthError)
            }
        }
        if (state.showConflictPolicy) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = labels.conflictPolicy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { listener.onConflictPolicyHelpClick() }) {
                    Icon(
                        painter = painterResource(R.drawable.ms_help),
                        contentDescription = labels.help,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            dropdownField(
                options = labels.conflictPolicyOptions,
                selectedIndex = form.conflictPolicyIndex,
                onSelect = { onFormChanged(form.copy(conflictPolicyIndex = it)) },
            )
        }
        if (state.showRemoveMasterDirIfEmpty) {
            checkRow(labels.removeMasterDirIfEmpty, form.removeMasterDirIfEmpty) {
                onFormChanged(form.copy(removeMasterDirIfEmpty = it))
            }
        }
    }
}

@Composable
private fun inlineError(message: String) {
    if (message.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = Smbsync2Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ms_error),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f).padding(start = Smbsync2Spacing.xs),
        )
    }
}

@Composable
private fun checkRow(
    text: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = Smbsync2Spacing.touchTarget)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ).padding(vertical = Smbsync2Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.padding(start = Smbsync2Spacing.xs),
        )
    }
}

@Composable
private fun dropdownField(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth().padding(vertical = Smbsync2Spacing.xs)) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.small,
            contentPadding =
                PaddingValues(
                    horizontal = Smbsync2Spacing.md,
                    vertical = Smbsync2Spacing.sm,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = options.getOrElse(selectedIndex) { "" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(text = option) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun folderCard(
    roleLabel: String,
    path: String,
    iconRes: Int,
    disabled: Boolean,
    errorDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    if (disabled && errorDescription.isNotEmpty()) {
                        stateDescription = errorDescription
                    }
                },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Smbsync2Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint =
                    if (disabled) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
            )
            Column(modifier = Modifier.weight(1f).padding(start = Smbsync2Spacing.md)) {
                statusPill(label = roleLabel, tone = Smbsync2StatusTone.NEUTRAL)
                Text(
                    text = path,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        if (disabled) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Smbsync2Spacing.xs),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ms_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
