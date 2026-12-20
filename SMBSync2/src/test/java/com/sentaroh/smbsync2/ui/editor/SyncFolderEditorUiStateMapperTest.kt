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

import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.SyncTaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase38e oracle for the sync-folder editor Compose mapper: form/data
 * round trip per folder type, SMB/ZIP validation, archive-option dirty
 * tracking, visibility flags and sanitizers.
 */
class SyncFolderEditorUiStateMapperTest {
    private fun labels(): SyncFolderEditorLabels {
        val ctor = SyncFolderEditorLabels::class.java.constructors.first()
        val args =
            ctor.parameterTypes
                .mapIndexed { index, type ->
                    when {
                        type == String::class.java -> "label$index"
                        List::class.java.isAssignableFrom(type) -> emptyList<String>()
                        else -> error("Unexpected label parameter $type")
                    }
                }.toTypedArray()
        return ctor.newInstance(*args) as SyncFolderEditorLabels
    }

    private fun env(): SyncFolderEditorEnv =
        SyncFolderEditorEnv(
            folderTitle = "Master",
            master = true,
            internalRoot = "/data/data/app/files",
            sdcardRoot = "/storage/emulated/0",
            usbRoot = "/storage/usb",
        )

    private fun data(type: String = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL): SyncFolderEditData =
        SyncFolderEditData(
            folderTitle = "Master",
            folderMaster = true,
            folderType = type,
            folderDirectory = "dir",
            folderMountPoint = "/data/data/app/files",
        )

    private fun state(
        form: SyncFolderEditorFormState,
        original: SyncFolderEditData = data(form.folderType),
        env: SyncFolderEditorEnv = env(),
        mountPoints: List<String> = listOf("/data/data/app/files"),
    ): SyncFolderEditorUiState = SyncFolderEditorUiStateMapper.buildUiState(form, original, env, mountPoints, labels())

    @Test
    fun formFromData_roundTripAndDefaults() {
        val e = env()
        val intern =
            data().apply {
                folderDirectory = "dir"
                folderMountPoint = "/data/data/app/files"
            }
        val form = SyncFolderEditorUiStateMapper.formFromData(intern, listOf("/other", "/data/data/app/files"), e)
        assertEquals(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL, form.folderType)
        assertEquals("/data/data/app/files", form.internalMountPoint)
        assertEquals("dir", form.internalDirectory)

        val smb =
            data(SyncTaskItem.SYNC_FOLDER_TYPE_SMB).apply {
                folderRemoteHost = "nas"
                folderRemoteUser = "u"
                folderRemotePswd = "p"
                folderRemoteShare = "share"
                folderRemotePort = "445"
                folderRemoteUsePortNumber = true
                folderRemoteUseAccountNamePassword = true
                folderSmbProtocol = SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB212
                folderSmbIpcEnforced = false
                folderSmbUseSmb2Negotiation = true
            }
        val smbForm = SyncFolderEditorUiStateMapper.formFromData(smb, listOf("/data/data/app/files"), e)
        assertEquals("nas", smbForm.smbServer)
        assertEquals("u", smbForm.smbUser)
        assertEquals("p", smbForm.smbPassword)
        assertTrue(smbForm.smbUsePort)
        assertTrue(smbForm.smbUseUserPass)
        assertFalse(smbForm.smbIpcSigning)
        assertTrue(smbForm.smbUseSmb2)
        assertEquals(3, smbForm.smbProtocolIndex)

        val clearEnv = env().copy(clearSmbCredentialsOnOpen = true)
        val cleared = SyncFolderEditorUiStateMapper.formFromData(smb, listOf("/data/data/app/files"), clearEnv)
        assertEquals("", cleared.smbUser)
        assertEquals("", cleared.smbPassword)
        assertTrue(cleared.smbUseUserPass)

        val zip =
            SyncFolderEditData(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_ZIP,
                zipFileName = "/storage/emulated/0/ziptmp/out.zip",
                zipFileUseSdcard = true,
                zipCompLevel = SyncTaskItem.ZIP_OPTION_COMP_LEVEL_FAST,
                zipEncMethod = SyncTaskItem.ZIP_OPTION_ENCRYPT_AES256,
                archiveAppendSeqNumber = "5",
                archiveRetentionPeriod = 4,
            )
        val zipForm = SyncFolderEditorUiStateMapper.formFromData(zip, emptyList(), e)
        assertEquals("/ziptmp", zipForm.zipDir)
        assertEquals("out.zip", zipForm.zipFileName)
        assertTrue(zipForm.zipUseSdcard)
        assertEquals(1, zipForm.zipCompLevelIndex)
        assertEquals(3, zipForm.zipEncMethodIndex)
        assertEquals(4, zipForm.archiveSuffixIndex)
        assertEquals(4, zipForm.archiveRetentionIndex)
    }

