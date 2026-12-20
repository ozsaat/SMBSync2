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

package com.sentaroh.smbsync2.ui.editor

import android.content.Context
import com.sentaroh.android.SMBSync2.CommonUtilities
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

data class SyncFolderEditorLabels(
    val help: String,
    val folderTypeLabel: String,
    val folderTypeHint: String,
    val folderTypeInternal: String,
    val folderTypeSmb: String,
    val folderTypeSdcard: String,
    val folderTypeUsb: String,
    val folderTypeZip: String,
    val cancel: String,
    val save: String,
    val smbSearchServer: String,
    val smbServerHint: String,
    val smbProtocolLabel: String,
    val smbIpcSigning: String,
    val smbUseSmb2: String,
    val smbPortHint: String,
    val smbUsePort: String,
    val smbUseUserPass: String,
    val smbUserHint: String,
    val smbPassHint: String,
    val smbShareList: String,
    val smbShareHint: String,
    val keywordInsertDirLabel: String,
    val keywordInsertFileLabel: String,
    val keywordYear: String,
    val keywordMonth: String,
    val keywordDay: String,
    val keywordDayOfYear: String,
    val keywordWeekNumber: String,
    val keywordWeekDay: String,
    val keywordWeekDayLong: String,
    val useTakenDateTimeKeyword: String,
    val dirListButton: String,
    val directoryHint: String,
    val folderPathHint: String,
    val localMountPointLabel: String,
    val selectSdcardButton: String,
    val selectUsbButton: String,
    val zipUseSdcard: String,
    val zipFileListButton: String,
    val zipFileNameHint: String,
    val zipCompLevelTitle: String,
    val zipEncryptTitle: String,
    val zipPasswordTitle: String,
    val zipConfirmPasswordTitle: String,
    val archiveOptionTitle: String,
    val archiveConfirmExif: String,
    val archiveFileType: String,
    val archiveRetentionTitle: String,
    val archiveRenameRule: String,
    val archiveSeqTitle: String,
    val archiveCreateDir: String,
    val archiveOutputImage: String,
    val archiveBtnOriginalName: String,
    val archiveBtnDate: String,
    val archiveBtnTime: String,
    val archiveBtnYyyymmdd: String,
    val archiveBtnHhmmss: String,
    val archiveBtnYear: String,
    val archiveBtnMonth: String,
    val archiveBtnDay: String,
    val specifyHostAddressOrName: String,
    val specifyHostPortNumber: String,
    val specifyHostUserIdPswd: String,
    val specifyHostPswd: String,
    val specifyHostShareName: String,
    val smbImportFailedAccountName: String,
    val smbImportFailedAccountPassword: String,
    val zipSpecifyFileName: String,
    val zipSpecifyPassword: String,
    val zipDiffPassword: String,
    val zipImportFailedZipPassword: String,
    val sdcardNotMounted: String,
    val sdcardNotAuthPressSelect: String,
    val usbDriveNotFound: String,
    val usbMountPointNotExists: String,
    val usbNotAuthPressSelect: String,
    val warningDirInvalidChar: String,
    val warningFileInvalidChar: String,
    val warningDirLeadingSlash: String,
    val smbProtocolOptions: List<String>,
    val zipCompLevelOptions: List<String>,
    val zipEncryptOptions: List<String>,
    val archiveRetentionOptions: List<String>,
    val archiveSuffixOptions: List<String>,
) {
    companion object {
        private fun weekDayLabel(
            template: String,
            pattern: String,
        ): String {
            val sunday = GregorianCalendar(2020, Calendar.JULY, 26).timeInMillis
            val monday = GregorianCalendar(2020, Calendar.JULY, 27).timeInMillis
            val sdf = SimpleDateFormat(pattern, Locale.getDefault())

            fun fmt(time: Long): String {
                val raw = sdf.format(time).lowercase(Locale.getDefault())
                return if (raw.endsWith(".")) raw.substring(0, raw.length - 1) else raw
            }
            return String.format(template, fmt(sunday), fmt(monday))
        }

        @JvmStatic
        fun fromContext(c: Context): SyncFolderEditorLabels =
            SyncFolderEditorLabels(
                help = c.getString(R.string.msgs_help),
                folderTypeLabel = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_folder_type),
                folderTypeHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_type_hint),
                folderTypeInternal = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_type_internal),
                folderTypeSmb = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_type_smb),
                folderTypeSdcard = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_type_sdcard),
                folderTypeUsb = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_type_usb),
                folderTypeZip = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_type_zip),
                cancel = c.getString(R.string.msgs_common_dialog_cancel),
                save = c.getString(R.string.msgs_common_dialog_save),
                smbSearchServer = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_search_remote_server),
                smbServerHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_server),
                smbProtocolLabel = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_hdr),
                smbIpcSigning = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_ipc_signing_enforced),
                smbUseSmb2 = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_use_smb2_negotiation),
                smbPortHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_port),
                smbUsePort = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_use_port_number),
                smbUseUserPass = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_use_user_pass),
                smbUserHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_username),
                smbPassHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_password),
                smbShareList = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_share_list),
                smbShareHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_remote_smb_share),
                keywordInsertDirLabel = c.getString(R.string.msgs_profile_sync_task_dlg_keyword_insert_dir),
                keywordInsertFileLabel = c.getString(R.string.msgs_profile_sync_task_dlg_keyword_insert_file),
                keywordYear = c.getString(R.string.msg_edit_sync_folder_keyword_insert_year),
                keywordMonth = c.getString(R.string.msg_edit_sync_folder_keyword_insert_month),
                keywordDay = c.getString(R.string.msg_edit_sync_folder_keyword_insert_day),
                keywordDayOfYear = c.getString(R.string.msg_edit_sync_folder_keyword_insert_day_of_year),
                keywordWeekNumber = c.getString(R.string.msg_edit_sync_folder_keyword_insert_week_number),
                keywordWeekDay =
                    weekDayLabel(
                        c.getString(R.string.msg_edit_sync_folder_keyword_insert_week_day),
                        "EEE",
                    ),
                keywordWeekDayLong =
                    weekDayLabel(
                        c.getString(R.string.msg_edit_sync_folder_keyword_insert_week_day_long),
                        "EEEE",
                    ),
                useTakenDateTimeKeyword =
                    c.getString(R.string.msgs_profile_sync_task_sync_option_use_taken_date_time_for_directory_keyword),
                dirListButton = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_dirlist),
                directoryHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_directory),
                folderPathHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_path_hint),
                localMountPointLabel = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_local_mount_point),
                selectSdcardButton = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_select_sdcard),
                selectUsbButton = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_select_usb),
                zipUseSdcard = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_use_sdcard),
                zipFileListButton = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_filelist),
                zipFileNameHint = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_filename),
                zipCompLevelTitle = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_title),
                zipEncryptTitle = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_encrypt_title),
                zipPasswordTitle = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_title_zip_password),
                zipConfirmPasswordTitle =
                    c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_title_zip_confirm_password),
                archiveOptionTitle = c.getString(R.string.msgs_sync_folder_archive_option),
                archiveConfirmExif = c.getString(R.string.msgs_sync_folder_archive_confirm_exif_date),
                archiveFileType = c.getString(R.string.msgs_sync_folder_archive_file_type),
                archiveRetentionTitle = c.getString(R.string.msgs_sync_folder_archive_retention_period),
                archiveRenameRule = c.getString(R.string.msgs_sync_folder_archive_rename_rule),
                archiveSeqTitle = c.getString(R.string.msgs_sync_folder_archive_seq_number_title),
                archiveCreateDir = c.getString(R.string.msgs_sync_folder_archive_create_directory),
                archiveOutputImage = c.getString(R.string.msgs_sync_folder_archive_output_image),
                archiveBtnOriginalName = c.getString(R.string.msgs_sync_folder_archive_btn_title_original_name),
                archiveBtnDate = c.getString(R.string.msgs_sync_folder_archive_btn_title_date),
                archiveBtnTime = c.getString(R.string.msgs_sync_folder_archive_btn_title_time),
                archiveBtnYyyymmdd = c.getString(R.string.msgs_sync_folder_archive_btn_title_yyyymmdd),
                archiveBtnHhmmss = c.getString(R.string.msgs_sync_folder_archive_btn_title_hhmmss),
                archiveBtnYear = c.getString(R.string.msgs_sync_folder_archive_btn_title_year),
                archiveBtnMonth = c.getString(R.string.msgs_sync_folder_archive_btn_title_month),
                archiveBtnDay = c.getString(R.string.msgs_sync_folder_archive_btn_title_day),
                specifyHostAddressOrName =
                    c.getString(R.string.msgs_main_sync_profile_dlg_specify_host_address_or_name),
                specifyHostPortNumber = c.getString(R.string.msgs_main_sync_profile_dlg_specify_host_port_number),
                specifyHostUserIdPswd =
                    c.getString(R.string.msgs_main_sync_profile_dlg_specify_host_userid_pswd),
                specifyHostPswd = c.getString(R.string.msgs_main_sync_profile_dlg_specify_host_pswd),
                specifyHostShareName = c.getString(R.string.msgs_main_sync_profile_dlg_specify_host_share_name),
                smbImportFailedAccountName =
                    c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_import_failed_account_name),
                smbImportFailedAccountPassword =
                    c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_import_failed_account_password),
                zipSpecifyFileName = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_specify_zip_file_name),
                zipSpecifyPassword = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_specify_zip_password),
                zipDiffPassword = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_diff_zip_password),
                zipImportFailedZipPassword =
                    c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_import_failed_zip_password),
                sdcardNotMounted = c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_sdcard_not_mounted),
                sdcardNotAuthPressSelect =
                    c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_sdcard_not_auth_press_select_btn),
                usbDriveNotFound = c.getString(R.string.msgs_main_external_usb_drive_not_found_msg),
                usbMountPointNotExists =
                    c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_usb_mount_point_not_exists),
                usbNotAuthPressSelect =
                    c.getString(R.string.msgs_main_sync_profile_dlg_sync_folder_usb_not_auth_press_select_btn),
                warningDirInvalidChar = c.getString(R.string.msgs_profile_sync_task_dlg_dir_name_has_invalid_char),
                warningFileInvalidChar = c.getString(R.string.msgs_profile_sync_task_dlg_file_name_has_invalid_char),
                warningDirLeadingSlash =
                    c.getString(R.string.msgs_profile_sync_task_dlg_file_directory_name_first_char_has_invalid_char),
                smbProtocolOptions =
                    listOf(
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_smb1),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_smb201),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_smb211),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_smb212),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_smb_protocol_smb214),
                    ),
                zipCompLevelOptions =
                    listOf(
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_fastest),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_fast),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_normal),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_maximum),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_comp_level_ultra),
                    ),
                zipEncryptOptions =
                    listOf(
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_encrypt_none),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_encrypt_zip_crypto),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_encrypt_aes128),
                        c.getString(R.string.msgs_profile_edit_sync_folder_dlg_zip_encrypt_aes256),
                    ),
                archiveRetentionOptions =
                    listOf(
                        c.getString(R.string.msgs_sync_folder_archive_period_0_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_7_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_30_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_60_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_90_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_180_days),
                        c.getString(R.string.msgs_sync_folder_archive_period_1_years),
                    ),
                archiveSuffixOptions =
                    listOf(
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_0),
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_2),
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_3),
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_4),
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_5),
                        c.getString(R.string.msgs_sync_folder_archive_suffix_seq_digit_6),
                    ),
            )
    }
}

