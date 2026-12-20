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

package com.sentaroh.smbsync2.ui.editor

import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.android.Utilities.SafManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase38d oracle for the sync-task editor Compose mapper: spinner/type
 * mappings, task-item round trip, normalized option visibility and folder
 * display formatting extracted from the legacy SyncTaskEditor view code.
 */
class SyncTaskEditorUiStateMapperTest {
    private fun labels(): SyncTaskEditorLabels {
        val ctor = SyncTaskEditorLabels::class.java.constructors.first()
        val args =
            ctor.parameterTypes
                .mapIndexed { index, type ->
                    when {
                        type == String::class.java -> "label$index"
                        List::class.java.isAssignableFrom(type) -> emptyList<String>()
                        else -> error("Unexpected label parameter $type")
                    }
                }.toTypedArray()
        return ctor.newInstance(*args) as SyncTaskEditorLabels
    }

    private fun item(name: String): SyncTaskItem =
        SyncTaskItem().apply {
            setSyncTaskName(name)
            setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
            setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
            setMasterLocalMountPoint("/storage/emulated/0")
            setTargetLocalMountPoint("/storage/emulated/0")
        }

    private fun roots(): SyncTaskEditorFolderRoots = SyncTaskEditorFolderRoots("/storage/emulated/0", "/storage/usb", "/storage/internal")

