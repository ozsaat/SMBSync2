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
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR
THE USE OR OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorUiState
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorUiStateMapper
import com.sentaroh.smbsync2.ui.editor.SyncFolderSanitizeResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun syncFolderEditorSheet(
    state: SyncFolderEditorUiState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { listener.onFolderEditorCancel() },
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn),
    ) {
        syncFolderEditorContent(state, labels, listener)
    }
}

@Composable
private fun syncFolderEditorContent(
    state: SyncFolderEditorUiState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    val form = state.form
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { listener.onFolderEditorHelp(form.folderType) }) {
                Icon(
                    painter = painterResource(R.drawable.ms_help),
                    contentDescription = labels.help,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        if (state.message.isNotEmpty()) {
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        Text(
            text = labels.folderTypeLabel,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
        folderDropdown(
            options = state.folderTypeOptions,
            selectedIndex = state.folderTypeIndex,
            onSelect = { index ->
                if (index in state.folderTypeCodes.indices) {
                    listener.onFolderEditorFormChanged(form.copy(folderType = state.folderTypeCodes[index]))
                }
            },
        )
        if (state.showSmb) {
            smbSection(state, form, labels, listener)
        }
        if (state.showInternal) {
            localDirectorySection(
                state = state,
                form = form,
                labels = labels,
                listener = listener,
                field = "INT",
                value = form.internalDirectory,
                onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withInternalDirectory(form, it)) },
                listEnabled = true,
            )
        }
        if (state.showSdcard) {
            localDirectorySection(
                state = state,
                form = form,
                labels = labels,
                listener = listener,
                field = "SDC",
                value = form.sdcardDirectory,
                onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withSdcardDirectory(form, it)) },
                listEnabled = state.sdcardListDirEnabled,
            )
            if (state.showSdcardSelect) {
                OutlinedButton(
                    onClick = { listener.onFolderEditorSelectSdcard() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Text(text = labels.selectSdcardButton)
                }
            }
        }
        if (state.showUsb) {
            localDirectorySection(
                state = state,
                form = form,
                labels = labels,
                listener = listener,
                field = "USB",
                value = form.usbDirectory,
                onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withUsbDirectory(form, it)) },
                listEnabled = state.usbListDirEnabled,
            )
            if (state.showUsbSelect) {
                OutlinedButton(
                    onClick = { listener.onFolderEditorSelectUsb() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    Text(text = labels.selectUsbButton)
                }
            }
        }
        if (state.showZip) {
            zipSection(state, form, labels, listener)
        }
        if (state.showArchiveOptions) {
            archiveSection(state, form, labels, listener)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { listener.onFolderEditorCancel() },
                modifier = Modifier.weight(1f),
            ) {
                Text(text = labels.cancel)
            }
            Button(
                onClick = { listener.onFolderEditorOk() },
                enabled = state.okEnabled,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = labels.save)
            }
        }
    }
}

@Composable
private fun smbSection(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    OutlinedButton(
        onClick = { listener.onFolderEditorSearchHost() },
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
    ) {
        Text(text = labels.smbSearchServer)
    }
    folderTextField(
        value = form.smbServer,
        onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbServer = it)) },
        label = labels.smbServerHint,
    )
    Text(
        text = labels.smbProtocolLabel,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 4.dp),
    )
    folderDropdown(
        options = labels.smbProtocolOptions,
        selectedIndex = form.smbProtocolIndex,
        onSelect = { listener.onFolderEditorFormChanged(form.copy(smbProtocolIndex = it)) },
    )
    folderCheckRow(
        text = labels.smbIpcSigning,
        checked = form.smbIpcSigning,
        enabled = state.smbIpcEnabled,
    ) { listener.onFolderEditorFormChanged(form.copy(smbIpcSigning = it)) }
    folderCheckRow(
        text = labels.smbUseSmb2,
        checked = form.smbUseSmb2,
        enabled = state.smbUseSmb2Enabled,
    ) { listener.onFolderEditorFormChanged(form.copy(smbUseSmb2 = it)) }
    folderCheckRow(
        text = labels.smbUsePort,
        checked = form.smbUsePort,
    ) { listener.onFolderEditorFormChanged(form.copy(smbUsePort = it)) }
    folderTextField(
        value = form.smbPort,
        onValueChange = { value ->
            listener.onFolderEditorFormChanged(form.copy(smbPort = value.filter { it.isDigit() }.take(5)))
        },
        label = labels.smbPortHint,
        enabled = form.smbUsePort,
        keyboardType = KeyboardType.Number,
    )
    folderCheckRow(
        text = labels.smbUseUserPass,
        checked = form.smbUseUserPass,
    ) { listener.onFolderEditorFormChanged(form.copy(smbUseUserPass = it)) }
    folderTextField(
        value = form.smbUser,
        onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbUser = it)) },
        label = labels.smbUserHint,
        enabled = form.smbUseUserPass,
    )
    folderTextField(
        value = form.smbPassword,
        onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbPassword = it)) },
        label = labels.smbPassHint,
        enabled = form.smbUseUserPass,
        password = true,
    )
    OutlinedButton(
        onClick = { listener.onFolderEditorSelectShare() },
        enabled = state.smbShareEnabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Text(text = labels.smbShareList)
    }
    folderTextField(
        value = form.smbShare,
        onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbShare = it)) },
        label = labels.smbShareHint,
    )
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    keywordSection(
        value = form.smbDirectory,
        onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withSmbDirectory(form, it)) },
        label = labels.directoryHint,
        header = labels.keywordInsertDirLabel,
        buttons = directoryKeywordButtons(labels),
        sanitize = { SyncFolderEditorUiStateMapper.sanitizeDirectoryInput(it) },
        listener = listener,
    )
    if (state.showTakenDateTime) {
        folderCheckRow(
            text = labels.useTakenDateTimeKeyword,
            checked = form.useTakenDateTimeKeyword,
        ) { listener.onFolderEditorFormChanged(form.copy(useTakenDateTimeKeyword = it)) }
    }
    OutlinedButton(
        onClick = { listener.onFolderEditorListRemoteDirectory() },
        enabled = state.smbListDirEnabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Text(text = labels.dirListButton)
    }
}