data class SyncFolderEditData(
    var folderTitle: String = "",
    var folderMaster: Boolean = false,
    var folderType: String = "",
    var folderDirectory: String = "",
    var folderMountPoint: String = "",
    var folderRemoteUser: String = "",
    var folderRemotePswd: String = "",
    var folderRemoteDomain: String = "",
    var folderRemoteAddr: String = "",
    var folderRemoteHost: String = "",
    var folderRemoteShare: String = "",
    var folderRemotePort: String = "",
    var folderSmbProtocol: String = "",
    var folderSmbIpcEnforced: Boolean = true,
    var folderSmbUseSmb2Negotiation: Boolean = false,
    var folderRemoteUsePortNumber: Boolean = false,
    var folderRemoteUseAccountNamePassword: Boolean = false,
    var folderRemoteUsePswd: Boolean = false,
    var folderRemovableUuid: String = "",
    var folderUseTakenDateTimeForDirectoryKeyword: Boolean = false,
    var zipFileUseSdcard: Boolean = false,
    var zipCompLevel: String = "",
    var zipEncMethod: String = "",
    var zipFileName: String = "",
    var zipFilePassword: String = "",
    var zipFileConfirmPassword: String = "",
    var archiveRetentionPeriod: Int = 0,
    var archiveAppendSeqNumber: String = "",
    var archiveFileNameTemplate: String = "",
    var archiveDirectoryNameTemplate: String = "",
    var archiveCreateDirectory: Boolean = false,
    var archiveConfirmExifDate: Boolean = false,
    var archiveRenameWhenArchive: Boolean = false,
    var folderErrorCode: Int = SyncTaskItem.SYNC_FOLDER_ERROR_NO_ERROR,
)