    @Test
    fun folderTypeCodes_followTaskShape() {
        val base = env()
        assertEquals(
            listOf(
                SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
                SyncTaskItem.SYNC_FOLDER_TYPE_SMB,
                SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD,
                SyncTaskItem.SYNC_FOLDER_TYPE_USB,
            ),
            SyncFolderEditorUiStateMapper.folderTypeCodes(base),
        )
        assertEquals(
            listOf(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL),
            SyncFolderEditorUiStateMapper.folderTypeCodes(base.copy(master = true, targetIsZip = true)),
        )
        val target = base.copy(master = false, masterFolderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
        assertTrue(
            SyncFolderEditorUiStateMapper
                .folderTypeCodes(target)
                .contains(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP),
        )
        val archiveTarget = target.copy(isArchiveTask = true)
        assertFalse(
            SyncFolderEditorUiStateMapper
                .folderTypeCodes(archiveTarget)
                .contains(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP),
        )
        val smbMaster = target.copy(masterFolderType = SyncTaskItem.SYNC_FOLDER_TYPE_SMB)
        assertFalse(
            SyncFolderEditorUiStateMapper
                .folderTypeCodes(smbMaster)
                .contains(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP),
        )
    }

    @Test
    fun smbValidation_branchesAndMessages() {
        val lab = labels()
        val baseForm =
            SyncFolderEditorFormState(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_SMB,
                smbServer = "nas",
                smbUseUserPass = true,
                smbUser = "u",
                smbPassword = "p",
                smbShare = "share",
                smbProtocolIndex = 2,
            )
        val orig = data(SyncTaskItem.SYNC_FOLDER_TYPE_SMB).copy(folderRemoteHost = "nas")
        assertTrue(state(baseForm, orig, env().copy(master = false)).okEnabled)
        assertEquals(
            SyncFolderEditorMessageKind.NONE,
            state(baseForm, orig, env().copy(master = false)).messageKind,
        )

        var ui = state(baseForm.copy(smbServer = ""), orig, env().copy(master = false))
        assertFalse(ui.okEnabled)
        assertEquals(lab.specifyHostAddressOrName, ui.message)
        assertEquals(SyncFolderEditorMessageKind.VALIDATION, ui.messageKind)

        ui = state(baseForm.copy(smbUsePort = true, smbPort = ""), orig, env().copy(master = false))
        assertFalse(ui.okEnabled)
        assertEquals(lab.specifyHostPortNumber, ui.message)

        ui = state(baseForm.copy(smbUser = "", smbPassword = ""), orig, env().copy(master = false))
        assertFalse(ui.okEnabled)
        assertEquals(lab.specifyHostUserIdPswd, ui.message)

        ui = state(baseForm.copy(smbUser = Constants.SMBSYNC2_PROF_DECRYPT_FAILED), orig, env().copy(master = false))
        assertEquals(lab.smbImportFailedAccountName, ui.message)

        ui = state(baseForm.copy(smbPassword = Constants.SMBSYNC2_PROF_DECRYPT_FAILED), orig, env().copy(master = false))
        assertEquals(lab.smbImportFailedAccountPassword, ui.message)

        ui = state(baseForm.copy(smbPassword = ""), orig, env().copy(master = false))
        assertEquals(lab.specifyHostPswd, ui.message)

        ui = state(baseForm.copy(smbShare = ""), orig, env().copy(master = false))
        assertEquals(lab.specifyHostShareName, ui.message)
        assertTrue(ui.smbShareEnabled)
        assertFalse(ui.smbListDirEnabled)

        ui = state(baseForm.copy(smbProtocolIndex = 0), orig, env().copy(master = false))
        assertFalse(ui.smbIpcEnabled)
        assertFalse(ui.smbUseSmb2Enabled)
        ui = state(baseForm.copy(smbProtocolIndex = 3), orig, env().copy(master = false))
        assertTrue(ui.smbIpcEnabled)
        assertTrue(ui.smbUseSmb2Enabled)
    }

    @Test
    fun zipValidation_branches() {
        val lab = labels()
        val e = env().copy(master = false, masterFolderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
        val orig = data(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
        val baseForm =
            SyncFolderEditorFormState(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_ZIP,
                zipFileName = "out.zip",
                zipEncMethodIndex = SyncTaskItem.ZIP_OPTION_ENCRYPT_DEFAULT_ITEM_INDEX,
            )
        var ui = state(baseForm, orig, e)
        assertTrue(ui.okEnabled)
        assertFalse(ui.showZipPasswordView)

        ui = state(baseForm.copy(zipFileName = ""), orig, e)
        assertFalse(ui.okEnabled)
        assertEquals(lab.zipSpecifyFileName, ui.message)

        val encrypted = baseForm.copy(zipEncMethodIndex = 3)
        ui = state(encrypted, orig, e)
        assertTrue(ui.showZipPasswordView)
        assertFalse(ui.okEnabled)
        assertEquals(lab.zipSpecifyPassword, ui.message)

        ui = state(encrypted.copy(zipPassword = "a", zipConfirmPassword = "b"), orig, e)
        assertEquals(lab.zipDiffPassword, ui.message)

        ui = state(encrypted.copy(zipPassword = "a", zipConfirmPassword = "a"), orig, e)
        assertTrue(ui.okEnabled)

        ui =
            state(
                encrypted.copy(zipPassword = Constants.SMBSYNC2_PROF_DECRYPT_FAILED, zipConfirmPassword = ""),
                orig,
                e,
            )
        assertEquals(lab.zipImportFailedZipPassword, ui.message)

        val runtimeEnv =
            e.copy(
                isApiAtMost29 = true,
                sdcardRootKnown = false,
            )
        val runtimeUi = state(baseForm.copy(zipUseSdcard = true), orig, runtimeEnv)
        assertEquals(lab.sdcardNotAuthPressSelect, runtimeUi.message)
        assertEquals(SyncFolderEditorMessageKind.RUNTIME, runtimeUi.messageKind)

        val precedenceUi = state(baseForm.copy(zipUseSdcard = true, zipFileName = ""), orig, runtimeEnv)
        assertEquals(lab.zipSpecifyFileName, precedenceUi.message)
        assertEquals(SyncFolderEditorMessageKind.VALIDATION, precedenceUi.messageKind)
    }

    @Test
    fun visibility_archiveOptionsAndDirtyTracking() {
        val lab = labels()
        val targetEnv =
            env().copy(
                master = false,
                isArchiveTask = false,
                masterFolderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
            )
        val orig =
            SyncFolderEditData(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_ZIP,
                zipFileName = "/out.zip",
                zipCompLevel = SyncTaskItem.ZIP_OPTION_COMP_LEVEL_NORMAL,
                zipEncMethod = SyncTaskItem.ZIP_OPTION_ENCRYPT_NONE,
            )
        val zipForm =
            SyncFolderEditorFormState(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_ZIP,
                zipFileName = "out.zip",
            )
        val ui = state(zipForm, orig, targetEnv)
        assertFalse(ui.showArchiveOptions)
        assertTrue(ui.showZip)
        assertTrue(ui.showZipKeywordView)
        assertFalse(ui.dirty)
        assertFalse(ui.okEnabled)

        val targetInternalEnv = env().copy(master = false, isArchiveTask = true, archivePreview = "preview")
        val internalOriginal = data(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
        val internalForm =
            SyncFolderEditorFormState(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
                internalDirectory = "dir",
                internalMountPoint = "/data/data/app/files",
                archiveRetentionIndex = 2,
            )
        val changed = state(internalForm, internalOriginal, targetInternalEnv)
        assertTrue(changed.showArchiveOptions)
        assertTrue(changed.showArchivePreview)
        assertTrue(changed.dirty)
        assertTrue(changed.okEnabled)
        assertEquals("preview", changed.archivePreview)
        assertEquals(SyncFolderEditorMessageKind.NONE, changed.messageKind)
        assertTrue(changed.showTakenDateTime)
        assertTrue(changed.showInternal)

        val emptyPreview = state(internalForm, internalOriginal, targetInternalEnv.copy(archivePreview = ""))
        assertTrue(emptyPreview.showArchiveOptions)
        assertFalse(emptyPreview.showArchivePreview)

        val rename =
            state(
                internalForm.copy(archiveRename = true, archiveCreateDir = true),
                internalOriginal,
                targetInternalEnv,
            )
        assertTrue(rename.showArchiveTemplate)
        assertTrue(rename.showArchiveDirTemplate)

        val masterUi = state(internalForm, internalOriginal, targetInternalEnv.copy(master = true))
        assertFalse(masterUi.showTakenDateTime)
        assertFalse(masterUi.showArchiveOptions)
        assertFalse(masterUi.showArchivePreview)

        val sdcardUi =
            state(
                SyncFolderEditorFormState(folderType = SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD),
                data(SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD),
                env().copy(sdcardDeviceExists = false),
            )
        assertFalse(sdcardUi.sdcardListDirEnabled)
        assertEquals(lab.sdcardNotMounted, sdcardUi.message)
        assertEquals(SyncFolderEditorMessageKind.RUNTIME, sdcardUi.messageKind)

        val usbUi =
            state(
                SyncFolderEditorFormState(folderType = SyncTaskItem.SYNC_FOLDER_TYPE_USB),
                data(SyncTaskItem.SYNC_FOLDER_TYPE_USB),
                env().copy(usbDeviceExists = false),
            )
        assertFalse(usbUi.usbListDirEnabled)
        assertEquals(lab.usbDriveNotFound, usbUi.message)
        assertEquals(SyncFolderEditorMessageKind.RUNTIME, usbUi.messageKind)
    }

    @Test
    fun sanitizers_stripInvalidCharsAndLeadingSlash() {
        val dir = SyncFolderEditorUiStateMapper.sanitizeDirectoryInput("a:b\\c*d?\"e<f>g|h")
        assertEquals("abcdefgh", dir.value)
        assertEquals(SyncFolderEditorUiStateMapper.WARNING_DIR_INVALID_CHAR, dir.warning)

        val leading = SyncFolderEditorUiStateMapper.sanitizeDirectoryInput("/abc")
        assertEquals("abc", leading.value)
        assertEquals(SyncFolderEditorUiStateMapper.WARNING_DIR_LEADING_SLASH, leading.warning)

        val file = SyncFolderEditorUiStateMapper.sanitizeFileNameInput("a/b:c")
        assertEquals("abc", file.value)
        assertEquals(SyncFolderEditorUiStateMapper.WARNING_FILE_INVALID_CHAR, file.warning)

        val clean = SyncFolderEditorUiStateMapper.sanitizeDirectoryInput("abc/def")
        assertEquals("abc/def", clean.value)
        assertNull(clean.warning)

        val template = SyncFolderEditorUiStateMapper.sanitizeArchiveFileNameTemplateInput("{{date}}_x")
        assertEquals("{{date}}_x", template.value)
    }

    @Test
    fun editHelpers_updateFormFieldsOnly() {
        val form =
            SyncFolderEditorFormState(
                folderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
                internalDirectory = "old",
            )
        assertEquals("new", SyncFolderEditorUiStateMapper.withInternalDirectory(form, "new").internalDirectory)
        assertEquals("sdc", SyncFolderEditorUiStateMapper.withSdcardDirectory(form, "sdc").sdcardDirectory)
        assertEquals("usb", SyncFolderEditorUiStateMapper.withUsbDirectory(form, "usb").usbDirectory)
        val smb = SyncFolderEditorUiStateMapper.withSmbServer(form, "nas")
        assertEquals("nas", smb.smbServer)
        assertEquals("share", SyncFolderEditorUiStateMapper.withSmbShare(smb, "share").smbShare)
        assertEquals("dir", SyncFolderEditorUiStateMapper.withSmbDirectory(smb, "dir").smbDirectory)
        val zip = SyncFolderEditorUiStateMapper.withZipPicker(form, "/ziptmp", "out.zip")
        assertEquals("/ziptmp", zip.zipDir)
        assertEquals("out.zip", zip.zipFileName)
        assertTrue(zip.zipUseSdcard.not())
    }
}