@Composable
private fun localDirectorySection(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
    field: String,
    value: String,
    onValueChange: (String) -> Unit,
    listEnabled: Boolean,
) {
    if (field == "INT") {
        Text(
            text = labels.localMountPointLabel,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 6.dp),
        )
        val selected = state.mountPointOptions.indexOf(form.internalMountPoint).coerceAtLeast(0)
        folderDropdown(
            options = state.mountPointOptions,
            selectedIndex = selected,
            onSelect = { index ->
                val mp = state.mountPointOptions.getOrElse(index) { form.internalMountPoint }
                listener.onFolderEditorFormChanged(form.copy(internalMountPoint = mp))
            },
        )
    }
    OutlinedButton(
        onClick = { listener.onFolderEditorListLocalDirectory(field) },
        enabled = listEnabled,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
    ) {
        Text(text = labels.dirListButton)
    }
    keywordSection(
        value = value,
        onValueChange = onValueChange,
        label = labels.directoryHint,
        header = labels.keywordInsertDirLabel,
        buttons = directoryKeywordButtons(labels),
        sanitize = { SyncFolderEditorUiStateMapper.sanitizeDirectoryInput(it) },
        listener = listener,
    )
    if (state.showTakenDateTime) {
        folderCheckRow(
            text = labels.useTakenDateTimeKeyword,
            checked = form.useTakenDateTimeKeyword,
        ) { listener.onFolderEditorFormChanged(form.copy(useTakenDateTimeKeyword = it)) }
    }
}

@Composable
private fun zipSection(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    folderCheckRow(
        text = labels.zipUseSdcard,
        checked = form.zipUseSdcard,
    ) { listener.onFolderEditorFormChanged(form.copy(zipUseSdcard = it)) }
    if (state.showZipSelectSdcard) {
        OutlinedButton(
            onClick = { listener.onFolderEditorSelectSdcard() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            Text(text = labels.selectSdcardButton)
        }
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
    OutlinedButton(
        onClick = { listener.onFolderEditorSelectZipFile() },
        enabled = state.zipFileListEnabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Text(text = labels.zipFileListButton)
    }
    Text(
        text = form.zipDir.ifEmpty { "/" },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
    )
    keywordSection(
        value = form.zipFileName,
        onValueChange = { listener.onFolderEditorFormChanged(form.copy(zipFileName = it)) },
        label = labels.zipFileNameHint,
        header = labels.keywordInsertFileLabel,
        buttons = if (state.showZipKeywordView) directoryKeywordButtons(labels) else emptyList(),
        sanitize = { SyncFolderEditorUiStateMapper.sanitizeFileNameInput(it) },
        listener = listener,
    )
    Text(
        text = labels.zipCompLevelTitle,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 4.dp),
    )
    folderDropdown(
        options = labels.zipCompLevelOptions,
        selectedIndex = form.zipCompLevelIndex,
        onSelect = { listener.onFolderEditorFormChanged(form.copy(zipCompLevelIndex = it)) },
    )
    Text(
        text = labels.zipEncryptTitle,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 4.dp),
    )
    folderDropdown(
        options = labels.zipEncryptOptions,
        selectedIndex = form.zipEncMethodIndex,
        onSelect = { listener.onFolderEditorFormChanged(form.copy(zipEncMethodIndex = it)) },
    )
    if (state.showZipPasswordView) {
        folderTextField(
            value = form.zipPassword,
            onValueChange = { listener.onFolderEditorFormChanged(form.copy(zipPassword = it)) },
            label = labels.zipPasswordTitle,
            password = true,
        )
        folderTextField(
            value = form.zipConfirmPassword,
            onValueChange = { listener.onFolderEditorFormChanged(form.copy(zipConfirmPassword = it)) },
            label = labels.zipConfirmPasswordTitle,
            password = true,
        )
    }
}