data class SyncFolderEditorEnv(
    var folderTitle: String = "",
    var master: Boolean = false,
    var isArchiveTask: Boolean = false,
    var isMirrorTask: Boolean = false,
    var targetIsZip: Boolean = false,
    var masterFolderType: String = "",
    var internalRoot: String = "",
    var sdcardRoot: String = "",
    var usbRoot: String = "",
    var sdcardDeviceExists: Boolean = true,
    var sdcardRootKnown: Boolean = true,
    var usbDeviceExists: Boolean = true,
    var usbMountPointExists: Boolean = true,
    var usbRootKnown: Boolean = true,
    var isApiAtMost29: Boolean = false,
    var clearSmbCredentialsOnOpen: Boolean = false,
    var archivePreview: String = "",
    var archiveTaskRetention: Int = 0,
    var archiveTaskSuffix: String = "",
    var archiveTaskRename: Boolean = false,
    var archiveTaskConfirmExif: Boolean = false,
    var archiveTaskCreateDir: Boolean = false,
    var archiveTaskFileTemplate: String = "",
    var archiveTaskDirTemplate: String = "",
)

data class SyncFolderEditorFormState(
    val folderType: String = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
    val internalDirectory: String = "",
    val internalMountPoint: String = "",
    val sdcardDirectory: String = "",
    val usbDirectory: String = "",
    val smbDirectory: String = "",
    val useTakenDateTimeKeyword: Boolean = false,
    val smbServer: String = "",
    val smbProtocolIndex: Int = 0,
    val smbIpcSigning: Boolean = true,
    val smbUseSmb2: Boolean = false,
    val smbUsePort: Boolean = false,
    val smbPort: String = "",
    val smbUseUserPass: Boolean = false,
    val smbUser: String = "",
    val smbPassword: String = "",
    val smbShare: String = "",
    val zipUseSdcard: Boolean = false,
    val zipDir: String = "/",
    val zipFileName: String = "",
    val zipCompLevelIndex: Int = SyncTaskItem.ZIP_OPTION_COMP_LEVEL_DEFAULT_ITEM_INDEX,
    val zipEncMethodIndex: Int = SyncTaskItem.ZIP_OPTION_ENCRYPT_DEFAULT_ITEM_INDEX,
    val zipPassword: String = "",
    val zipConfirmPassword: String = "",
    val archiveConfirmExif: Boolean = false,
    val archiveRename: Boolean = false,
    val archiveCreateDir: Boolean = false,
    val archiveFileNameTemplate: String = "",
    val archiveDirTemplate: String = "",
    val archiveRetentionIndex: Int = 0,
    val archiveSuffixIndex: Int = 3,
)

data class SyncFolderEditorUiState(
    val title: String = "",
    val form: SyncFolderEditorFormState = SyncFolderEditorFormState(),
    val folderTypeOptions: List<String> = emptyList(),
    val folderTypeCodes: List<String> = emptyList(),
    val folderTypeIndex: Int = 0,
    val mountPointOptions: List<String> = emptyList(),
    val message: String = "",
    val messageKind: SyncFolderEditorMessageKind = SyncFolderEditorMessageKind.NONE,
    val okEnabled: Boolean = false,
    val dirty: Boolean = false,
    val archivePreview: String = "",
    val showArchivePreview: Boolean = false,
    val showTakenDateTime: Boolean = false,
    val showSmb: Boolean = false,
    val showInternal: Boolean = false,
    val showSdcard: Boolean = false,
    val showUsb: Boolean = false,
    val showZip: Boolean = false,
    val showZipKeywordView: Boolean = false,
    val showArchiveOptions: Boolean = false,
    val showArchiveTemplate: Boolean = false,
    val showArchiveDirTemplate: Boolean = false,
    val showZipPasswordView: Boolean = false,
    val showZipSelectSdcard: Boolean = false,
    val showSdcardSelect: Boolean = false,
    val showUsbSelect: Boolean = false,
    val smbShareEnabled: Boolean = false,
    val smbListDirEnabled: Boolean = false,
    val smbIpcEnabled: Boolean = true,
    val smbUseSmb2Enabled: Boolean = false,
    val sdcardListDirEnabled: Boolean = false,
    val usbListDirEnabled: Boolean = false,
    val zipFileListEnabled: Boolean = false,
)

