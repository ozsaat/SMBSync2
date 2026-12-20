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

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.android.SMBSync2.compose.components.primaryActionButton
import com.sentaroh.android.SMBSync2.compose.components.sectionHeader
import com.sentaroh.android.SMBSync2.compose.components.smbsync2Card
import com.sentaroh.android.SMBSync2.compose.components.smbsync2IconButton
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorFormState
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorLabels
import com.sentaroh.smbsync2.ui.editor.SyncFolderEditorMessageKind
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
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = Smbsync2Spacing.screenGutter,
                        end = Smbsync2Spacing.screenGutter,
                        top = Smbsync2Spacing.xs,
                        bottom = Smbsync2Spacing.lg,
                    ),
            verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.cardGap),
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
                    Text(
                        text = state.folderTypeOptions.getOrElse(state.folderTypeIndex) { "" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Smbsync2Spacing.xs),
                    )
                }
                smbsync2IconButton(
                    iconRes = R.drawable.ms_help,
                    contentDescription = labels.help,
                    onClick = { listener.onFolderEditorHelp(form.folderType) },
                )
            }
            if (state.message.isNotEmpty()) {
                messageBanner(state.message, state.messageKind)
            }
            folderTypeCard(state, form, labels, listener)
            if (state.showSmb) {
                smbCard(state, form, labels, listener)
            }
            if (state.showInternal) {
                localCard(
                    state = state,
                    form = form,
                    labels = labels,
                    listener = listener,
                    title = labels.folderTypeInternal,
                    field = "INT",
                    value = form.internalDirectory,
                    onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withInternalDirectory(form, it)) },
                    listEnabled = true,
                    selectLabel = null,
                    selectIconRes = R.drawable.ms_folder,
                    onSelect = null,
                )
            }
            if (state.showSdcard) {
                localCard(
                    state = state,
                    form = form,
                    labels = labels,
                    listener = listener,
                    title = labels.folderTypeSdcard,
                    field = "SDC",
                    value = form.sdcardDirectory,
                    onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withSdcardDirectory(form, it)) },
                    listEnabled = state.sdcardListDirEnabled,
                    selectLabel = labels.selectSdcardButton.takeIf { state.showSdcardSelect },
                    selectIconRes = R.drawable.ms_sd_card,
                    onSelect = if (state.showSdcardSelect) ({ listener.onFolderEditorSelectSdcard() }) else null,
                )
            }
            if (state.showUsb) {
                localCard(
                    state = state,
                    form = form,
                    labels = labels,
                    listener = listener,
                    title = labels.folderTypeUsb,
                    field = "USB",
                    value = form.usbDirectory,
                    onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withUsbDirectory(form, it)) },
                    listEnabled = state.usbListDirEnabled,
                    selectLabel = labels.selectUsbButton.takeIf { state.showUsbSelect },
                    selectIconRes = R.drawable.ms_usb,
                    onSelect = if (state.showUsbSelect) ({ listener.onFolderEditorSelectUsb() }) else null,
                )
            }
            if (state.showZip) {
                zipCard(state, form, labels, listener)
            }
            if (state.showArchiveOptions) {
                archiveCard(state, form, labels, listener)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Smbsync2Spacing.screenGutter, vertical = Smbsync2Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
        ) {
            OutlinedButton(
                onClick = { listener.onFolderEditorCancel() },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = Smbsync2Spacing.lg, vertical = Smbsync2Spacing.sm),
                modifier = Modifier.weight(1f).heightIn(min = Smbsync2Spacing.touchTarget),
            ) {
                Text(text = labels.cancel, style = MaterialTheme.typography.labelLarge)
            }
            primaryActionButton(
                text = labels.save,
                onClick = { listener.onFolderEditorOk() },
                enabled = state.okEnabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun messageBanner(
    message: String,
    kind: SyncFolderEditorMessageKind,
) {
    val validation = kind == SyncFolderEditorMessageKind.VALIDATION
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color =
            if (validation) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
    ) {
        Row(
            modifier = Modifier.padding(Smbsync2Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
        ) {
            Icon(
                painter = painterResource(if (validation) R.drawable.ms_error else R.drawable.ms_info),
                contentDescription = null,
                tint =
                    if (validation) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (validation) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun folderTypeCard(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(
                title = labels.folderTypeLabel,
                supportingText = labels.folderTypeHint,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
            ) {
                state.folderTypeCodes.forEachIndexed { index, code ->
                    FilterChip(
                        selected = index == state.folderTypeIndex,
                        onClick = { listener.onFolderEditorFormChanged(form.copy(folderType = code)) },
                        label = {
                            Text(
                                text = state.folderTypeOptions.getOrElse(index) { "" },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(folderTypeIconRes(code)),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

@DrawableRes
private fun folderTypeIconRes(code: String): Int =
    when (code) {
        SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> R.drawable.ms_dns
        SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> R.drawable.ms_sd_card
        SyncTaskItem.SYNC_FOLDER_TYPE_USB -> R.drawable.ms_usb
        SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> R.drawable.ms_archive
        else -> R.drawable.ms_folder
    }

@Composable
private fun smbCard(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.folderTypeSmb)
            pickerButton(
                text = labels.smbSearchServer,
                iconRes = R.drawable.ms_dns,
                onClick = { listener.onFolderEditorSearchHost() },
            )
            folderTextField(
                value = form.smbServer,
                onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbServer = it)) },
                label = labels.smbServerHint,
            )
            fieldLabel(labels.smbProtocolLabel)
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            pickerButton(
                text = labels.smbShareList,
                iconRes = R.drawable.ms_share,
                enabled = state.smbShareEnabled,
                onClick = { listener.onFolderEditorSelectShare() },
            )
            folderTextField(
                value = form.smbShare,
                onValueChange = { listener.onFolderEditorFormChanged(form.copy(smbShare = it)) },
                label = labels.smbShareHint,
            )
            keywordSection(
                value = form.smbDirectory,
                onValueChange = { listener.onFolderEditorFormChanged(SyncFolderEditorUiStateMapper.withSmbDirectory(form, it)) },
                label = labels.directoryHint,
                header = labels.keywordInsertDirLabel,
                buttons = directoryKeywordButtons(labels),
                sanitize = { SyncFolderEditorUiStateMapper.sanitizeDirectoryInput(it) },
                listener = listener,
            )
            hintRow(labels.folderPathHint)
            if (state.showTakenDateTime) {
                folderCheckRow(
                    text = labels.useTakenDateTimeKeyword,
                    checked = form.useTakenDateTimeKeyword,
                ) { listener.onFolderEditorFormChanged(form.copy(useTakenDateTimeKeyword = it)) }
            }
            pickerButton(
                text = labels.dirListButton,
                iconRes = R.drawable.ms_folder,
                enabled = state.smbListDirEnabled,
                onClick = { listener.onFolderEditorListRemoteDirectory() },
            )
        }
    }
}

@Composable
private fun localCard(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
    title: String,
    field: String,
    value: String,
    onValueChange: (String) -> Unit,
    listEnabled: Boolean,
    selectLabel: String?,
    @DrawableRes selectIconRes: Int,
    onSelect: (() -> Unit)?,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = title)
            if (field == "INT") {
                fieldLabel(labels.localMountPointLabel)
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
            pickerButton(
                text = labels.dirListButton,
                iconRes = R.drawable.ms_folder,
                enabled = listEnabled,
                onClick = { listener.onFolderEditorListLocalDirectory(field) },
            )
            if (selectLabel != null && onSelect != null) {
                pickerButton(
                    text = selectLabel,
                    iconRes = selectIconRes,
                    onClick = onSelect,
                )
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
            hintRow(labels.folderPathHint)
            if (state.showTakenDateTime) {
                folderCheckRow(
                    text = labels.useTakenDateTimeKeyword,
                    checked = form.useTakenDateTimeKeyword,
                ) { listener.onFolderEditorFormChanged(form.copy(useTakenDateTimeKeyword = it)) }
            }
        }
    }
}

@Composable
private fun zipCard(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.folderTypeZip)
            folderCheckRow(
                text = labels.zipUseSdcard,
                checked = form.zipUseSdcard,
            ) { listener.onFolderEditorFormChanged(form.copy(zipUseSdcard = it)) }
            if (state.showZipSelectSdcard) {
                pickerButton(
                    text = labels.selectSdcardButton,
                    iconRes = R.drawable.ms_sd_card,
                    onClick = { listener.onFolderEditorSelectSdcard() },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            pickerButton(
                text = labels.zipFileListButton,
                iconRes = R.drawable.ms_file_open,
                enabled = state.zipFileListEnabled,
                onClick = { listener.onFolderEditorSelectZipFile() },
            )
            fieldLabel(labels.directoryHint)
            Text(
                text = form.zipDir.ifEmpty { "/" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Smbsync2Spacing.xs),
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
            fieldLabel(labels.zipCompLevelTitle)
            folderDropdown(
                options = labels.zipCompLevelOptions,
                selectedIndex = form.zipCompLevelIndex,
                onSelect = { listener.onFolderEditorFormChanged(form.copy(zipCompLevelIndex = it)) },
            )
            fieldLabel(labels.zipEncryptTitle)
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
            hintRow(labels.folderPathHint)
        }
    }
}

@Composable
private fun archiveCard(
    state: SyncFolderEditorUiState,
    form: SyncFolderEditorFormState,
    labels: SyncFolderEditorLabels,
    listener: SyncTaskEditorListener,
) {
    smbsync2Card(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm)) {
            sectionHeader(title = labels.archiveOptionTitle)
            fieldLabel(labels.archiveFileType)
            Text(
                text = Constants.ARCHIVE_FILE_TYPE.joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            folderCheckRow(
                text = labels.archiveConfirmExif,
                checked = form.archiveConfirmExif,
            ) { listener.onFolderEditorFormChanged(form.copy(archiveConfirmExif = it)) }
            fieldLabel(labels.archiveRetentionTitle)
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
                fieldLabel(labels.archiveSeqTitle)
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
            if (state.showArchivePreview) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier.padding(Smbsync2Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
                    ) {
                        Text(
                            text = labels.archiveOutputImage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = state.archivePreview,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun fieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun hintRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.sm),
    ) {
        Icon(
            painter = painterResource(R.drawable.ms_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun pickerButton(
    text: String,
    @DrawableRes iconRes: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = Smbsync2Spacing.lg, vertical = Smbsync2Spacing.sm),
        modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = Smbsync2Spacing.sm),
        )
    }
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

@OptIn(ExperimentalLayoutApi::class)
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
        fieldLabel(header)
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
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
    if (buttons.isNotEmpty()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Smbsync2Spacing.xs),
        ) {
            for ((buttonLabel, keyword) in buttons) {
                OutlinedButton(
                    onClick = {
                        val start = tfv.selection.min
                        val end = tfv.selection.max
                        val newText = tfv.text.replaceRange(start, end, keyword)
                        tfv = TextFieldValue(newText, TextRange(start + keyword.length))
                        onValueChange(newText)
                    },
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = Smbsync2Spacing.sm, vertical = Smbsync2Spacing.xs),
                    modifier = Modifier.heightIn(min = Smbsync2Spacing.touchTarget),
                ) {
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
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
        shape = MaterialTheme.shapes.small,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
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
private fun folderDropdown(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = Smbsync2Spacing.md, vertical = Smbsync2Spacing.sm),
            modifier = Modifier.fillMaxWidth().heightIn(min = Smbsync2Spacing.touchTarget),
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
