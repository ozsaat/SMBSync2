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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorUiState
import com.sentaroh.smbsync2.ui.editor.SyncTaskEditorViewModel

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
        titleBackgroundColor: Int,
        titleTextColor: Int,
        errorColor: Int,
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
                    titleBackgroundColor = Color(titleBackgroundColor),
                    titleTextColor = Color(titleTextColor),
                    errorColor = Color(errorColor),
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
    titleBackgroundColor: Color,
    titleTextColor: Color,
    errorColor: Color,
    listener: SyncTaskEditorListener,
) {
    val form = state.form
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp, end = 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = titleTextColor,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    IconButton(onClick = { listener.onHelpClick() }) {
                        Icon(
                            painter = painterResource(R.drawable.ms_help),
                            contentDescription = labels.help,
                            tint = titleTextColor,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                if (state.titleSub.isNotEmpty()) {
                    Text(
                        text = state.titleSub,
                        style = MaterialTheme.typography.titleMedium,
                        color = titleTextColor,
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp),
                    )
                }
            }
            Surface(
                color = titleBackgroundColor,
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp),
            ) {}
            if (state.message.isNotEmpty()) {
                Text(
                    text = state.message,
                    color = errorColor,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, end = 12.dp),
                )
            }
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 10.dp, top = 4.dp, end = 10.dp, bottom = 8.dp),
            ) {
                editorForm(
                    state = state,
                    form = form,
                    labels = labels,
                    onFormChanged = { listener.onFormChanged(it) },
                    listener = listener,
                )
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(
                    onClick = { listener.onCancelClick() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = labels.cancel)
                }
                Button(
                    onClick = { listener.onOkClick() },
                    enabled = state.okEnabled,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = labels.ok)
                }
            }
        }
    }
}