data class SyncFolderSanitizeResult(
    val value: String,
    val warning: String?,
)

enum class SyncFolderEditorMessageKind {
    NONE,
    VALIDATION,
    RUNTIME,
}

object SyncFolderEditorUiStateMapper {
    const val WARNING_DIR_INVALID_CHAR = "dir_invalid_char"
    const val WARNING_FILE_INVALID_CHAR = "file_invalid_char"
    const val WARNING_DIR_LEADING_SLASH = "dir_leading_slash"

    private val smbProtocols = SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_LIST
    private val zipCompLevels = SyncTaskItem.ZIP_OPTION_COMP_LEVEL_LIST
    private val zipEncMethods = SyncTaskItem.ZIP_OPTION_ENCRYPT_LIST

    private fun removeInvalidDirectoryChars(input: String): String =
        input
            .replace(":", "")
            .replace("\\", "")
            .replace("*", "")
            .replace("?", "")
            .replace("\"", "")
            .replace("<", "")
            .replace(">", "")
            .replace("|", "")

    private fun removeInvalidFileChars(input: String): String = removeInvalidDirectoryChars(input).replace("/", "")

    @JvmStatic
    fun sanitizeDirectoryInput(raw: String): SyncFolderSanitizeResult {
        val cleaned = raw.replace("\n", "")
        val sanitized = removeInvalidDirectoryChars(cleaned)
        if (sanitized != cleaned) return SyncFolderSanitizeResult(sanitized, WARNING_DIR_INVALID_CHAR)
        if (sanitized.startsWith("/")) {
            return SyncFolderSanitizeResult(sanitized.substring(1), WARNING_DIR_LEADING_SLASH)
        }
        return SyncFolderSanitizeResult(sanitized, null)
    }

    @JvmStatic
    fun sanitizeFileNameInput(raw: String): SyncFolderSanitizeResult {
        val cleaned = raw.replace("\n", "")
        val sanitized = removeInvalidFileChars(cleaned)
        if (sanitized != cleaned) return SyncFolderSanitizeResult(sanitized, WARNING_FILE_INVALID_CHAR)
        if (sanitized.startsWith("/")) return SyncFolderSanitizeResult(sanitized.substring(1), WARNING_DIR_LEADING_SLASH)
        return SyncFolderSanitizeResult(sanitized, null)
    }

    @JvmStatic
    fun sanitizeArchiveFileNameTemplateInput(raw: String): SyncFolderSanitizeResult {
        val cleaned = raw.replace("\n", "")
        val sanitized = removeInvalidDirectoryChars(cleaned).replace("/", "")
        if (sanitized != cleaned) return SyncFolderSanitizeResult(sanitized, WARNING_FILE_INVALID_CHAR)
        return SyncFolderSanitizeResult(sanitized, null)
    }

    @JvmStatic
    fun sanitizeArchiveDirNameTemplateInput(raw: String): SyncFolderSanitizeResult {
        val cleaned = raw.replace("\n", "")
        val sanitized = removeInvalidDirectoryChars(cleaned).replace("/", "")
        if (sanitized != cleaned) return SyncFolderSanitizeResult(sanitized, WARNING_DIR_INVALID_CHAR)
        return SyncFolderSanitizeResult(sanitized, null)
    }

    private fun removeRedundantDirectorySeparator(input: String): String {
        var out = input
        while (out.contains("//")) out = out.replace("//", "/")
        return out
    }

    private fun normalizeRelativeDirectory(input: String): String {
        val norm = removeRedundantDirectorySeparator(input.trim())
        return if (norm.startsWith("/")) norm.substring(1) else norm
    }

    private fun protocolCode(index: Int): String = smbProtocols.getOrElse(index) { SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB1 }

    private fun protocolIndex(code: String): Int = smbProtocols.indexOf(code).takeIf { it >= 0 } ?: 0

    private fun zipCompIndex(code: String): Int =
        zipCompLevels.indexOf(code).takeIf { it >= 0 } ?: SyncTaskItem.ZIP_OPTION_COMP_LEVEL_DEFAULT_ITEM_INDEX

    private fun zipEncIndex(code: String): Int =
        zipEncMethods.indexOf(code).takeIf { it >= 0 } ?: SyncTaskItem.ZIP_OPTION_ENCRYPT_DEFAULT_ITEM_INDEX

    private fun zipCompCode(index: Int): String = zipCompLevels.getOrElse(index) { SyncTaskItem.ZIP_OPTION_COMP_LEVEL_DEFAULT }

    private fun zipEncCode(index: Int): String = zipEncMethods.getOrElse(index) { SyncTaskItem.ZIP_OPTION_ENCRYPT_DEFAULT }

    private fun suffixIndexForCode(code: String): Int =
        when (code) {
            "0" -> 0
            "2" -> 1
            "3" -> 2
            "4" -> 3
            "5" -> 4
            "6" -> 5
            else -> 3
        }