    @Test
    fun typeIndexMapping_roundTripAndDebugGate() {
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_MIRROR, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(0))
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_COPY, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(1))
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_MOVE, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(2))
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(3))
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_SYNC, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(4))
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_MIRROR, SyncTaskEditorUiStateMapper.syncTaskTypeForIndex(99))

        val item = item("p")
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MIRROR)
        assertEquals(0, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, false))
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY)
        assertEquals(1, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, false))
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE)
        assertEquals(2, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, false))
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE)
        assertEquals(3, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, false))
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC)
        assertEquals(4, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, true))
        assertEquals(0, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, false))
        item.setSyncTaskType("unknown")
        assertEquals(0, SyncTaskEditorUiStateMapper.syncTypeIndexForTask(item, true))
    }

    @Test
    fun wifiIndexMapping_legacyAndCurrent() {
        assertEquals(0, SyncTaskEditorUiStateMapper.wifiIndexForStatus(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF))
        assertEquals(1, SyncTaskEditorUiStateMapper.wifiIndexForStatus(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP))
        assertEquals(2, SyncTaskEditorUiStateMapper.wifiIndexForStatus(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_AP))
        assertEquals(2, SyncTaskEditorUiStateMapper.wifiIndexForStatus(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR))
        assertEquals(3, SyncTaskEditorUiStateMapper.wifiIndexForStatus(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR))
        assertEquals(0, SyncTaskEditorUiStateMapper.wifiIndexForStatus("unknown"))

        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF, SyncTaskEditorUiStateMapper.wifiStatusForIndex(0))
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP, SyncTaskEditorUiStateMapper.wifiStatusForIndex(1))
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR, SyncTaskEditorUiStateMapper.wifiStatusForIndex(2))
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR, SyncTaskEditorUiStateMapper.wifiStatusForIndex(3))
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP, SyncTaskEditorUiStateMapper.wifiStatusForIndex(99))
    }

    @Test
    fun formFromTaskItem_mapsOptionsAndComputedFlags() {
        val item =
            item("Daily").apply {
                setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE)
                setSyncTaskAuto(false)
                setSyncTestMode(true)
                setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_AP)
                setSyncOptionDifferentFileAllowableTime(5)
                setSyncOptionOffsetOfDst(120)
                setSyncOptionConflictPolicy(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH)
                setSyncProcessRootDirFile(false)
                setSyncOptionSyncSubDirectory(false)
                setSyncDoNotResetFileLastModified(true)
                setSyncDetectLastModidiedBySmbsync(true)
                setSyncOptionRetryCount("0")
                setSyncOptionUseSmallIoBuffer(true)
                setSyncOptionSyncWhenCharging(true)
                setSyncOptionTaskSkipIfConnectAnotherWifiSsid(false)
                setSyncOptionSyncAllowGlobalIpAddress(false)
                setSyncOptionDifferentFileBySize(false)
                setSyncDifferentFileSizeGreaterThanTagetFile(true)
                setSyncOptionDifferentFileByTime(false)
                setSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(true)
                setSyncFileTypeAudio(true)
                getFileFilter().add("I*.jpg")
                setSyncFilterFileSizeType(SyncTaskItem.FILTER_FILE_SIZE_TYPE_GREATER_THAN)
                setSyncFilterFileSizeValue("12")
                setSyncFilterFileSizeUnit(SyncTaskItem.FILTER_FILE_SIZE_UNIT_MIB)
                setSyncFilterFileDateType(SyncTaskItem.FILTER_FILE_DATE_TYPE_NEWER_THAN)
                setSyncFilterFileDateValue("30")
                getDirFilter().add("E*.tmp")
                setSyncOptionMaxFileNameLength(200)
            }

        val form = SyncTaskEditorUiStateMapper.formFromTaskItem(item, true)

        assertEquals("Daily", form.taskName)
        assertFalse(form.auto)
        assertTrue(form.testMode)
        assertEquals(2, form.syncTypeIndex)
        assertEquals(2, form.wifiOptionIndex)
        assertEquals(3, form.diffTimeIndex)
        assertEquals(11, form.dstOffsetIndex)
        assertEquals(2, form.conflictPolicyIndex)
        assertFalse(form.processRootDirFile)
        assertTrue(form.syncSubDir)
        assertTrue(form.doNotResetFileLastMod)
        assertTrue(form.useSmbsyncLastMod)
        assertFalse(form.retryIfError)
        assertTrue(form.useSmallIo)
        assertTrue(form.syncWhenCharging)
        assertFalse(form.skipIfSsidInvalid)
        assertFalse(form.allowGlobalIpAddress)
        assertFalse(form.diffUseFileSize)
        assertTrue(form.diffFileSizeGtTarget)
        assertFalse(form.diffUseLastModTime)
        assertTrue(form.ignoreUnusableCharacters)
        assertTrue(form.fileTypeSpecific)
        assertTrue(form.fileTypeAudio)
        assertFalse(form.fileTypeImage)
        assertEquals(2, form.fileSizeTypeIndex)
        assertEquals("12", form.fileSizeValue)
        assertEquals(2, form.fileSizeUnitIndex)
        assertEquals(2, form.fileDateTypeIndex)
        assertEquals("30", form.fileDateValue)
        assertTrue(form.dirFilterSpecific)
        assertEquals("200", form.maxFileNameLengthText)
    }

    @Test
    fun normalizeForm_appliesLegacyConstraints() {
        val constrained =
            SyncTaskEditorFormState(
                processRootDirFile = false,
                syncSubDir = false,
                removeMasterDirIfEmpty = true,
                useSmbsyncLastMod = true,
                diffUseFileSize = true,
                diffFileSizeGtTarget = true,
                diffUseLastModTime = true,
            )
        val copy = item("c").apply { setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY) }
        val normalized = SyncTaskEditorUiStateMapper.normalizeForm(constrained, copy)
        assertFalse(normalized.removeMasterDirIfEmpty)
        assertTrue(normalized.syncSubDir)
        assertFalse(normalized.diffUseLastModTime)

        val move =
            item("m").apply {
                setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE)
                setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB)
            }
        val moveForm =
            SyncTaskEditorUiStateMapper.normalizeForm(
                constrained.copy(
                    syncSubDir = true,
                    diffUseFileSize = false,
                    diffFileSizeGtTarget = false,
                    diffUseLastModTime = false,
                ),
                move,
            )
        assertTrue(moveForm.removeMasterDirIfEmpty)
        assertFalse(moveForm.useSmbsyncLastMod)

        val archive = item("a").apply { setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE) }
        val archiveForm =
            SyncTaskEditorUiStateMapper.normalizeForm(
                constrained.copy(removeMasterDirIfEmpty = false),
                archive,
            )
        assertTrue(archiveForm.diffUseLastModTime)
    }

    @Test
    fun buildTaskItem_persistsFormAndClearsDisabledFilters() {
        val base =
            item("Old").apply {
                getFileFilter().add("I*.txt")
                getDirFilter().add("E*/tmp")
                setSyncOptionMaxFileNameLength(100)
            }
        val form =
            SyncTaskEditorFormState(
                taskName = "New",
                auto = false,
                testMode = true,
                syncTypeIndex = 2,
                wifiOptionIndex = 3,
                diffTimeIndex = 3,
                dstOffsetIndex = 0,
                conflictPolicyIndex = 2,
                processRootDirFile = false,
                syncSubDir = true,
                syncEmptyDir = false,
                syncHiddenDir = false,
                syncHiddenFile = false,
                processOverride = false,
                confirmOverride = false,
                deleteFirst = true,
                ensureTargetExactMirror = true,
                useExtendedFilter1 = true,
                useDirectoryFilterV2 = true,
                doNotResetFileLastMod = true,
                useSmbsyncLastMod = false,
                retryIfError = true,
                useSmallIo = true,
                doNotUseRenameWhenSmbFileWrite = true,
                syncWhenCharging = true,
                skipIfSsidInvalid = true,
                allowGlobalIpAddress = false,
                diffUseFileSize = true,
                diffFileSizeGtTarget = true,
                diffUseLastModTime = false,
                neverOverwriteTargetNewer = true,
                ignoreDstDifference = true,
                ignoreUnusableCharacters = true,
                ignore0ByteFile = true,
                removeMasterDirIfEmpty = true,
                fileTypeSpecific = true,
                fileTypeAudio = true,
                fileTypeImage = true,
                fileTypeVideo = true,
                fileSizeTypeIndex = 2,
                fileSizeValue = "42",
                fileSizeUnitIndex = 2,
                fileDateTypeIndex = 2,
                fileDateValue = "7",
                dirFilterSpecific = true,
                maxFileNameLengthText = "123",
            )

        val built = SyncTaskEditorUiStateMapper.buildTaskItem(base, form)

        assertEquals("New", built.getSyncTaskName())
        assertFalse(built.isSyncTaskAuto())
        assertTrue(built.isSyncTestMode())
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_MOVE, built.getSyncTaskType())
        assertFalse(built.isSyncProcessRootDirFile())
        assertTrue(built.isSyncOptionSyncSubDirectory())
        assertFalse(built.isSyncOptionSyncEmptyDirectory())
        assertFalse(built.isSyncOptionSyncHiddenDirectory())
        assertFalse(built.isSyncOptionSyncHiddenFile())
        assertFalse(built.isSyncOverrideCopyMoveFile())
        assertFalse(built.isSyncConfirmOverrideOrDelete())
        assertTrue(built.isSyncOptionDeleteFirstWhenMirror())
        assertTrue(built.isSyncOptionEnsureTargetIsExactMirror())
        assertTrue(built.isSyncOptionUseExtendedDirectoryFilter1())
        assertTrue(built.isSyncOptionUseDirectoryFilterV2())
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR, built.getSyncOptionWifiStatusOption())
        assertTrue(built.isSyncOptionTaskSkipIfConnectAnotherWifiSsid())
        assertFalse(built.isSyncOptionSyncAllowGlobalIpAddress())
        assertTrue(built.isSyncOptionSyncWhenCharging())
        assertTrue(built.isSyncDoNotResetFileLastModified())
        assertFalse(built.isSyncDetectLastModifiedBySmbsync())
        assertEquals("3", built.getSyncOptionRetryCount())
        assertTrue(built.isSyncOptionUseSmallIoBuffer())
        assertTrue(built.isSyncOptionDifferentFileBySize())
        assertTrue(built.isSyncDifferentFileSizeGreaterThanTagetFile())
        assertFalse(built.isSyncOptionDifferentFileByTime())
        assertTrue(built.isSyncOptionIgnoreDstDifference())
        assertEquals(SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_10_MIN, built.getSyncOptionOffsetOfDst())
        assertEquals(5, built.getSyncOptionDifferentFileAllowableTime())
        assertTrue(built.isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile())
        assertTrue(built.isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters())
        assertTrue(built.isSyncOptionDoNotUseRenameWhenSmbFileWrite())
        assertTrue(built.isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty())
        assertTrue(built.isSyncOptionIgnoreFileSize0ByteFile())
        assertTrue(built.isSyncFileTypeAudio())
        assertTrue(built.isSyncFileTypeImage())
        assertTrue(built.isSyncFileTypeVideo())
        assertEquals("I*.txt", built.getFileFilter()[0])
        assertEquals(1, built.getFileFilter().size)
        assertEquals(SyncTaskItem.FILTER_FILE_SIZE_TYPE_GREATER_THAN, built.getSyncFilterFileSizeType())
        assertEquals(SyncTaskItem.FILTER_FILE_SIZE_UNIT_MIB, built.getSyncFilterFileSizeUnit())
        assertEquals("42", built.getSyncFilterFileSizeValue())
        assertEquals(SyncTaskItem.FILTER_FILE_DATE_TYPE_NEWER_THAN, built.getSyncFilterFileDateType())
        assertEquals("7", built.getSyncFilterFileDateValue())
        assertEquals("E*/tmp", built.getDirFilter()[0])
        assertEquals(123, built.getSyncOptionMaxFileNameLength())
        assertEquals(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH, built.getSyncOptionConflictPolicy())

        val cleared =
            SyncTaskEditorFormState(
                fileTypeSpecific = false,
                dirFilterSpecific = false,
                maxFileNameLengthText = "x",
                retryIfError = false,
            )
        val clearedItem = SyncTaskEditorUiStateMapper.buildTaskItem(base, cleared)
        assertEquals("Old", base.getSyncTaskName())
        assertEquals("I*.txt", base.getFileFilter()[0])
        assertEquals(1, base.getFileFilter().size)
        assertEquals("E*/tmp", base.getDirFilter()[0])
        assertEquals(1, base.getDirFilter().size)
        assertEquals(0, clearedItem.getFileFilter().size)
        assertEquals("0", clearedItem.getSyncOptionRetryCount())
        assertFalse(clearedItem.isSyncFileTypeAudio())
        assertFalse(clearedItem.isSyncFileTypeImage())
        assertFalse(clearedItem.isSyncFileTypeVideo())
        assertEquals(SyncTaskItem.FILTER_FILE_SIZE_TYPE_DEFAULT, clearedItem.getSyncFilterFileSizeType())
        assertEquals(SyncTaskItem.FILTER_FILE_DATE_TYPE_DEFAULT, clearedItem.getSyncFilterFileDateType())
        assertEquals(0, clearedItem.getDirFilter().size)
        assertEquals(100, clearedItem.getSyncOptionMaxFileNameLength())
    }

    @Test
    fun buildUiState_titleAndCoreVisibilityByTypeAndFolder() {
        val labels = labels()
        val item = item("Task").apply { setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MIRROR) }
        val mirror =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertEquals(labels.titleAdd, mirror.title)
        assertEquals("", mirror.titleSub)
        assertTrue(mirror.swapVisible)
        assertTrue(mirror.swapEnabled)
        assertTrue(mirror.taskNameVisible)
        assertTrue(mirror.showFileFilterSection)
        assertTrue(mirror.showProcessOverride)
        assertTrue(mirror.showDeleteFirst)
        assertTrue(mirror.showEnsureTargetExactMirror)
        assertTrue(mirror.showConflictPolicy)
        assertFalse(mirror.showRemoveMasterDirIfEmpty)
        assertTrue(mirror.showIgnoreUnusable)
        assertEquals(
            listOf(
                labels.syncTypeMirror,
                labels.syncTypeCopy,
                labels.syncTypeMove,
                labels.syncTypeArchive,
                labels.syncTypeSync,
            ),
            mirror.syncTypeOptions,
        )

        val copy =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "COPY",
                "",
                false,
                roots(),
                true,
            )
        assertEquals(labels.titleCopy, copy.title)
        assertEquals(" (Task)", copy.titleSub)
        assertEquals(5, copy.syncTypeOptions.size)

        val edit =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "EDIT",
                "",
                false,
                roots(),
                false,
            )
        assertEquals(labels.titleEdit, edit.title)
        assertFalse(edit.taskNameVisible)
        assertFalse(edit.taskNameEnabled)
        assertEquals(
            listOf(
                labels.syncTypeMirror,
                labels.syncTypeCopy,
                labels.syncTypeMove,
                labels.syncTypeArchive,
            ),
            edit.syncTypeOptions,
        )

        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE)
        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
        item.setTargetZipOutputFileName("/backup.zip")
        val archive =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertTrue(archive.swapVisible)
        assertFalse(archive.swapEnabled)
        assertFalse(archive.showFileFilterSection)
        assertFalse(archive.showProcessOverride)
        assertFalse(archive.showDoNotReset)
        assertFalse(archive.showUseSmbsyncLastMod)
        assertFalse(archive.showDiffUseFileSize)
        assertFalse(archive.showDiffUseLastModTime)
        assertFalse(archive.showDiffTimeDependent)
        assertFalse(archive.showConflictPolicy)
        assertTrue(archive.showIgnoreUnusable)
        assertTrue(archive.showIgnore0Byte)
        assertTrue(archive.showMaxFileNameLength)
        assertEquals("/storage/internal/backup.zip", archive.targetFolder.path)
        assertFalse(archive.targetFolder.disabled)
        assertEquals(R.drawable.ms_archive, archive.targetFolder.iconRes)

        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MOVE)
        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
        val move =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertTrue(move.showRemoveMasterDirIfEmpty)
        assertFalse(move.showDeleteFirst)
        assertFalse(move.showEnsureTargetExactMirror)

        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_SYNC)
        val sync =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertFalse(sync.swapVisible)
    }

    @Test
    fun buildUiState_wifiAndDiffDependentVisibility() {
        val labels = labels()
        val item =
            item("Task").apply {
                setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY)
                setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB)
                setMasterSmbAddr("192.168.1.10")
                setMasterSmbShareName("share")
                setMasterDirectoryName("/sub")
            }
        val form = SyncTaskEditorUiStateMapper.formFromTaskItem(item, true)
        val noWifiRow =
            SyncTaskEditorUiStateMapper.buildUiState(form, item, labels, "ADD", "", false, roots(), true)
        assertTrue(noWifiRow.wifiConditionVisible)
        assertTrue(noWifiRow.advancedNetworkVisible)
        assertFalse(noWifiRow.wifiAddressRowVisible)
        assertFalse(noWifiRow.skipIfSsidVisible)
        assertTrue(noWifiRow.allowGlobalIpVisible)
        assertEquals("smb://192.168.1.10/share/sub", noWifiRow.masterFolder.path)
        assertEquals(R.drawable.ms_dns, noWifiRow.masterFolder.iconRes)

        val specificWifi =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.withWifiOptionIndex(form, 3),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertTrue(specificWifi.wifiAddressRowVisible)
        assertTrue(specificWifi.skipIfSsidVisible)
        assertTrue(specificWifi.allowGlobalIpVisible)

        val privateWifi =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.withWifiOptionIndex(form, 2),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertFalse(privateWifi.wifiAddressRowVisible)
        assertFalse(privateWifi.skipIfSsidVisible)
        assertFalse(privateWifi.allowGlobalIpVisible)

        val dstForm = form.copy(ignoreDstDifference = true, diffUseLastModTime = true)
        val dst =
            SyncTaskEditorUiStateMapper.buildUiState(dstForm, item, labels, "ADD", "", false, roots(), true)
        assertTrue(dst.showDiffTimeDependent)
        assertTrue(dst.showOffsetDst)
        assertTrue(dst.showNeverOverwrite)
        assertTrue(dst.showIgnoreDstDifference)

        val gtForm =
            form.copy(
                diffUseFileSize = true,
                diffFileSizeGtTarget = true,
                diffUseLastModTime = true,
                ignoreDstDifference = true,
            )
        val gt =
            SyncTaskEditorUiStateMapper.buildUiState(gtForm, item, labels, "ADD", "", false, roots(), true)
        assertFalse(gt.form.diffUseLastModTime)
        assertTrue(gt.diffFileSizeGtTargetEnabled)
        assertFalse(gt.showUseSmbsyncLastMod)
        assertFalse(gt.showDiffUseLastModTime)
        assertFalse(gt.showDiffTimeDependent)
        assertFalse(gt.showOffsetDst)
        assertFalse(gt.showNeverOverwrite)
        assertFalse(gt.showIgnoreDstDifference)
    }

    @Test
    fun folderDisplay_unknownMediaAndFormattingHelpers() {
        val unknown =
            SyncTaskEditorFolderRoots(
                SafManager.UNKNOWN_SDCARD_DIRECTORY,
                SafManager.UNKNOWN_USB_DIRECTORY,
                "/storage/internal",
            )
        val item =
            item("Task").apply {
                setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD)
                setMasterDirectoryName("")
                setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB)
                setTargetDirectoryName("")
                setTargetZipUseExternalSdcard(true)
                setTargetZipOutputFileName("/a.zip")
            }
        val state =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels(),
                "ADD",
                "err",
                true,
                unknown,
                true,
            )
        assertTrue(state.masterFolder.disabled)
        assertEquals(R.drawable.ms_block, state.masterFolder.iconRes)
        assertEquals(SafManager.UNKNOWN_SDCARD_DIRECTORY, state.masterFolder.path)
        assertTrue(state.targetFolder.disabled)
        assertEquals(R.drawable.ms_block, state.targetFolder.iconRes)
        assertEquals("err", state.message)
        assertTrue(state.okEnabled)

        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
        val zip =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(item, true),
                item,
                labels(),
                "ADD",
                "",
                false,
                unknown,
                true,
            )
        assertTrue(zip.targetFolder.disabled)
        assertEquals(R.drawable.ms_block, zip.targetFolder.iconRes)

        assertEquals(
            "\u2295*.txt; \u2296*.tmp;",
            SyncTaskEditorUiStateMapper.formatFilterInfo(listOf("I*.txt", "E*.tmp"), "none"),
        )
        assertEquals("none", SyncTaskEditorUiStateMapper.formatFilterInfo(emptyList(), "none"))
        assertEquals(
            "1.2.3.4,5.6.7.8",
            SyncTaskEditorUiStateMapper.formatWifiAddressInfo(listOf("I1.2.3.4", "E5.6.7.8"), "none"),
        )
        assertEquals("none", SyncTaskEditorUiStateMapper.formatWifiAddressInfo(emptyList(), "none"))
    }

    @Test
    fun formTaskItem_roundTripPreservesOptions() {
        val source =
            item("Round trip").apply {
                setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY)
                setSyncTaskAuto(false)
                setSyncTestMode(true)
                setSyncOptionSyncEmptyDirectory(false)
                setSyncOptionSyncHiddenDirectory(true)
                setSyncOptionSyncHiddenFile(true)
                setSyncOverrideCopyMoveFile(true)
                setSyncConfirmOverrideOrDelete(true)
                setSyncOptionDeleteFirstWhenMirror(true)
                setSyncOptionEnsureTargetIsExactMirror(true)
                setSyncOptionUseExtendedDirectoryFilter1(true)
                setsyncOptionUseDirectoryFilterV2(true)
                setSyncDoNotResetFileLastModified(true)
                setSyncDetectLastModidiedBySmbsync(false)
                setSyncOptionRetryCount("3")
                setSyncOptionUseSmallIoBuffer(true)
                setSyncOptionDoNotUseRenameWhenSmbFileWrite(true)
                setSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(true)
                setSyncOptionIgnoreDstDifference(true)
                setSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(true)
                setSyncOptionIgnoreFileSize0ByteFile(true)
                setSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(true)
                getFileFilter().add("I*.jpg")
                getDirFilter().add("E*.tmp")
                setSyncOptionMaxFileNameLength(200)
            }

        val form = SyncTaskEditorUiStateMapper.formFromTaskItem(source, true)

        assertEquals(1, form.syncTypeIndex)
        assertFalse(form.auto)
        assertTrue(form.testMode)
        assertFalse(form.syncEmptyDir)
        assertTrue(form.syncHiddenDir)
        assertTrue(form.syncHiddenFile)
        assertTrue(form.processOverride)
        assertTrue(form.confirmOverride)
        assertTrue(form.deleteFirst)
        assertTrue(form.ensureTargetExactMirror)
        assertTrue(form.useExtendedFilter1)
        assertTrue(form.useDirectoryFilterV2)
        assertTrue(form.doNotResetFileLastMod)
        assertFalse(form.useSmbsyncLastMod)
        assertTrue(form.retryIfError)
        assertTrue(form.useSmallIo)
        assertTrue(form.doNotUseRenameWhenSmbFileWrite)
        assertTrue(form.neverOverwriteTargetNewer)
        assertTrue(form.ignoreDstDifference)
        assertTrue(form.ignoreUnusableCharacters)
        assertTrue(form.ignore0ByteFile)
        assertTrue(form.removeMasterDirIfEmpty)
        assertEquals("200", form.maxFileNameLengthText)

        val rebuilt = SyncTaskEditorUiStateMapper.buildTaskItem(source, form)
        assertEquals(form, SyncTaskEditorUiStateMapper.formFromTaskItem(rebuilt, true))
        assertEquals("Round trip", rebuilt.getSyncTaskName())
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_COPY, rebuilt.getSyncTaskType())
        assertFalse(rebuilt.isSyncTaskAuto())
        assertTrue(rebuilt.isSyncTestMode())
        assertFalse(rebuilt.isSyncOptionSyncEmptyDirectory())
        assertTrue(rebuilt.isSyncOptionSyncHiddenDirectory())
        assertTrue(rebuilt.isSyncOptionSyncHiddenFile())
        assertTrue(rebuilt.isSyncOverrideCopyMoveFile())
        assertTrue(rebuilt.isSyncConfirmOverrideOrDelete())
        assertTrue(rebuilt.isSyncOptionDeleteFirstWhenMirror())
        assertTrue(rebuilt.isSyncOptionEnsureTargetIsExactMirror())
        assertTrue(rebuilt.isSyncOptionUseExtendedDirectoryFilter1())
        assertTrue(rebuilt.isSyncOptionUseDirectoryFilterV2())
        assertTrue(rebuilt.isSyncDoNotResetFileLastModified())
        assertFalse(rebuilt.isSyncDetectLastModifiedBySmbsync())
        assertTrue(rebuilt.isSyncOptionUseSmallIoBuffer())
        assertTrue(rebuilt.isSyncOptionDoNotUseRenameWhenSmbFileWrite())
        assertTrue(rebuilt.isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile())
        assertTrue(rebuilt.isSyncOptionIgnoreDstDifference())
        assertTrue(rebuilt.isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters())
        assertTrue(rebuilt.isSyncOptionIgnoreFileSize0ByteFile())
        assertTrue(rebuilt.isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty())
        assertEquals(listOf("I*.jpg"), rebuilt.getFileFilter())
        assertEquals(listOf("E*.tmp"), rebuilt.getDirFilter())
        assertEquals(200, rebuilt.getSyncOptionMaxFileNameLength())
    }

    @Test
    fun invalidLegacyValues_fallBackAndOutOfRangeIndicesLeaveBase() {
        val legacy =
            item("legacy").apply {
                setSyncOptionDifferentFileAllowableTime(999)
                setSyncOptionOffsetOfDst(999)
                setSyncOptionConflictPolicy("unknown")
                setSyncFilterFileSizeType("unknown")
                setSyncFilterFileSizeUnit("unknown")
                setSyncFilterFileDateType("unknown")
            }
        val form = SyncTaskEditorUiStateMapper.formFromTaskItem(legacy, true)
        assertEquals(SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST_DEFAULT_ITEM_INDEX, form.diffTimeIndex)
        assertEquals(SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST_DEFAULT_ITEM_INDEX, form.dstOffsetIndex)
        assertEquals(0, form.conflictPolicyIndex)
        assertEquals(0, form.fileSizeTypeIndex)
        assertEquals(0, form.fileSizeUnitIndex)
        assertEquals(0, form.fileDateTypeIndex)

        val base =
            item("base").apply {
                setSyncOptionDifferentFileAllowableTime(5)
                setSyncOptionOffsetOfDst(120)
            }
        val invalid =
            SyncTaskEditorFormState(
                taskName = "x",
                dstOffsetIndex = 99,
                diffTimeIndex = -1,
                conflictPolicyIndex = 99,
                fileTypeSpecific = true,
                fileSizeTypeIndex = 99,
                fileDateTypeIndex = 99,
            )
        val built = SyncTaskEditorUiStateMapper.buildTaskItem(base, invalid)
        assertEquals(120, built.getSyncOptionOffsetOfDst())
        assertEquals(5, built.getSyncOptionDifferentFileAllowableTime())
        assertEquals(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE, built.getSyncOptionConflictPolicy())
        assertEquals(SyncTaskItem.FILTER_FILE_SIZE_TYPE_DEFAULT, built.getSyncFilterFileSizeType())
        assertEquals(SyncTaskItem.FILTER_FILE_DATE_TYPE_DEFAULT, built.getSyncFilterFileDateType())
    }

    @Test
    fun buildUiState_detailFlagsAndZipTargetVisibility() {
        val labels = labels()
        val item = item("v").apply { setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY) }
        val form =
            SyncTaskEditorFormState(
                testMode = true,
                processRootDirFile = false,
                syncSubDir = true,
                fileTypeSpecific = true,
                dirFilterSpecific = true,
                fileSizeTypeIndex = 2,
                fileDateTypeIndex = 2,
                useDirectoryFilterV2 = true,
                diffUseFileSize = false,
                diffUseLastModTime = true,
                useSmbsyncLastMod = true,
            )
        val state =
            SyncTaskEditorUiStateMapper.buildUiState(form, item, labels, "ADD", "", false, roots(), false)
        assertFalse(state.autoEnabled)
        assertFalse(state.syncSubDirEnabled)
        assertTrue(state.fileTypeDetailVisible)
        assertTrue(state.dirFilterDetailVisible)
        assertTrue(state.fileSizeValueVisible)
        assertTrue(state.fileDateValueVisible)
        assertFalse(state.showUseExtendedFilter1)
        assertTrue(state.showDiffUseFileSize)
        assertTrue(state.showDiffUseLastModTime)
        assertTrue(state.showUseSmbsyncLastMod)
        assertFalse(state.wifiConditionVisible)
        assertFalse(state.advancedNetworkVisible)
        assertFalse(state.wifiAddressRowVisible)
        assertFalse(state.skipIfSsidVisible)
        assertFalse(state.allowGlobalIpVisible)

        val afterSyncDay =
            SyncTaskEditorUiStateMapper.buildUiState(
                form.copy(fileDateTypeIndex = 3),
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                false,
            )
        assertFalse(afterSyncDay.fileDateValueVisible)

        val zip =
            item("z").apply {
                setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY)
                setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
                setTargetZipOutputFileName("/out.zip")
            }
        val zipState =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorUiStateMapper.formFromTaskItem(zip, true),
                zip,
                labels,
                "ADD",
                "",
                false,
                roots(),
                true,
            )
        assertFalse(zipState.showDoNotReset)
        assertFalse(zipState.showUseSmbsyncLastMod)
        assertFalse(zipState.swapEnabled)
        assertEquals(R.drawable.ms_archive, zipState.targetFolder.iconRes)
        assertFalse(zipState.targetFolder.disabled)
    }

    @Test
    fun folderDisplay_knownRootsAndAllTypes() {
        val roots = SyncTaskEditorFolderRoots("/storage/sdcard1", "/storage/usb", "/storage/internal")
        val item =
            item("folders").apply {
                setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD)
                setMasterDirectoryName("/DCIM")
                setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_USB)
                setTargetDirectoryName("/backup")
            }
        val master = SyncTaskEditorUiStateMapper.formatMasterDisplay(item, roots)
        assertEquals("/storage/sdcard1/DCIM", master.path)
        assertEquals(R.drawable.ms_sd_card, master.iconRes)
        assertFalse(master.disabled)

        val target = SyncTaskEditorUiStateMapper.formatTargetDisplay(item, roots)
        assertEquals("/storage/usb/backup", target.path)
        assertEquals(R.drawable.ms_usb, target.iconRes)
        assertFalse(target.disabled)

        item.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
        item.setMasterLocalMountPoint("/mnt/internal")
        item.setMasterDirectoryName("/a/b")
        val internal = SyncTaskEditorUiStateMapper.formatMasterDisplay(item, roots)
        assertEquals("/mnt/internal/a/b", internal.path)
        assertEquals(R.drawable.ms_smartphone, internal.iconRes)

        item.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB)
        item.setMasterSmbAddr("")
        item.setMasterSmbHostName("nas.local")
        item.setMasterSmbShareName("share")
        item.setMasterDirectoryName("/sub")
        val smb = SyncTaskEditorUiStateMapper.formatMasterDisplay(item, roots)
        assertEquals("smb://nas.local/share/sub", smb.path)
        assertEquals(R.drawable.ms_dns, smb.iconRes)

        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB)
        item.setTargetSmbAddr("10.0.0.1")
        item.setTargetSmbHostname("ignored.local")
        item.setTargetSmbShareName("backup")
        item.setTargetDirectoryName("/x")
        val targetSmb = SyncTaskEditorUiStateMapper.formatTargetDisplay(item, roots)
        assertEquals("smb://10.0.0.1/backup/x", targetSmb.path)
        assertEquals(R.drawable.ms_dns, targetSmb.iconRes)

        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
        item.setTargetZipUseExternalSdcard(true)
        item.setTargetZipOutputFileName("/out.zip")
        val externalZip = SyncTaskEditorUiStateMapper.formatTargetDisplay(item, roots)
        assertEquals("/storage/sdcard1/out.zip", externalZip.path)
        assertEquals(R.drawable.ms_archive, externalZip.iconRes)
        assertFalse(externalZip.disabled)

        val unknownRoots =
            SyncTaskEditorFolderRoots(
                SafManager.UNKNOWN_SDCARD_DIRECTORY,
                SafManager.UNKNOWN_USB_DIRECTORY,
                "/storage/internal",
            )
        val unknownZip = SyncTaskEditorUiStateMapper.formatTargetDisplay(item, unknownRoots)
        assertEquals(SafManager.UNKNOWN_SDCARD_DIRECTORY + "/out.zip", unknownZip.path)
        assertEquals(R.drawable.ms_block, unknownZip.iconRes)
        assertTrue(unknownZip.disabled)
    }

    @Test
    fun viewModel_publishesState() {
        val viewModel = SyncTaskEditorViewModel()
        assertEquals(SyncTaskEditorUiState(), viewModel.uiState.value)

        val state =
            SyncTaskEditorUiStateMapper.buildUiState(
                SyncTaskEditorFormState(),
                item("x"),
                labels(),
                "ADD",
                "msg",
                true,
                roots(),
                false,
            )
        viewModel.publish(state)
        assertEquals(state, viewModel.uiState.value)

        val replacement = state.copy(message = "second", okEnabled = false)
        viewModel.publish(replacement)
        assertEquals(replacement, viewModel.uiState.value)
    }

    private fun inlineErrorFields(state: SyncTaskEditorUiState): List<SyncTaskEditorField> =
        buildList {
            if (state.taskNameError.isNotEmpty()) add(SyncTaskEditorField.TASK_NAME)
            if (state.foldersError.isNotEmpty()) add(SyncTaskEditorField.FOLDERS)
            if (state.wifiError.isNotEmpty()) add(SyncTaskEditorField.WIFI)
            if (state.fileFilterError.isNotEmpty()) add(SyncTaskEditorField.FILE_FILTER)
            if (state.fileSizeError.isNotEmpty()) add(SyncTaskEditorField.FILE_SIZE_FILTER)
            if (state.fileDateError.isNotEmpty()) add(SyncTaskEditorField.FILE_DATE_FILTER)
            if (state.dirFilterError.isNotEmpty()) add(SyncTaskEditorField.DIR_FILTER)
            if (state.maxFileNameLengthError.isNotEmpty()) add(SyncTaskEditorField.MAX_FILE_NAME_LENGTH)
        }

    @Test
    fun validationFields_mapToInlineErrorsAndSections() {
        assertEquals(SyncTaskEditorSection.BASICS, SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.TASK_NAME))
        assertEquals(SyncTaskEditorSection.FOLDERS, SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.FOLDERS))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.WIFI))
        assertEquals(
            SyncTaskEditorSection.SYNC_OPTIONS,
            SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.FILE_FILTER),
        )
        assertEquals(
            SyncTaskEditorSection.SYNC_OPTIONS,
            SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.FILE_SIZE_FILTER),
        )
        assertEquals(
            SyncTaskEditorSection.SYNC_OPTIONS,
            SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.FILE_DATE_FILTER),
        )
        assertEquals(
            SyncTaskEditorSection.SYNC_OPTIONS,
            SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.DIR_FILTER),
        )
        assertEquals(
            SyncTaskEditorSection.ADVANCED,
            SyncTaskEditorUiStateMapper.sectionForValidationField(SyncTaskEditorField.MAX_FILE_NAME_LENGTH),
        )
        assertEquals(null, SyncTaskEditorUiStateMapper.sectionForValidationField(null))

        val labels = labels()
        val item = item("Task")
        val form = SyncTaskEditorFormState(taskName = "Task")

        val taskNameState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "name error",
                false,
                roots(),
                false,
                SyncTaskEditorField.TASK_NAME,
            )
        assertEquals("name error", taskNameState.taskNameError)
        assertEquals(listOf(SyncTaskEditorField.TASK_NAME), inlineErrorFields(taskNameState))
        assertEquals("", taskNameState.foldersError)
        assertEquals(SyncTaskEditorField.TASK_NAME, taskNameState.validationField)
        assertEquals(SyncTaskEditorSection.BASICS, taskNameState.validationSection)
        assertFalse(taskNameState.advancedError)

        val foldersState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "folders error",
                false,
                roots(),
                false,
                SyncTaskEditorField.FOLDERS,
            )
        assertEquals("folders error", foldersState.foldersError)
        assertEquals(listOf(SyncTaskEditorField.FOLDERS), inlineErrorFields(foldersState))
        assertEquals("", foldersState.taskNameError)
        assertEquals(SyncTaskEditorSection.FOLDERS, foldersState.validationSection)

        val wifiState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "wifi error",
                false,
                roots(),
                false,
                SyncTaskEditorField.WIFI,
            )
        assertEquals("wifi error", wifiState.wifiError)
        assertEquals(listOf(SyncTaskEditorField.WIFI), inlineErrorFields(wifiState))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, wifiState.validationSection)

        val fileFilterState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "file filter error",
                false,
                roots(),
                false,
                SyncTaskEditorField.FILE_FILTER,
            )
        assertEquals("file filter error", fileFilterState.fileFilterError)
        assertEquals(listOf(SyncTaskEditorField.FILE_FILTER), inlineErrorFields(fileFilterState))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, fileFilterState.validationSection)

        val fileSizeState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "size error",
                false,
                roots(),
                false,
                SyncTaskEditorField.FILE_SIZE_FILTER,
            )
        assertEquals("size error", fileSizeState.fileSizeError)
        assertEquals(listOf(SyncTaskEditorField.FILE_SIZE_FILTER), inlineErrorFields(fileSizeState))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, fileSizeState.validationSection)

        val fileDateState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "date error",
                false,
                roots(),
                false,
                SyncTaskEditorField.FILE_DATE_FILTER,
            )
        assertEquals("date error", fileDateState.fileDateError)
        assertEquals(listOf(SyncTaskEditorField.FILE_DATE_FILTER), inlineErrorFields(fileDateState))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, fileDateState.validationSection)

        val dirFilterState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "dir filter error",
                false,
                roots(),
                false,
                SyncTaskEditorField.DIR_FILTER,
            )
        assertEquals("dir filter error", dirFilterState.dirFilterError)
        assertEquals(listOf(SyncTaskEditorField.DIR_FILTER), inlineErrorFields(dirFilterState))
        assertEquals(SyncTaskEditorSection.SYNC_OPTIONS, dirFilterState.validationSection)

        val advancedState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "length error",
                false,
                roots(),
                false,
                SyncTaskEditorField.MAX_FILE_NAME_LENGTH,
            )
        assertEquals("length error", advancedState.maxFileNameLengthError)
        assertEquals(listOf(SyncTaskEditorField.MAX_FILE_NAME_LENGTH), inlineErrorFields(advancedState))
        assertEquals(SyncTaskEditorField.MAX_FILE_NAME_LENGTH, advancedState.validationField)
        assertEquals(SyncTaskEditorSection.ADVANCED, advancedState.validationSection)
        assertTrue(advancedState.advancedError)

        val noErrorState =
            SyncTaskEditorUiStateMapper.buildUiState(
                form,
                item,
                labels,
                "ADD",
                "",
                false,
                roots(),
                false,
            )
        assertEquals(null, noErrorState.validationField)
        assertEquals(null, noErrorState.validationSection)
        assertFalse(noErrorState.advancedError)
        assertEquals("", noErrorState.taskNameError)
    }
}