@Composable
private fun editorForm(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    checkRow(labels.testMode, form.testMode) { onFormChanged(form.copy(testMode = it)) }
    checkRow(labels.active, form.auto, enabled = state.autoEnabled) { onFormChanged(form.copy(auto = it)) }
    if (state.taskNameVisible) {
        OutlinedTextField(
            value = form.taskName,
            onValueChange = { onFormChanged(form.copy(taskName = it)) },
            enabled = state.taskNameEnabled,
            label = { Text(text = labels.taskNameHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
    }
    Text(
        text = labels.syncTypeLabel,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 4.dp),
    )
    dropdownField(
        options = state.syncTypeOptions,
        selectedIndex = form.syncTypeIndex,
        onSelect = { onFormChanged(form.copy(syncTypeIndex = it)) },
    )
    if (state.swapVisible) {
        OutlinedButton(
            onClick = { listener.onSwapClick() },
            enabled = state.swapEnabled,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            Text(text = labels.changeMasterTarget)
        }
    }
    Text(
        text = labels.masterLabel,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 6.dp),
    )
    folderRow(
        state.masterFolder.path,
        state.masterFolder.iconRes,
        onClick = { listener.onMasterFolderClick() },
    )
    Text(
        text = labels.targetLabel,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 6.dp),
    )
    folderRow(
        state.targetFolder.path,
        state.targetFolder.iconRes,
        onClick = { listener.onTargetFolderClick() },
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    filterSection(state, form, labels, onFormChanged, listener)

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    optionsSection(state, form, labels, onFormChanged, listener)
}

@Composable
private fun filterSection(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    Text(text = labels.filterTitle, style = MaterialTheme.typography.titleMedium)
    if (state.showFileFilterSection) {
        checkRow(labels.fileTypeSpecific, form.fileTypeSpecific) {
            val checked = it
            onFormChanged(form.copy(fileTypeSpecific = checked))
        }
        if (state.fileTypeDetailVisible) {
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(text = labels.fileNameFilterLabel, style = MaterialTheme.typography.bodyLarge)
                checkRow(labels.fileTypeAudio, form.fileTypeAudio) { onFormChanged(form.copy(fileTypeAudio = it)) }
                checkRow(labels.fileTypeImage, form.fileTypeImage) { onFormChanged(form.copy(fileTypeImage = it)) }
                checkRow(labels.fileTypeVideo, form.fileTypeVideo) { onFormChanged(form.copy(fileTypeVideo = it)) }
                OutlinedButton(
                    onClick = { listener.onEditFileFilter() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    Text(text = state.fileFilterInfo, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = labels.fileSizeFilterLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 4.dp),
                )
                dropdownField(
                    options = labels.fileSizeTypeOptions,
                    selectedIndex = form.fileSizeTypeIndex,
                    onSelect = { onFormChanged(form.copy(fileSizeTypeIndex = it)) },
                )
                if (state.fileSizeValueVisible) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                            modifier = Modifier.weight(1f),
                        )
                        dropdownField(
                            options = labels.fileSizeUnitOptions,
                            selectedIndex = form.fileSizeUnitIndex,
                            onSelect = { onFormChanged(form.copy(fileSizeUnitIndex = it)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = labels.fileDateFilterLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 4.dp),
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
                        modifier = Modifier.width(140.dp).padding(vertical = 2.dp),
                    )
                }
            }
        }
    }
    checkRow(labels.subDirectorySpecific, form.dirFilterSpecific) {
        onFormChanged(form.copy(dirFilterSpecific = it))
    }
    if (state.dirFilterDetailVisible) {
        Column(modifier = Modifier.padding(start = 16.dp)) {
            Text(text = labels.directoryNameFilterLabel, style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(
                onClick = { listener.onEditDirFilter() },
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            ) {
                Text(text = state.dirFilterInfo, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun optionsSection(
    state: SyncTaskEditorUiState,
    form: SyncTaskEditorFormState,
    labels: SyncTaskEditorLabels,
    onFormChanged: (SyncTaskEditorFormState) -> Unit,
    listener: SyncTaskEditorListener,
) {
    Text(text = labels.optionsTitle, style = MaterialTheme.typography.titleMedium)
    checkRow(labels.syncWhenCharging, form.syncWhenCharging) { onFormChanged(form.copy(syncWhenCharging = it)) }
    checkRow(labels.masterRootDirFile, form.processRootDirFile) {
        onFormChanged(form.copy(processRootDirFile = it))
    }
    checkRow(labels.confirmRequired, form.confirmOverride) { onFormChanged(form.copy(confirmOverride = it)) }
    if (state.wifiConditionVisible) {
        Text(
            text = labels.wifiConditionTitle,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(text = labels.wifiSpinnerTitle, style = MaterialTheme.typography.bodyMedium)
        dropdownField(
            options = labels.wifiOptions,
            selectedIndex = form.wifiOptionIndex,
            onSelect = { onFormChanged(form.copy(wifiOptionIndex = it)) },
        )
        if (state.wifiAddressRowVisible) {
            Text(text = labels.wifiAddressListLabel, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(
                onClick = { listener.onEditWifiAddressList() },
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            ) {
                Text(text = state.wifiAddressInfo, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
    checkRow(labels.showSpecialOption, form.showSpecialOption) {
        onFormChanged(form.copy(showSpecialOption = it))
    }
    if (state.showSpecialOptionDetail) {
        Column(modifier = Modifier.padding(start = 14.dp)) {
            checkRow(labels.syncSubDir, form.syncSubDir, enabled = state.syncSubDirEnabled) {
                onFormChanged(form.copy(syncSubDir = it))
            }
            checkRow(labels.syncEmptyDir, form.syncEmptyDir) { onFormChanged(form.copy(syncEmptyDir = it)) }
            checkRow(labels.syncHiddenDir, form.syncHiddenDir) { onFormChanged(form.copy(syncHiddenDir = it)) }
            checkRow(labels.syncHiddenFile, form.syncHiddenFile) { onFormChanged(form.copy(syncHiddenFile = it)) }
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
                Text(
                    text = labels.networkAdvOptions,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    checkRow(labels.retryIfError, form.retryIfError) { onFormChanged(form.copy(retryIfError = it)) }
                    checkRow(labels.useSmallIo, form.useSmallIo) { onFormChanged(form.copy(useSmallIo = it)) }
                    checkRow(labels.doNotUseRename, form.doNotUseRenameWhenSmbFileWrite) {
                        onFormChanged(form.copy(doNotUseRenameWhenSmbFileWrite = it))
                    }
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
                Column(modifier = Modifier.padding(start = 10.dp)) {
                    checkRow(
                        labels.diffFileSizeGtTarget,
                        form.diffFileSizeGtTarget,
                        enabled = state.diffFileSizeGtTargetEnabled,
                    ) {
                        onFormChanged(form.copy(diffFileSizeGtTarget = it))
                    }
                }
            }
            if (state.showDiffUseLastModTime) {
                checkRow(labels.diffUseLastModTime, form.diffUseLastModTime) {
                    onFormChanged(form.copy(diffUseLastModTime = it))
                }
            }
            if (state.showDiffTimeDependent) {
                Column(modifier = Modifier.padding(start = 10.dp)) {
                    Text(text = labels.allowanceLastModTime, style = MaterialTheme.typography.bodyMedium)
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
                        Text(text = labels.offsetOfDst, style = MaterialTheme.typography.bodyMedium)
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labels.maxFileNameLength,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = form.maxFileNameLengthText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }.take(3)
                            onFormChanged(form.copy(maxFileNameLengthText = digits))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                    )
                }
            }
            if (state.showConflictPolicy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labels.conflictPolicy,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { listener.onConflictPolicyHelpClick() }) {
                        Icon(
                            painter = painterResource(R.drawable.ms_help),
                            contentDescription = labels.help,
                            modifier = Modifier.size(28.dp),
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
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ).padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color =
                if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.padding(start = 4.dp),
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
    Box(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        OutlinedButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = options.getOrElse(selectedIndex) { "" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
private fun folderRow(
    path: String,
    iconRes: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(30.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = path,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = 6.dp),
        )
    }
}