    private fun suffixCodeForIndex(index: Int): String =
        when (index) {
            0 -> "0"
            1 -> "2"
            2 -> "3"
            3 -> "4"
            4 -> "5"
            5 -> "6"
            else -> "4"
        }

    @JvmStatic
    fun folderTypeCodes(env: SyncFolderEditorEnv): List<String> {
        if (env.master) {
            if (env.targetIsZip) return listOf(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL)
            return listOf(
                SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
                SyncTaskItem.SYNC_FOLDER_TYPE_SMB,
                SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD,
                SyncTaskItem.SYNC_FOLDER_TYPE_USB,
            )
        }
        val options =
            mutableListOf(
                SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL,
                SyncTaskItem.SYNC_FOLDER_TYPE_SMB,
                SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD,
                SyncTaskItem.SYNC_FOLDER_TYPE_USB,
            )
        if (!env.isArchiveTask && env.masterFolderType == SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL) {
            options.add(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP)
        }
        return options
    }

    private fun folderTypeLabel(
        code: String,
        labels: SyncFolderEditorLabels,
    ): String =
        when (code) {
            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> labels.folderTypeSmb
            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> labels.folderTypeSdcard
            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> labels.folderTypeUsb
            SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> labels.folderTypeZip
            else -> labels.folderTypeInternal
        }

    @JvmStatic
    fun formFromData(
        data: SyncFolderEditData,
        mountPoints: List<String>,
        env: SyncFolderEditorEnv,
    ): SyncFolderEditorFormState {
        val zipRoot = if (data.zipFileUseSdcard) env.sdcardRoot else env.internalRoot
        val zipName = data.zipFileName
        val zipDirRaw: String
        val zipFile: String
        if (zipName.lastIndexOf("/") > 1) {
            zipDirRaw = zipName.substring(0, zipName.lastIndexOf("/"))
            zipFile = zipName.substring(zipName.lastIndexOf("/") + 1)
        } else {
            zipDirRaw = "/"
            zipFile = if (zipName.isNotEmpty()) zipName.substring(1) else ""
        }
        val zipDir = if (zipRoot.isNotEmpty()) zipDirRaw.replace(zipRoot, "") else zipDirRaw
        val server = if (data.folderRemoteAddr.isNotEmpty()) data.folderRemoteAddr else data.folderRemoteHost
        var useUserPass =
            data.folderRemoteUser.isNotEmpty() ||
                data.folderRemotePswd.isNotEmpty() ||
                data.folderErrorCode != SyncTaskItem.SYNC_FOLDER_ERROR_NO_ERROR ||
                data.folderRemoteUseAccountNamePassword
        var user = data.folderRemoteUser
        var password = data.folderRemotePswd
        if (env.clearSmbCredentialsOnOpen && useUserPass) {
            user = ""
            password = ""
        }
        val mountPoint =
            when {
                mountPoints.contains(data.folderMountPoint) -> data.folderMountPoint
                mountPoints.isNotEmpty() -> mountPoints.first()
                else -> data.folderMountPoint
            }
        return SyncFolderEditorFormState(
            folderType = data.folderType,
            internalDirectory = data.folderDirectory,
            internalMountPoint = mountPoint,
            sdcardDirectory = data.folderDirectory,
            usbDirectory = data.folderDirectory,
            smbDirectory = data.folderDirectory,
            useTakenDateTimeKeyword = data.folderUseTakenDateTimeForDirectoryKeyword,
            smbServer = server,
            smbProtocolIndex = protocolIndex(data.folderSmbProtocol),
            smbIpcSigning = data.folderSmbIpcEnforced,
            smbUseSmb2 = data.folderSmbUseSmb2Negotiation,
            smbUsePort = data.folderRemotePort.isNotEmpty() || data.folderRemoteUsePortNumber,
            smbPort = data.folderRemotePort,
            smbUseUserPass = useUserPass,
            smbUser = user,
            smbPassword = password,
            smbShare = data.folderRemoteShare,
            zipUseSdcard = data.zipFileUseSdcard,
            zipDir = zipDir.ifEmpty { "/" },
            zipFileName = zipFile,
            zipCompLevelIndex = zipCompIndex(data.zipCompLevel),
            zipEncMethodIndex = zipEncIndex(data.zipEncMethod),
            zipPassword = data.zipFilePassword,
            zipConfirmPassword = data.zipFileConfirmPassword,
            archiveConfirmExif = data.archiveConfirmExifDate,
            archiveRename = data.archiveRenameWhenArchive,
            archiveCreateDir = data.archiveCreateDirectory,
            archiveFileNameTemplate = data.archiveFileNameTemplate,
            archiveDirTemplate = data.archiveDirectoryNameTemplate,
            archiveRetentionIndex = data.archiveRetentionPeriod.coerceIn(0, 6),
            archiveSuffixIndex = suffixIndexForCode(data.archiveAppendSeqNumber),
        )
    }