@Composable
private fun archiveSection(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    Text(text = labels.archiveOptionTitle, style = MaterialTheme.typography.titleMedium)
    Text(
        text = labels.archiveFileType,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 4.dp),
    )
    Text(
        text = Constants.ARCHIVE_FILE_TYPE.joinToString(", "),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
    )
    folderCheckRow(
        text = labels.archiveConfirmExif,
        checked = form.archiveConfirmExif,
    ) { listener.onFolderEditorFormChanged(form.copy(archiveConfirmExif = it)) }
    Text(
        text = labels.archiveRetentionTitle,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 4.dp),
    )
    folderDropdown(
        options = labels.archiveRetentionOptions,
        selectedIndex = form.archiveRetentionIndex,
        onSelect = { listener.onFolderEditorFormChanged(form.copy(archiveRetentionIndex = it)) },
    )
    folderCheckRow(
        text = labels.archiveRenameRule,
        checked = form.archiveRename,
    ) { listener.onFolderEditorFormChanged(form.copy(archiveRename = it)) }
    if (state.showArchiveTemplate) {
        keywordSection(
            value = form.archiveFileNameTemplate,
            onValueChange = { listener.onFolderEditorFormChanged(form.copy(archiveFileNameTemplate = it)) },
            label = "",
            header = "",
            buttons =
                listOf(
                    labels.archiveBtnOriginalName to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_ORIGINAL_NAME,
                    labels.archiveBtnDate to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_DATE,
                    labels.archiveBtnTime to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_TIME,
                    labels.archiveBtnYyyymmdd to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_YYYYMMDD,
                    labels.archiveBtnHhmmss to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_HHMMSS,
                ),
            sanitize = { SyncFolderEditorUiStateMapper.sanitizeArchiveFileNameTemplateInput(it) },
            listener = listener,
        )
        Text(
            text = labels.archiveSeqTitle,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 4.dp),
        )
        folderDropdown(
            options = labels.archiveSuffixOptions,
            selectedIndex = form.archiveSuffixIndex,
            onSelect = { listener.onFolderEditorFormChanged(form.copy(archiveSuffixIndex = it)) },
        )
    }
    folderCheckRow(
        text = labels.archiveCreateDir,
        checked = form.archiveCreateDir,
    ) { listener.onFolderEditorFormChanged(form.copy(archiveCreateDir = it)) }
    if (state.showArchiveDirTemplate) {
        keywordSection(
            value = form.archiveDirTemplate,
            onValueChange = { listener.onFolderEditorFormChanged(form.copy(archiveDirTemplate = it)) },
            label = "",
            header = "",
            buttons =
                listOf(
                    labels.archiveBtnYear to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_YEAR,
                    labels.archiveBtnMonth to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_MONTH,
                    labels.archiveBtnDay to SyncTaskItem.PICTURE_ARCHIVE_RENAME_KEYWORD_DAY,
                ),
            sanitize = { SyncFolderEditorUiStateMapper.sanitizeArchiveDirNameTemplateInput(it) },
            listener = listener,
        )
    }
    Text(
        text = labels.archiveOutputImage,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 8.dp),
    )
    Text(
        text = state.archivePreview,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
    )
}

private fun directoryKeywordButtons(labels: SyncFolderEditorLabels): List<Pair<String, String>> =
    listOf(
        labels.keywordYear to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_YEAR,
        labels.keywordMonth to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_MONTH,
        labels.keywordDay to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_DAY,
        labels.keywordDayOfYear to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_DAY_OF_YEAR,
        labels.keywordWeekNumber to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_WEEK_NUMBER,
        labels.keywordWeekDay to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_WEEK_DAY,
        labels.keywordWeekDayLong to Constants.SMBSYNC2_REPLACEABLE_KEYWORD_WEEK_DAY_LONG,
    )

@Composable
private fun keywordSection(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    header: String,
    buttons: List<Pair<String, String>>,
    sanitize: (String) -> SyncFolderSanitizeResult,
    listener: SyncTaskEditorListener,
) {
    if (header.isNotEmpty()) {
        Text(
            text = header,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    var tfv by remember { mutableStateOf(TextFieldValue(value)) }
    LaunchedEffect(value) {
        if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length))
    }
    OutlinedTextField(
        value = tfv,
        onValueChange = { newValue ->
            val res = sanitize(newValue.text)
            val text = res.value
            tfv =
                if (text != newValue.text) {
                    TextFieldValue(text, TextRange(text.length))
                } else {
                    newValue
                }
            if (res.warning != null) listener.onFolderEditorWarning(res.warning)
            onValueChange(text)
        },
        label = if (label.isNotEmpty()) ({ Text(text = label) }) else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    )
    if (buttons.isNotEmpty()) {
        buttons.chunked(3).forEach { rowButtons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rowButtons.forEach { (buttonLabel, keyword) ->
                    OutlinedButton(
                        onClick = {
                            val start = tfv.selection.min
                            val end = tfv.selection.max
                            val newText = tfv.text.replaceRange(start, end, keyword)
                            tfv = TextFieldValue(newText, TextRange(start + keyword.length))
                            onValueChange(newText)
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                        )
                    }
                }
                repeat(3 - rowButtons.size) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun folderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
    )
}

@Composable
private fun folderCheckRow(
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
            style = MaterialTheme.typography.bodyMedium,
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
private fun folderDropdown(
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