    @JvmStatic
    fun toEditData(
        form: SyncFolderEditorFormState,
        original: SyncFolderEditData,
    ): SyncFolderEditData {
        val result = original.copy()
        when (form.folderType) {
            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                result.folderDirectory = normalizeRelativeDirectory(form.internalDirectory)
                result.folderMountPoint = form.internalMountPoint.trim()
                result.folderUseTakenDateTimeForDirectoryKeyword = form.useTakenDateTimeKeyword
                result.folderType = SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL
                applyArchive(form, result)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                result.folderDirectory = normalizeRelativeDirectory(form.sdcardDirectory)
                result.folderUseTakenDateTimeForDirectoryKeyword = form.useTakenDateTimeKeyword
                result.folderType = SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD
                applyArchive(form, result)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                result.folderUseTakenDateTimeForDirectoryKeyword = form.useTakenDateTimeKeyword
                result.folderDirectory = normalizeRelativeDirectory(form.usbDirectory)
                result.folderType = SyncTaskItem.SYNC_FOLDER_TYPE_USB
                applyArchive(form, result)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> {
                result.zipFileUseSdcard = form.zipUseSdcard
                result.zipCompLevel = zipCompCode(form.zipCompLevelIndex)
                result.zipEncMethod = zipEncCode(form.zipEncMethodIndex)
                val dir = form.zipDir.trim()
                val file = form.zipFileName.trim()
                result.zipFileName = if (dir == "/" || dir.isEmpty()) "/$file" else "$dir/$file"
                if (result.zipEncMethod != SyncTaskItem.ZIP_OPTION_ENCRYPT_NONE) {
                    result.zipFilePassword = form.zipPassword
                    result.zipFileConfirmPassword = form.zipConfirmPassword
                } else {
                    result.zipFilePassword = ""
                }
                result.folderType = SyncTaskItem.SYNC_FOLDER_TYPE_ZIP
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                result.folderUseTakenDateTimeForDirectoryKeyword = form.useTakenDateTimeKeyword
                result.folderDirectory = normalizeRelativeDirectory(form.smbDirectory)
                result.folderType = SyncTaskItem.SYNC_FOLDER_TYPE_SMB
                applyArchive(form, result)
                val host = form.smbServer
                if (CommonUtilities.isIpAddressV6(host) || CommonUtilities.isIpAddressV4(host)) {
                    result.folderRemoteAddr = host
                    result.folderRemoteHost = ""
                } else {
                    result.folderRemoteHost = host
                    result.folderRemoteAddr = ""
                }
                result.folderRemoteDomain = ""
                result.folderRemotePort = if (form.smbUsePort) form.smbPort else ""
                if (form.smbUseUserPass) {
                    result.folderRemoteUser = form.smbUser.trim()
                    result.folderRemotePswd = form.smbPassword
                } else {
                    result.folderRemoteUser = ""
                    result.folderRemotePswd = ""
                }
                result.folderRemoteUsePortNumber = form.smbUsePort
                result.folderRemoteUseAccountNamePassword = form.smbUseUserPass
                result.folderRemoteUsePswd = form.smbUseUserPass
                result.folderRemoteShare = form.smbShare.trim()
                result.folderSmbProtocol = protocolCode(form.smbProtocolIndex)
                result.folderSmbIpcEnforced = form.smbIpcSigning
                result.folderSmbUseSmb2Negotiation = form.smbUseSmb2
            }
        }
        return result
    }

    private fun applyArchive(
        form: SyncFolderEditorFormState,
        result: SyncFolderEditData,
    ) {
        result.archiveRetentionPeriod = form.archiveRetentionIndex
        result.archiveAppendSeqNumber = suffixCodeForIndex(form.archiveSuffixIndex)
        result.archiveFileNameTemplate = form.archiveFileNameTemplate
        result.archiveDirectoryNameTemplate = form.archiveDirTemplate
        result.archiveCreateDirectory = form.archiveCreateDir
        result.archiveConfirmExifDate = form.archiveConfirmExif
        result.archiveRenameWhenArchive = form.archiveRename
    }

    @JvmStatic
    fun isSameFolder(
        edited: SyncFolderEditData,
        original: SyncFolderEditData,
    ): Boolean =
        when (edited.folderType) {
            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                edited.folderType == original.folderType &&
                    edited.folderDirectory == original.folderDirectory &&
                    edited.folderUseTakenDateTimeForDirectoryKeyword ==
                    original.folderUseTakenDateTimeForDirectoryKeyword
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                edited.folderType == original.folderType &&
                    edited.folderDirectory == original.folderDirectory &&
                    edited.folderUseTakenDateTimeForDirectoryKeyword ==
                    original.folderUseTakenDateTimeForDirectoryKeyword
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                edited.folderType == original.folderType &&
                    edited.folderDirectory == original.folderDirectory &&
                    edited.folderMountPoint == original.folderMountPoint &&
                    edited.folderUseTakenDateTimeForDirectoryKeyword ==
                    original.folderUseTakenDateTimeForDirectoryKeyword
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                edited.folderType == original.folderType &&
                    edited.folderDirectory == original.folderDirectory &&
                    edited.folderRemoteUser == original.folderRemoteUser &&
                    edited.folderRemotePswd == original.folderRemotePswd &&
                    edited.folderRemoteDomain == original.folderRemoteDomain &&
                    edited.folderRemoteAddr == original.folderRemoteAddr &&
                    edited.folderRemoteHost == original.folderRemoteHost &&
                    edited.folderRemoteShare == original.folderRemoteShare &&
                    edited.folderRemotePort == original.folderRemotePort &&
                    edited.folderSmbProtocol == original.folderSmbProtocol &&
                    edited.folderRemoteUsePswd == original.folderRemoteUsePswd &&
                    edited.folderSmbIpcEnforced == original.folderSmbIpcEnforced &&
                    edited.folderSmbUseSmb2Negotiation == original.folderSmbUseSmb2Negotiation &&
                    edited.folderUseTakenDateTimeForDirectoryKeyword ==
                    original.folderUseTakenDateTimeForDirectoryKeyword
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> {
                edited.folderType == original.folderType &&
                    edited.folderDirectory == original.folderDirectory &&
                    edited.folderMountPoint == original.folderMountPoint &&
                    edited.folderRemovableUuid == original.folderRemovableUuid &&
                    edited.zipFileUseSdcard == original.zipFileUseSdcard &&
                    edited.zipCompLevel == original.zipCompLevel &&
                    edited.zipEncMethod == original.zipEncMethod &&
                    edited.zipFileName == original.zipFileName &&
                    edited.zipFilePassword == original.zipFilePassword
            }

            else -> {
                false
            }
        }

    private fun archiveOptionsChanged(
        form: SyncFolderEditorFormState,
        env: SyncFolderEditorEnv,
    ): Boolean =
        form.archiveRetentionIndex != env.archiveTaskRetention ||
            suffixCodeForIndex(form.archiveSuffixIndex) != env.archiveTaskSuffix ||
            form.archiveRename != env.archiveTaskRename ||
            form.archiveConfirmExif != env.archiveTaskConfirmExif ||
            form.archiveCreateDir != env.archiveTaskCreateDir ||
            form.archiveFileNameTemplate != env.archiveTaskFileTemplate ||
            form.archiveDirTemplate != env.archiveTaskDirTemplate

    private data class ValidationResult(
        val valid: Boolean,
        val message: String = "",
        val smbShareEnabled: Boolean = false,
        val smbListDirEnabled: Boolean = false,
        val zipFileListEnabled: Boolean = false,
        val runtimeMessage: String = "",
    )

    private fun validate(
        selectedCode: String,
        form: SyncFolderEditorFormState,
        env: SyncFolderEditorEnv,
        labels: SyncFolderEditorLabels,
    ): ValidationResult {
        if (selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_SMB) {
            val host = form.smbServer.trim()
            val port = form.smbPort.trim()
            val user = form.smbUser.trim()
            val pswd = form.smbPassword
            val share = form.smbShare.trim()
            if (host.isEmpty()) {
                return ValidationResult(false, labels.specifyHostAddressOrName)
            }
            if (form.smbUsePort && port.isEmpty()) {
                return ValidationResult(false, labels.specifyHostPortNumber)
            }
            if (form.smbUseUserPass) {
                if (user.isEmpty() && pswd.isEmpty()) {
                    return ValidationResult(false, labels.specifyHostUserIdPswd)
                }
                if (user == com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_DECRYPT_FAILED) {
                    return ValidationResult(false, labels.smbImportFailedAccountName)
                }
                if (pswd == com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_DECRYPT_FAILED) {
                    return ValidationResult(false, labels.smbImportFailedAccountPassword)
                }
                if (user.isNotEmpty() && pswd.isEmpty()) {
                    return ValidationResult(false, labels.specifyHostPswd)
                }
            }
            if (share.isEmpty()) {
                return ValidationResult(
                    valid = false,
                    message = labels.specifyHostShareName,
                    smbShareEnabled = true,
                    smbListDirEnabled = false,
                )
            }
            return ValidationResult(
                valid = true,
                smbShareEnabled = true,
                smbListDirEnabled = true,
            )
        }
        if (selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_ZIP) {
            val fileListEnabled =
                if (form.zipUseSdcard && env.isApiAtMost29) env.sdcardRootKnown else true
            var runtimeMessage = ""
            if (form.zipUseSdcard && env.isApiAtMost29 && !env.sdcardRootKnown) {
                runtimeMessage = labels.sdcardNotAuthPressSelect
            }
            if (form.zipFileName.isNotEmpty()) {
                val enc = zipEncCode(form.zipEncMethodIndex)
                if (enc == SyncTaskItem.ZIP_OPTION_ENCRYPT_NONE) {
                    return ValidationResult(
                        valid = true,
                        zipFileListEnabled = fileListEnabled,
                        runtimeMessage = runtimeMessage,
                    )
                }
                if (form.zipPassword.isNotEmpty()) {
                    if (form.zipPassword == com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_DECRYPT_FAILED) {
                        return ValidationResult(
                            valid = false,
                            message = labels.zipImportFailedZipPassword,
                            zipFileListEnabled = fileListEnabled,
                            runtimeMessage = runtimeMessage,
                        )
                    }
                    if (form.zipPassword == form.zipConfirmPassword) {
                        return ValidationResult(
                            valid = true,
                            zipFileListEnabled = fileListEnabled,
                            runtimeMessage = runtimeMessage,
                        )
                    }
                    return ValidationResult(
                        valid = false,
                        message = labels.zipDiffPassword,
                        zipFileListEnabled = fileListEnabled,
                        runtimeMessage = runtimeMessage,
                    )
                }
                return ValidationResult(
                    valid = false,
                    message = labels.zipSpecifyPassword,
                    zipFileListEnabled = fileListEnabled,
                    runtimeMessage = runtimeMessage,
                )
            }
            return ValidationResult(
                valid = false,
                message = labels.zipSpecifyFileName,
                zipFileListEnabled = fileListEnabled,
                runtimeMessage = runtimeMessage,
            )
        }
        return ValidationResult(valid = true, runtimeMessage = "")
    }

    @JvmStatic
    fun buildUiState(
        form: SyncFolderEditorFormState,
        original: SyncFolderEditData,
        env: SyncFolderEditorEnv,
        mountPoints: List<String>,
        labels: SyncFolderEditorLabels,
    ): SyncFolderEditorUiState {
        val codes = folderTypeCodes(env)
        val typeOptions = codes.map { folderTypeLabel(it, labels) }
        val selectedIndex = codes.indexOf(form.folderType).takeIf { it >= 0 } ?: 0
        val selectedCode = codes.getOrElse(selectedIndex) { SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL }
        val effectiveForm = if (form.folderType != selectedCode) form.copy(folderType = selectedCode) else form

        val edited = toEditData(effectiveForm, original)
        val folderSame = isSameFolder(edited, original)
        val archiveChanged = env.isArchiveTask && !env.master && archiveOptionsChanged(effectiveForm, env)
        val dirty = !folderSame || archiveChanged

        val validation = validate(selectedCode, effectiveForm, env, labels)
        val showTakenDateTime = !(env.isMirrorTask || env.master)
        val showSmb = selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_SMB
        val showInternal = selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL
        val showSdcard = selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD
        val showUsb = selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_USB
        val showZip = selectedCode == SyncTaskItem.SYNC_FOLDER_TYPE_ZIP
        val showArchiveOptions = env.isArchiveTask && !env.master

        val protocol = protocolCode(effectiveForm.smbProtocolIndex)
        val smbIpcEnabled = protocol != SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB1
        val smbUseSmb2Enabled =
            protocol == SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB212 ||
                protocol == SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB214

        var runtimeMessage = ""
        var sdcardListDirEnabled = true
        var showSdcardSelect = false
        if (showSdcard) {
            when {
                !env.sdcardDeviceExists -> {
                    runtimeMessage = labels.sdcardNotMounted
                    sdcardListDirEnabled = false
                }

                !env.sdcardRootKnown -> {
                    runtimeMessage =
                        if (!env.isApiAtMost29) labels.sdcardNotMounted else labels.sdcardNotAuthPressSelect
                    sdcardListDirEnabled = false
                    showSdcardSelect = env.isApiAtMost29
                }

                else -> {
                    sdcardListDirEnabled = true
                }
            }
        }
        var usbListDirEnabled = true
        var showUsbSelect = false
        if (showUsb) {
            when {
                !env.usbDeviceExists -> {
                    runtimeMessage = labels.usbDriveNotFound
                    usbListDirEnabled = false
                }

                !env.usbMountPointExists -> {
                    runtimeMessage = labels.usbMountPointNotExists
                    usbListDirEnabled = false
                }

                !env.usbRootKnown -> {
                    runtimeMessage = labels.usbNotAuthPressSelect
                    usbListDirEnabled = false
                    showUsbSelect = true
                }

                else -> {
                    usbListDirEnabled = true
                }
            }
        }
        val showZipSelectSdcard = showZip && effectiveForm.zipUseSdcard && env.isApiAtMost29
        val zipRuntimeMessage =
            if (showZip && effectiveForm.zipUseSdcard && env.isApiAtMost29 && !env.sdcardRootKnown) {
                labels.sdcardNotAuthPressSelect
            } else {
                ""
            }
        val runtimeMessageFinal = runtimeMessage.ifEmpty { zipRuntimeMessage }
        val message = validation.message.ifEmpty { runtimeMessageFinal }
        val messageKind =
            when {
                validation.message.isNotEmpty() -> SyncFolderEditorMessageKind.VALIDATION
                runtimeMessageFinal.isNotEmpty() -> SyncFolderEditorMessageKind.RUNTIME
                else -> SyncFolderEditorMessageKind.NONE
            }
        val okEnabled = validation.valid && dirty
        val showZipPasswordView = zipEncCode(effectiveForm.zipEncMethodIndex) != SyncTaskItem.ZIP_OPTION_ENCRYPT_NONE

        return SyncFolderEditorUiState(
            title = env.folderTitle,
            form = effectiveForm,
            folderTypeOptions = typeOptions,
            folderTypeCodes = codes,
            folderTypeIndex = selectedIndex,
            mountPointOptions = mountPoints,
            message = message,
            messageKind = messageKind,
            okEnabled = okEnabled,
            dirty = dirty,
            archivePreview = if (showArchiveOptions) env.archivePreview else "",
            showArchivePreview = showArchiveOptions && env.archivePreview.isNotEmpty(),
            showTakenDateTime = showTakenDateTime,
            showSmb = showSmb,
            showInternal = showInternal,
            showSdcard = showSdcard,
            showUsb = showUsb,
            showZip = showZip,
            showZipKeywordView = showZip && !env.master,
            showArchiveOptions = showArchiveOptions,
            showArchiveTemplate = showArchiveOptions && effectiveForm.archiveRename,
            showArchiveDirTemplate = showArchiveOptions && effectiveForm.archiveCreateDir,
            showZipPasswordView = showZipPasswordView,
            showZipSelectSdcard = showZipSelectSdcard,
            showSdcardSelect = showSdcardSelect,
            showUsbSelect = showUsbSelect,
            smbShareEnabled = showSmb && validation.smbShareEnabled,
            smbListDirEnabled = showSmb && validation.smbListDirEnabled,
            smbIpcEnabled = smbIpcEnabled,
            smbUseSmb2Enabled = smbUseSmb2Enabled,
            sdcardListDirEnabled = sdcardListDirEnabled,
            usbListDirEnabled = usbListDirEnabled,
            zipFileListEnabled = validation.zipFileListEnabled,
        )
    }

    @JvmStatic
    fun withInternalDirectory(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(internalDirectory = value)

    @JvmStatic
    fun withSdcardDirectory(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(sdcardDirectory = value)

    @JvmStatic
    fun withUsbDirectory(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(usbDirectory = value)

    @JvmStatic
    fun withSmbDirectory(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(smbDirectory = value)

    @JvmStatic
    fun withSmbServer(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(smbServer = value)

    @JvmStatic
    fun withSmbShare(
        form: SyncFolderEditorFormState,
        value: String,
    ): SyncFolderEditorFormState = form.copy(smbShare = value)

    @JvmStatic
    fun withZipPicker(
        form: SyncFolderEditorFormState,
        dir: String,
        file: String,
    ): SyncFolderEditorFormState = form.copy(zipDir = dir, zipFileName = file)
}
