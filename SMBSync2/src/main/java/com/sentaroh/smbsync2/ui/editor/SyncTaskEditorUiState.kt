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

package com.sentaroh.smbsync2.ui.editor

import android.content.Context
import androidx.lifecycle.ViewModel
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.android.SMBSync2.SyncTaskItem
import com.sentaroh.android.Utilities.SafManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SyncTaskEditorLabels(
    val help: String,
    val titleAdd: String,
    val titleCopy: String,
    val titleEdit: String,
    val testMode: String,
    val active: String,
    val taskNameHint: String,
    val syncTypeLabel: String,
    val changeMasterTarget: String,
    val masterLabel: String,
    val targetLabel: String,
    val filterTitle: String,
    val fileTypeSpecific: String,
    val fileNameFilterLabel: String,
    val fileTypeAudio: String,
    val fileTypeImage: String,
    val fileTypeVideo: String,
    val fileFilterNotSpecified: String,
    val fileSizeFilterLabel: String,
    val fileSizeSizeHint: String,
    val fileDateFilterLabel: String,
    val fileDateHint: String,
    val subDirectorySpecific: String,
    val directoryNameFilterLabel: String,
    val dirFilterNotSpecified: String,
    val optionsTitle: String,
    val syncWhenCharging: String,
    val masterRootDirFile: String,
    val confirmRequired: String,
    val wifiConditionTitle: String,
    val wifiSpinnerTitle: String,
    val wifiAddressListLabel: String,
    val wifiAddressNotSpecified: String,
    val skipIfSsidInvalid: String,
    val allowGlobalIpAddress: String,
    val syncSubDir: String,
    val syncEmptyDir: String,
    val syncHiddenDir: String,
    val syncHiddenFile: String,
    val processOverride: String,
    val useExtendedFilter1: String,
    val useDirectoryFilterV2: String,
    val deleteFirstWhenMirror: String,
    val ensureTargetExactMirror: String,
    val networkAdvOptions: String,
    val retryIfError: String,
    val useSmallIo: String,
    val doNotUseRename: String,
    val doNotResetFileLastMod: String,
    val useSmbsyncLastMod: String,
    val diffUseFileSize: String,
    val diffFileSizeGtTarget: String,
    val diffUseLastModTime: String,
    val allowanceLastModTime: String,
    val neverOverwriteTargetNewer: String,
    val ignoreDstDifference: String,
    val offsetOfDst: String,
    val ignoreUnusableCharacters: String,
    val ignore0ByteFile: String,
    val maxFileNameLength: String,
    val conflictPolicy: String,
    val removeMasterDirIfEmpty: String,
    val ok: String,
    val cancel: String,
    val sectionBasics: String,
    val sectionFolders: String,
    val sectionAdvanced: String,
    val expandAdvanced: String,
    val collapseAdvanced: String,
    val syncTypeMirror: String,
    val syncTypeCopy: String,
    val syncTypeMove: String,
    val syncTypeArchive: String,
    val syncTypeSync: String,
    val wifiOptions: List<String>,
    val conflictPolicyOptions: List<String>,
    val fileSizeTypeOptions: List<String>,
    val fileSizeUnitOptions: List<String>,
    val fileDateTypeOptions: List<String>,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): SyncTaskEditorLabels =
            SyncTaskEditorLabels(
                help = c.getString(R.string.msgs_help),
                titleAdd = c.getString(R.string.msgs_add_sync_profile),
                titleCopy = c.getString(R.string.msgs_copy_sync_profile),
                titleEdit = c.getString(R.string.msgs_edit_sync_profile),
                testMode = c.getString(R.string.msgs_profile_sync_task_sync_option_test_mode),
                active = c.getString(R.string.msgs_profile_sync_task_dlg_active),
                taskNameHint = c.getString(R.string.msgs_profile_sync_task_dlg_task_name),
                syncTypeLabel = c.getString(R.string.msgs_profile_sync_task_dlg_sync_type),
                changeMasterTarget = c.getString(R.string.msgs_profile_sync_task_dlg_change_master_and_target),
                masterLabel = c.getString(R.string.msgs_profile_sync_task_dlg_master),
                targetLabel = c.getString(R.string.msgs_profile_sync_task_dlg_target),
                filterTitle = c.getString(R.string.msgs_profile_sync_task_filter_title),
                fileTypeSpecific = c.getString(R.string.msgs_profile_sync_task_sync_file_type_specific),
                fileNameFilterLabel = c.getString(R.string.msgs_task_sync_task_sync_file_name_filter),
                fileTypeAudio = c.getString(R.string.msgs_profile_sync_task_sync_file_type_audio),
                fileTypeImage = c.getString(R.string.msgs_profile_sync_task_sync_file_type_image),
                fileTypeVideo = c.getString(R.string.msgs_profile_sync_task_sync_file_type_video),
                fileFilterNotSpecified = c.getString(R.string.msgs_profile_sync_task_dlg_file_filter_not_specified),
                fileSizeFilterLabel = c.getString(R.string.msgs_task_sync_task_sync_file_size_filter),
                fileSizeSizeHint = c.getString(R.string.msgs_task_sync_task_sync_file_size_size_hint),
                fileDateFilterLabel = c.getString(R.string.msgs_task_sync_task_sync_file_date_filter),
                fileDateHint = c.getString(R.string.msgs_task_sync_task_sync_file_date_hint),
                subDirectorySpecific = c.getString(R.string.msgs_profile_sync_task_sync_sub_directory_specific),
                directoryNameFilterLabel = c.getString(R.string.msgs_task_sync_task_sync_directory_name_filter),
                dirFilterNotSpecified = c.getString(R.string.msgs_profile_sync_task_dlg_dir_filter_not_specified),
                optionsTitle = c.getString(R.string.msgs_profile_sync_task_sync_option),
                syncWhenCharging = c.getString(R.string.msgs_profile_sync_task_sync_option_sync_when_charging),
                masterRootDirFile = c.getString(R.string.msgs_profile_sync_task_sync_option_master_root_dir_file),
                confirmRequired = c.getString(R.string.msgs_profile_sync_task_sync_option_confirm_required),
                wifiConditionTitle = c.getString(R.string.msgs_profile_sync_task_sync_option_wifi_condition_title),
                wifiSpinnerTitle = c.getString(R.string.msgs_profile_sync_task_sync_option_spinner_wifi_title),
                wifiAddressListLabel = c.getString(R.string.msgs_profile_sync_task_dlg_wifi_address_list),
                wifiAddressNotSpecified = c.getString(R.string.msgs_filter_list_dlg_not_specified),
                skipIfSsidInvalid = c.getString(R.string.msgs_profile_sync_task_sync_option_ap_list_task_skip_if_ssid_invalid),
                allowGlobalIpAddress = c.getString(R.string.msgs_profile_sync_task_sync_option_sync_allow_global_ip_address),
                syncSubDir = c.getString(R.string.msgs_profile_sync_task_sync_option_sub_dir),
                syncEmptyDir = c.getString(R.string.msgs_profile_sync_task_sync_option_empty_directory),
                syncHiddenDir = c.getString(R.string.msgs_profile_sync_task_sync_option_hidden_directory),
                syncHiddenFile = c.getString(R.string.msgs_profile_sync_task_sync_option_hidden_file),
                processOverride = c.getString(R.string.msgs_profile_sync_task_sync_option_perform_overriden_copy_move),
                useExtendedFilter1 = c.getString(R.string.msgs_profile_sync_task_sync_option_use_extended_filter1),
                useDirectoryFilterV2 = c.getString(R.string.msgs_profile_sync_task_sync_option_use_directory_filter_v2_title),
                deleteFirstWhenMirror = c.getString(R.string.msgs_profile_sync_task_sync_option_delete_first_when_mirror),
                ensureTargetExactMirror = c.getString(R.string.msgs_profile_sync_task_sync_option_ensure_target_is_exact_mirror),
                networkAdvOptions = c.getString(R.string.msgs_profile_sync_task_sync_option_network_adv_options),
                retryIfError = c.getString(R.string.msgs_profile_sync_task_sync_option_retry_if_error_occured),
                useSmallIo = c.getString(R.string.msgs_profile_sync_task_sync_use_small_ioarea),
                doNotUseRename = c.getString(R.string.msgs_profile_sync_task_sync_option_do_mot_use_rename_when_smb_file_write),
                doNotResetFileLastMod = c.getString(R.string.msgs_profile_sync_task_sync_option_not_set_file_last_modified),
                useSmbsyncLastMod = c.getString(R.string.msgs_profile_sync_task_sync_option_last_modified_smbsync),
                diffUseFileSize = c.getString(R.string.msgs_profile_sync_task_sync_option_diff_file_use_file_size),
                diffFileSizeGtTarget = c.getString(R.string.msgs_profile_sync_task_sync_option_diff_file_size_greater_than_target),
                diffUseLastModTime = c.getString(R.string.msgs_profile_sync_task_sync_option_diff_file_use_last_mod_time),
                allowanceLastModTime = c.getString(R.string.msgs_profile_sync_task_sync_option_allowance_last_mod_time),
                neverOverwriteTargetNewer =
                    c.getString(
                        R.string.msgs_profile_sync_task_sync_option_never_overwrite_target_file_if_it_is_newer_than_the_master_file,
                    ),
                ignoreDstDifference = c.getString(R.string.msgs_profile_sync_task_sync_option_diff_file_ignore_dst_difference),
                offsetOfDst = c.getString(R.string.msgs_profile_sync_task_sync_option_offset_of_dst_time_value),
                ignoreUnusableCharacters =
                    c.getString(R.string.msgs_profile_sync_task_sync_option_ignore_unusable_character_used_directory_file_name),
                ignore0ByteFile = c.getString(R.string.msgs_task_sync_task_sync_file_size_ignore_file_size_0_byte_file),
                maxFileNameLength = c.getString(R.string.msgs_task_sync_task_sync_max_file_name_length),
                conflictPolicy = c.getString(R.string.msgs_edit_sync_task_sync_option_conflict_policy),
                removeMasterDirIfEmpty = c.getString(R.string.msgs_profile_sync_task_option_remove_directory_if_empty_when_move),
                ok = c.getString(R.string.msgs_common_dialog_save),
                cancel = c.getString(R.string.msgs_common_dialog_cancel),
                sectionBasics = c.getString(R.string.msgs_profile_sync_task_section_basics),
                sectionFolders = c.getString(R.string.msgs_profile_sync_task_section_folders),
                sectionAdvanced = c.getString(R.string.msgs_profile_sync_task_section_advanced),
                expandAdvanced = c.getString(R.string.msgs_profile_sync_task_expand_advanced),
                collapseAdvanced = c.getString(R.string.msgs_profile_sync_task_collapse_advanced),
                syncTypeMirror = c.getString(R.string.msgs_main_sync_profile_dlg_mirror),
                syncTypeCopy = c.getString(R.string.msgs_main_sync_profile_dlg_copy),
                syncTypeMove = c.getString(R.string.msgs_main_sync_profile_dlg_move),
                syncTypeArchive = c.getString(R.string.msgs_main_sync_profile_dlg_archive),
                syncTypeSync = c.getString(R.string.msgs_main_sync_profile_dlg_sync),
                wifiOptions =
                    listOf(
                        c.getString(R.string.msgs_main_sync_profile_dlg_wifi_option_wifi_off),
                        c.getString(R.string.msgs_main_sync_profile_dlg_wifi_option_wifi_connect_any_ap),
                        c.getString(R.string.msgs_main_sync_profile_dlg_wifi_option_wifi_connect_private_address),
                        c.getString(R.string.msgs_main_sync_profile_dlg_wifi_option_wifi_connect_specific_address),
                    ),
                conflictPolicyOptions =
                    listOf(
                        c.getString(R.string.msgs_edit_sync_task_sync_option_conflict_policy_overwrite),
                        c.getString(R.string.msgs_edit_sync_task_sync_option_conflict_policy_confirm_each),
                        c.getString(R.string.msgs_edit_sync_task_sync_option_conflict_policy_keep_both),
                    ),
                fileSizeTypeOptions =
                    listOf(
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_filter_type_none),
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_filter_type_less_than),
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_filter_type_greater_than),
                    ),
                fileSizeUnitOptions =
                    listOf(
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_unit_byte),
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_unit_kib),
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_unit_mib),
                        c.getString(R.string.msgs_task_sync_task_sync_file_size_unit_gib),
                    ),
                fileDateTypeOptions =
                    listOf(
                        c.getString(R.string.msgs_task_sync_task_sync_file_date_type_none),
                        c.getString(R.string.msgs_task_sync_task_sync_file_date_type_older_than),
                        c.getString(R.string.msgs_task_sync_task_sync_file_date_type_newer_than),
                        c.getString(R.string.msgs_task_sync_task_sync_file_date_type_after_sync_begin_day),
                    ),
            )
    }
}

data class SyncTaskEditorFormState(
    val taskName: String = "",
    val auto: Boolean = true,
    val testMode: Boolean = false,
    val syncTypeIndex: Int = 0,
    val wifiOptionIndex: Int = 0,
    val diffTimeIndex: Int = SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST_DEFAULT_ITEM_INDEX,
    val dstOffsetIndex: Int = SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST_DEFAULT_ITEM_INDEX,
    val conflictPolicyIndex: Int = 0,
    val processRootDirFile: Boolean = true,
    val syncSubDir: Boolean = true,
    val syncEmptyDir: Boolean = true,
    val syncHiddenDir: Boolean = true,
    val syncHiddenFile: Boolean = true,
    val processOverride: Boolean = true,
    val confirmOverride: Boolean = true,
    val deleteFirst: Boolean = false,
    val ensureTargetExactMirror: Boolean = false,
    val useExtendedFilter1: Boolean = false,
    val useDirectoryFilterV2: Boolean = false,
    val doNotResetFileLastMod: Boolean = false,
    val useSmbsyncLastMod: Boolean = false,
    val retryIfError: Boolean = true,
    val useSmallIo: Boolean = false,
    val doNotUseRenameWhenSmbFileWrite: Boolean = false,
    val syncWhenCharging: Boolean = false,
    val skipIfSsidInvalid: Boolean = true,
    val allowGlobalIpAddress: Boolean = true,
    val diffUseFileSize: Boolean = true,
    val diffFileSizeGtTarget: Boolean = false,
    val diffUseLastModTime: Boolean = true,
    val neverOverwriteTargetNewer: Boolean = false,
    val ignoreDstDifference: Boolean = false,
    val ignoreUnusableCharacters: Boolean = false,
    val ignore0ByteFile: Boolean = false,
    val removeMasterDirIfEmpty: Boolean = false,
    val fileTypeSpecific: Boolean = false,
    val fileTypeAudio: Boolean = false,
    val fileTypeImage: Boolean = false,
    val fileTypeVideo: Boolean = false,
    val fileSizeTypeIndex: Int = 0,
    val fileSizeValue: String = "",
    val fileSizeUnitIndex: Int = 0,
    val fileDateTypeIndex: Int = 0,
    val fileDateValue: String = "",
    val dirFilterSpecific: Boolean = false,
    val maxFileNameLengthText: String = "255",
)

enum class SyncTaskEditorField {
    TASK_NAME,
    FOLDERS,
    WIFI,
    FILE_FILTER,
    FILE_SIZE_FILTER,
    FILE_DATE_FILTER,
    DIR_FILTER,
    MAX_FILE_NAME_LENGTH,
}

enum class SyncTaskEditorSection {
    BASICS,
    FOLDERS,
    SYNC_OPTIONS,
    ADVANCED,
}

data class SyncTaskEditorFolderRoots(
    val sdcardRoot: String,
    val usbRoot: String,
    val internalRoot: String,
)

data class SyncTaskEditorFolderDisplay(
    val path: String,
    val iconRes: Int,
    val disabled: Boolean,
)

data class SyncTaskEditorUiState(
    val title: String = "",
    val titleSub: String = "",
    val message: String = "",
    val validationField: SyncTaskEditorField? = null,
    val validationSection: SyncTaskEditorSection? = null,
    val taskNameError: String = "",
    val foldersError: String = "",
    val wifiError: String = "",
    val fileFilterError: String = "",
    val fileSizeError: String = "",
    val fileDateError: String = "",
    val dirFilterError: String = "",
    val maxFileNameLengthError: String = "",
    val advancedError: Boolean = false,
    val okEnabled: Boolean = false,
    val form: SyncTaskEditorFormState = SyncTaskEditorFormState(),
    val syncTypeOptions: List<String> = emptyList(),
    val masterFolder: SyncTaskEditorFolderDisplay = SyncTaskEditorFolderDisplay("", R.drawable.ms_dns, false),
    val targetFolder: SyncTaskEditorFolderDisplay = SyncTaskEditorFolderDisplay("", R.drawable.ms_dns, false),
    val fileFilterInfo: String = "",
    val dirFilterInfo: String = "",
    val wifiAddressInfo: String = "",
    val swapVisible: Boolean = true,
    val swapEnabled: Boolean = true,
    val taskNameVisible: Boolean = true,
    val taskNameEnabled: Boolean = true,
    val autoEnabled: Boolean = true,
    val syncSubDirEnabled: Boolean = true,
    val diffFileSizeGtTargetEnabled: Boolean = true,
    val fileTypeDetailVisible: Boolean = false,
    val dirFilterDetailVisible: Boolean = false,
    val fileSizeValueVisible: Boolean = false,
    val fileDateValueVisible: Boolean = false,
    val wifiConditionVisible: Boolean = false,
    val advancedNetworkVisible: Boolean = false,
    val wifiAddressRowVisible: Boolean = false,
    val skipIfSsidVisible: Boolean = false,
    val allowGlobalIpVisible: Boolean = false,
    val showFileFilterSection: Boolean = true,
    val showProcessOverride: Boolean = true,
    val showUseExtendedFilter1: Boolean = true,
    val showDeleteFirst: Boolean = false,
    val showEnsureTargetExactMirror: Boolean = false,
    val showDoNotReset: Boolean = true,
    val showUseSmbsyncLastMod: Boolean = false,
    val showDiffUseFileSize: Boolean = true,
    val showDiffUseLastModTime: Boolean = true,
    val showDiffTimeDependent: Boolean = true,
    val showNeverOverwrite: Boolean = true,
    val showIgnoreDstDifference: Boolean = true,
    val showOffsetDst: Boolean = false,
    val showIgnoreUnusable: Boolean = true,
    val showIgnore0Byte: Boolean = true,
    val showMaxFileNameLength: Boolean = true,
    val showConflictPolicy: Boolean = true,
    val showRemoveMasterDirIfEmpty: Boolean = false,
)

class SyncTaskEditorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SyncTaskEditorUiState())
    val uiState: StateFlow<SyncTaskEditorUiState> = _uiState.asStateFlow()

    private val _folderEditorState = MutableStateFlow<SyncFolderEditorUiState?>(null)
    val folderEditorState: StateFlow<SyncFolderEditorUiState?> = _folderEditorState.asStateFlow()

    fun publish(state: SyncTaskEditorUiState) {
        _uiState.value = state
    }

    fun publishFolderEditor(state: SyncFolderEditorUiState?) {
        _folderEditorState.value = state
    }
}

object SyncTaskEditorUiStateMapper {
    @JvmStatic
    fun syncTaskTypeForIndex(index: Int): String =
        when (index) {
            0 -> SyncTaskItem.SYNC_TASK_TYPE_MIRROR
            1 -> SyncTaskItem.SYNC_TASK_TYPE_COPY
            2 -> SyncTaskItem.SYNC_TASK_TYPE_MOVE
            3 -> SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE
            4 -> SyncTaskItem.SYNC_TASK_TYPE_SYNC
            else -> SyncTaskItem.SYNC_TASK_TYPE_MIRROR
        }

    @JvmStatic
    fun syncTypeIndexForTask(
        item: SyncTaskItem,
        debug: Boolean,
    ): Int =
        when (item.getSyncTaskType()) {
            SyncTaskItem.SYNC_TASK_TYPE_MIRROR -> 0
            SyncTaskItem.SYNC_TASK_TYPE_COPY -> 1
            SyncTaskItem.SYNC_TASK_TYPE_MOVE -> 2
            SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE -> 3
            SyncTaskItem.SYNC_TASK_TYPE_SYNC -> if (debug) 4 else 0
            else -> 0
        }

    @JvmStatic
    fun wifiIndexForStatus(status: String): Int =
        when (status) {
            SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF -> 0
            SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP -> 1
            SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_AP -> 2
            SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR -> 2
            SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR -> 3
            else -> 0
        }

    @JvmStatic
    fun wifiStatusForIndex(index: Int): String =
        when (index) {
            0 -> SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF
            1 -> SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP
            2 -> SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_PRIVATE_ADDR
            3 -> SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_SPECIFIC_ADDR
            else -> SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP
        }

    @JvmStatic
    fun formFromTaskItem(
        item: SyncTaskItem,
        debug: Boolean,
    ): SyncTaskEditorFormState {
        val processRoot = item.isSyncProcessRootDirFile()
        val fileTypeSpecific =
            item.isSyncFileTypeAudio() ||
                item.isSyncFileTypeImage() ||
                item.isSyncFileTypeVideo() ||
                item.getFileFilter().isNotEmpty() ||
                item.getSyncFilterFileSizeType() != SyncTaskItem.FILTER_FILE_SIZE_TYPE_NONE ||
                item.getSyncFilterFileDateType() != SyncTaskItem.FILTER_FILE_DATE_TYPE_NONE
        val diffTimeIndex =
            indexOfInt(
                SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST,
                item.getSyncOptionDifferentFileAllowableTime(),
                SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST_DEFAULT_ITEM_INDEX,
            )
        val dstOffsetIndex =
            indexOfInt(
                SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST,
                item.getSyncOptionOffsetOfDst(),
                SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST_DEFAULT_ITEM_INDEX,
            )
        val conflictPolicyIndex =
            indexOfString(
                SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_LIST,
                item.getSyncOptionConflictPolicy(),
                0,
            )
        return SyncTaskEditorFormState(
            taskName = item.getSyncTaskName(),
            auto = item.isSyncTaskAuto(),
            testMode = item.isSyncTestMode(),
            syncTypeIndex = syncTypeIndexForTask(item, debug),
            wifiOptionIndex = wifiIndexForStatus(item.getSyncOptionWifiStatusOption()),
            diffTimeIndex = diffTimeIndex,
            dstOffsetIndex = dstOffsetIndex,
            conflictPolicyIndex = conflictPolicyIndex,
            processRootDirFile = processRoot,
            syncSubDir = if (processRoot) item.isSyncOptionSyncSubDirectory() else true,
            syncEmptyDir = item.isSyncOptionSyncEmptyDirectory(),
            syncHiddenDir = item.isSyncOptionSyncHiddenDirectory(),
            syncHiddenFile = item.isSyncOptionSyncHiddenFile(),
            processOverride = item.isSyncOverrideCopyMoveFile(),
            confirmOverride = item.isSyncConfirmOverrideOrDelete(),
            deleteFirst = item.isSyncOptionDeleteFirstWhenMirror(),
            ensureTargetExactMirror = item.isSyncOptionEnsureTargetIsExactMirror(),
            useExtendedFilter1 = item.isSyncOptionUseExtendedDirectoryFilter1(),
            useDirectoryFilterV2 = item.isSyncOptionUseDirectoryFilterV2(),
            doNotResetFileLastMod = item.isSyncDoNotResetFileLastModified(),
            useSmbsyncLastMod = item.isSyncDetectLastModifiedBySmbsync(),
            retryIfError = item.getSyncOptionRetryCount() != "0",
            useSmallIo = item.isSyncOptionUseSmallIoBuffer(),
            doNotUseRenameWhenSmbFileWrite = item.isSyncOptionDoNotUseRenameWhenSmbFileWrite(),
            syncWhenCharging = item.isSyncOptionSyncWhenCharging(),
            skipIfSsidInvalid = item.isSyncOptionTaskSkipIfConnectAnotherWifiSsid(),
            allowGlobalIpAddress = item.isSyncOptionSyncAllowGlobalIpAddress(),
            diffUseFileSize = item.isSyncOptionDifferentFileBySize(),
            diffFileSizeGtTarget = item.isSyncDifferentFileSizeGreaterThanTagetFile(),
            diffUseLastModTime = item.isSyncOptionDifferentFileByTime(),
            neverOverwriteTargetNewer = item.isSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(),
            ignoreDstDifference = item.isSyncOptionIgnoreDstDifference(),
            ignoreUnusableCharacters = item.isSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(),
            ignore0ByteFile = item.isSyncOptionIgnoreFileSize0ByteFile(),
            removeMasterDirIfEmpty = item.isSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(),
            fileTypeSpecific = fileTypeSpecific,
            fileTypeAudio = item.isSyncFileTypeAudio(),
            fileTypeImage = item.isSyncFileTypeImage(),
            fileTypeVideo = item.isSyncFileTypeVideo(),
            fileSizeTypeIndex = indexOfString(SyncTaskItem.syncFilterFileSizeTypeValueArray, item.getSyncFilterFileSizeType(), 0),
            fileSizeValue = item.getSyncFilterFileSizeValue(),
            fileSizeUnitIndex = indexOfString(SyncTaskItem.syncFilterFileSizeUnitValueArray, item.getSyncFilterFileSizeUnit(), 0),
            fileDateTypeIndex = indexOfString(SyncTaskItem.syncFilterFileDateTypeValueArray, item.getSyncFilterFileDateType(), 0),
            fileDateValue = item.getSyncFilterFileDateValue(),
            dirFilterSpecific = item.getDirFilter().isNotEmpty(),
            maxFileNameLengthText = item.getSyncOptionMaxFileNameLength().toString(),
        )
    }

    @JvmStatic
    fun withWifiOptionIndex(
        form: SyncTaskEditorFormState,
        index: Int,
    ): SyncTaskEditorFormState = form.copy(wifiOptionIndex = index)

    @JvmStatic
    fun normalizeForm(
        form: SyncTaskEditorFormState,
        item: SyncTaskItem,
    ): SyncTaskEditorFormState {
        var result = form
        val type = item.getSyncTaskType()
        if (type != SyncTaskItem.SYNC_TASK_TYPE_MOVE && result.removeMasterDirIfEmpty) {
            result = result.copy(removeMasterDirIfEmpty = false)
        }
        if (item.getTargetFolderType() != SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL && result.useSmbsyncLastMod) {
            result = result.copy(useSmbsyncLastMod = false)
        }
        if (type != SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE &&
            result.diffUseFileSize &&
            result.diffFileSizeGtTarget &&
            result.diffUseLastModTime
        ) {
            result = result.copy(diffUseLastModTime = false)
        }
        if (!result.processRootDirFile && !result.syncSubDir) {
            result = result.copy(syncSubDir = true)
        }
        return result
    }

    @JvmStatic
    fun buildTaskItem(
        base: SyncTaskItem,
        form: SyncTaskEditorFormState,
    ): SyncTaskItem {
        val item = base.clone()
        item.setSyncTaskAuto(form.auto)
        item.setSyncTaskName(form.taskName)
        item.setSyncTaskType(syncTaskTypeForIndex(form.syncTypeIndex))
        item.setSyncProcessRootDirFile(form.processRootDirFile)
        item.setSyncOptionSyncSubDirectory(form.syncSubDir)
        item.setSyncOptionSyncEmptyDirectory(form.syncEmptyDir)
        item.setSyncOptionSyncHiddenDirectory(form.syncHiddenDir)
        item.setSyncOptionSyncHiddenFile(form.syncHiddenFile)
        item.setSyncOverrideCopyMoveFile(form.processOverride)
        item.setSyncConfirmOverrideOrDelete(form.confirmOverride)
        item.setSyncOptionDeleteFirstWhenMirror(form.deleteFirst)
        item.setSyncOptionEnsureTargetIsExactMirror(form.ensureTargetExactMirror)
        item.setSyncOptionUseExtendedDirectoryFilter1(form.useExtendedFilter1)
        item.setsyncOptionUseDirectoryFilterV2(form.useDirectoryFilterV2)
        item.setSyncOptionWifiStatusOption(wifiStatusForIndex(form.wifiOptionIndex))
        item.setSyncOptionTaskSkipIfConnectAnotherWifiSsid(form.skipIfSsidInvalid)
        item.setSyncOptionSyncAllowGlobalIpAddress(form.allowGlobalIpAddress)
        item.setSyncOptionSyncWhenCharging(form.syncWhenCharging)
        item.setSyncDoNotResetFileLastModified(form.doNotResetFileLastMod)
        item.setSyncDetectLastModidiedBySmbsync(form.useSmbsyncLastMod)
        item.setSyncOptionRetryCount(if (form.retryIfError) "3" else "0")
        item.setSyncOptionUseSmallIoBuffer(form.useSmallIo)
        item.setSyncTestMode(form.testMode)
        item.setSyncOptionDifferentFileBySize(form.diffUseFileSize)
        item.setSyncDifferentFileSizeGreaterThanTagetFile(form.diffFileSizeGtTarget)
        item.setSyncOptionDifferentFileByTime(form.diffUseLastModTime)
        item.setSyncOptionIgnoreDstDifference(form.ignoreDstDifference)
        if (form.dstOffsetIndex in SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST.indices) {
            item.setSyncOptionOffsetOfDst(SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_LIST[form.dstOffsetIndex])
        }
        item.setSyncOptionNeverOverwriteTargetFileIfItIsNewerThanTheMasterFile(form.neverOverwriteTargetNewer)
        item.setSyncOptionIgnoreDirectoriesOrFilesThatContainUnusableCharacters(form.ignoreUnusableCharacters)
        item.setSyncOptionDoNotUseRenameWhenSmbFileWrite(form.doNotUseRenameWhenSmbFileWrite)
        if (form.diffTimeIndex in SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST.indices) {
            item.setSyncOptionDifferentFileAllowableTime(
                SyncTaskItem.SYNC_FILE_DIFFERENCE_ALLOWABLE_TIME_LIST[form.diffTimeIndex],
            )
        }
        if (!form.fileTypeSpecific) {
            item.getFileFilter().clear()
            item.setSyncFileTypeAudio(false)
            item.setSyncFileTypeImage(false)
            item.setSyncFileTypeVideo(false)
            item.setSyncFilterFileSizeType(SyncTaskItem.FILTER_FILE_SIZE_TYPE_DEFAULT)
            item.setSyncFilterFileDateType(SyncTaskItem.FILTER_FILE_DATE_TYPE_DEFAULT)
        } else {
            item.setSyncFileTypeAudio(form.fileTypeAudio)
            item.setSyncFileTypeImage(form.fileTypeImage)
            item.setSyncFileTypeVideo(form.fileTypeVideo)
            item.setSyncFilterFileSizeType(SyncTaskItem.getSyncFilterFileSizeTypeByIndex(form.fileSizeTypeIndex))
            item.setSyncFilterFileSizeUnit(SyncTaskItem.getSyncFilterFileSizeUnitByIndex(form.fileSizeUnitIndex))
            item.setSyncFilterFileSizeValue(form.fileSizeValue)
            item.setSyncFilterFileDateType(SyncTaskItem.getSyncFilterFileDateTypeByIndex(form.fileDateTypeIndex))
            item.setSyncFilterFileDateValue(form.fileDateValue)
        }
        if (!form.dirFilterSpecific) {
            item.getDirFilter().clear()
        }
        item.setSyncOptionMaxFileNameLength(
            form.maxFileNameLengthText.toIntOrNull() ?: base.getSyncOptionMaxFileNameLength(),
        )
        item.setSyncOptionConflictPolicy(
            SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_LIST.getOrElse(form.conflictPolicyIndex) {
                SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE
            },
        )
        item.setSyncOptionMoveOnlyRemoveMasterDirectoryIfEmpty(form.removeMasterDirIfEmpty)
        item.setSyncOptionIgnoreFileSize0ByteFile(form.ignore0ByteFile)
        return item
    }

    @JvmStatic
    fun formatFilterInfo(
        filterList: List<String>,
        notSpecified: String,
    ): String {
        if (filterList.isEmpty()) return notSpecified
        return filterList.joinToString(" ") { filter ->
            val included = filter.isNotEmpty() && filter.substring(0, 1) == Constants.SMBSYNC2_PROF_FILTER_INCLUDE
            val marker = if (included) "\u2295" else "\u2296"
            marker + filter.substring(1) + ";"
        }
    }

    @JvmStatic
    fun formatWifiAddressInfo(
        addressList: List<String>,
        notSpecified: String,
    ): String =
        if (addressList.isEmpty()) {
            notSpecified
        } else {
            addressList.joinToString(",") { it.substring(1) }
        }

    @JvmStatic
    fun formatMasterDisplay(
        item: SyncTaskItem,
        roots: SyncTaskEditorFolderRoots,
    ): SyncTaskEditorFolderDisplay {
        val dir = directoryWithSlash(item.getMasterDirectoryName())
        return when (item.getMasterFolderType()) {
            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                val path = joinRoot(item.getMasterLocalMountPoint(), dir)
                SyncTaskEditorFolderDisplay(path, R.drawable.ms_smartphone, false)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                val path = joinRoot(roots.sdcardRoot, dir)
                if (roots.sdcardRoot == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_sd_card, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                val path = joinRoot(roots.usbRoot, dir)
                if (roots.usbRoot == SafManager.UNKNOWN_USB_DIRECTORY) {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_usb, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                val host =
                    if (item.getMasterSmbAddr().isEmpty()) {
                        item.getMasterSmbHostName()
                    } else {
                        item.getMasterSmbAddr()
                    }
                val path = "smb://" + host + "/" + item.getMasterSmbShareName() + if (dir.isEmpty()) "" else "/" + dir
                SyncTaskEditorFolderDisplay(path, R.drawable.ms_dns, false)
            }

            else -> {
                SyncTaskEditorFolderDisplay("", R.drawable.ms_dns, false)
            }
        }
    }

    @JvmStatic
    fun formatTargetDisplay(
        item: SyncTaskItem,
        roots: SyncTaskEditorFolderRoots,
    ): SyncTaskEditorFolderDisplay {
        val dir = directoryWithSlash(item.getTargetDirectoryName())
        return when (item.getTargetFolderType()) {
            SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL -> {
                val path = joinRoot(item.getTargetLocalMountPoint(), dir)
                SyncTaskEditorFolderDisplay(path, R.drawable.ms_smartphone, false)
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD -> {
                val path = joinRoot(roots.sdcardRoot, dir)
                if (roots.sdcardRoot == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_sd_card, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_USB -> {
                val path = joinRoot(roots.usbRoot, dir)
                if (roots.usbRoot == SafManager.UNKNOWN_USB_DIRECTORY) {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_usb, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_ZIP -> {
                val path =
                    if (item.isTargetZipUseExternalSdcard()) {
                        roots.sdcardRoot + item.getTargetZipOutputFileName()
                    } else {
                        roots.internalRoot + item.getTargetZipOutputFileName()
                    }
                if (item.isTargetZipUseExternalSdcard() && roots.sdcardRoot == SafManager.UNKNOWN_SDCARD_DIRECTORY) {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_block, true)
                } else {
                    SyncTaskEditorFolderDisplay(path, R.drawable.ms_archive, false)
                }
            }

            SyncTaskItem.SYNC_FOLDER_TYPE_SMB -> {
                val host =
                    if (item.getTargetSmbAddr().isEmpty()) {
                        item.getTargetSmbHostName()
                    } else {
                        item.getTargetSmbAddr()
                    }
                val path = "smb://" + host + "/" + item.getTargetSmbShareName() + if (dir.isEmpty()) "" else "/" + dir
                SyncTaskEditorFolderDisplay(path, R.drawable.ms_dns, false)
            }

            else -> {
                SyncTaskEditorFolderDisplay("", R.drawable.ms_dns, false)
            }
        }
    }

    @JvmStatic
    fun syncTypeOptions(
        labels: SyncTaskEditorLabels,
        debug: Boolean,
    ): List<String> =
        buildList {
            add(labels.syncTypeMirror)
            add(labels.syncTypeCopy)
            add(labels.syncTypeMove)
            add(labels.syncTypeArchive)
            if (debug) add(labels.syncTypeSync)
        }

    @JvmStatic
    fun sectionForValidationField(field: SyncTaskEditorField?): SyncTaskEditorSection? =
        when (field) {
            SyncTaskEditorField.TASK_NAME -> SyncTaskEditorSection.BASICS

            SyncTaskEditorField.FOLDERS -> SyncTaskEditorSection.FOLDERS

            SyncTaskEditorField.WIFI,
            SyncTaskEditorField.FILE_FILTER,
            SyncTaskEditorField.FILE_SIZE_FILTER,
            SyncTaskEditorField.FILE_DATE_FILTER,
            SyncTaskEditorField.DIR_FILTER,
            -> SyncTaskEditorSection.SYNC_OPTIONS

            SyncTaskEditorField.MAX_FILE_NAME_LENGTH -> SyncTaskEditorSection.ADVANCED

            null -> null
        }

    @JvmStatic
    fun buildUiState(
        form: SyncTaskEditorFormState,
        item: SyncTaskItem,
        labels: SyncTaskEditorLabels,
        opType: String,
        message: String,
        okEnabled: Boolean,
        roots: SyncTaskEditorFolderRoots,
        debug: Boolean,
        validationField: SyncTaskEditorField? = null,
    ): SyncTaskEditorUiState {
        val normalized = normalizeForm(form, item)
        val type = item.getSyncTaskType()
        val archive = type == SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE
        val move = type == SyncTaskItem.SYNC_TASK_TYPE_MOVE
        val mirror = type == SyncTaskItem.SYNC_TASK_TYPE_MIRROR
        val targetInternal = item.getTargetFolderType() == SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL
        val targetZip = item.getTargetFolderType() == SyncTaskItem.SYNC_FOLDER_TYPE_ZIP
        val anySmb =
            item.getMasterFolderType() == SyncTaskItem.SYNC_FOLDER_TYPE_SMB ||
                item.getTargetFolderType() == SyncTaskItem.SYNC_FOLDER_TYPE_SMB
        val diffGtTarget = !archive && normalized.diffUseFileSize && normalized.diffFileSizeGtTarget
        val showDiffTimeDependent = !archive && !diffGtTarget && normalized.diffUseLastModTime
        val title =
            when (opType) {
                "ADD" -> labels.titleAdd
                "COPY" -> labels.titleCopy
                "EDIT" -> labels.titleEdit
                else -> ""
            }
        val titleSub =
            if (opType == "ADD") {
                ""
            } else {
                " (" + item.getSyncTaskName() + ")"
            }
        val wifiAddressRowVisible = anySmb && normalized.wifiOptionIndex == 3
        val validationSection = sectionForValidationField(validationField)
        return SyncTaskEditorUiState(
            title = title,
            titleSub = titleSub,
            message = message,
            validationField = validationField,
            validationSection = validationSection,
            taskNameError = if (validationField == SyncTaskEditorField.TASK_NAME) message else "",
            foldersError = if (validationField == SyncTaskEditorField.FOLDERS) message else "",
            wifiError = if (validationField == SyncTaskEditorField.WIFI) message else "",
            fileFilterError = if (validationField == SyncTaskEditorField.FILE_FILTER) message else "",
            fileSizeError = if (validationField == SyncTaskEditorField.FILE_SIZE_FILTER) message else "",
            fileDateError = if (validationField == SyncTaskEditorField.FILE_DATE_FILTER) message else "",
            dirFilterError = if (validationField == SyncTaskEditorField.DIR_FILTER) message else "",
            maxFileNameLengthError = if (validationField == SyncTaskEditorField.MAX_FILE_NAME_LENGTH) message else "",
            advancedError = validationSection == SyncTaskEditorSection.ADVANCED,
            okEnabled = okEnabled,
            form = normalized,
            syncTypeOptions = syncTypeOptions(labels, debug),
            masterFolder = formatMasterDisplay(item, roots),
            targetFolder = formatTargetDisplay(item, roots),
            fileFilterInfo = formatFilterInfo(item.getFileFilter(), labels.fileFilterNotSpecified),
            dirFilterInfo = formatFilterInfo(item.getDirFilter(), labels.dirFilterNotSpecified),
            wifiAddressInfo = formatWifiAddressInfo(item.getSyncOptionWifiConnectedAddressWhiteList(), labels.wifiAddressNotSpecified),
            swapVisible = type != SyncTaskItem.SYNC_TASK_TYPE_SYNC,
            swapEnabled = !targetZip,
            taskNameVisible = opType != "EDIT",
            taskNameEnabled = opType != "EDIT",
            autoEnabled = !normalized.testMode,
            syncSubDirEnabled = normalized.processRootDirFile,
            diffFileSizeGtTargetEnabled = normalized.diffUseFileSize,
            fileTypeDetailVisible = !archive && normalized.fileTypeSpecific,
            dirFilterDetailVisible = normalized.dirFilterSpecific,
            fileSizeValueVisible = normalized.fileSizeTypeIndex != 0,
            fileDateValueVisible = normalized.fileDateTypeIndex != 0 && normalized.fileDateTypeIndex != 3,
            wifiConditionVisible = anySmb,
            advancedNetworkVisible = anySmb,
            wifiAddressRowVisible = wifiAddressRowVisible,
            skipIfSsidVisible = wifiAddressRowVisible,
            allowGlobalIpVisible = anySmb && normalized.wifiOptionIndex != 2,
            showFileFilterSection = !archive,
            showProcessOverride = !archive,
            showUseExtendedFilter1 = !normalized.useDirectoryFilterV2,
            showDeleteFirst = mirror,
            showEnsureTargetExactMirror = mirror,
            showDoNotReset = !archive && !targetZip,
            showUseSmbsyncLastMod = !archive && targetInternal && !diffGtTarget,
            showDiffUseFileSize = !archive,
            showDiffUseLastModTime = !archive && !diffGtTarget,
            showDiffTimeDependent = showDiffTimeDependent,
            showNeverOverwrite = showDiffTimeDependent,
            showIgnoreDstDifference = showDiffTimeDependent,
            showOffsetDst = showDiffTimeDependent && normalized.ignoreDstDifference,
            showIgnoreUnusable = true,
            showIgnore0Byte = true,
            showMaxFileNameLength = true,
            showConflictPolicy = !archive,
            showRemoveMasterDirIfEmpty = move,
        )
    }

    private fun directoryWithSlash(dir: String): String = if (dir.startsWith("/")) dir.substring(1) else dir

    private fun joinRoot(
        root: String,
        dir: String,
    ): String = if (dir.isEmpty()) root else root + "/" + dir

    private fun indexOfInt(
        values: IntArray,
        value: Int,
        fallback: Int,
    ): Int {
        val index = values.indexOf(value)
        return if (index >= 0) index else fallback
    }

    private fun indexOfString(
        values: Array<String>,
        value: String?,
        fallback: Int,
    ): Int {
        val index = values.indexOf(value)
        return if (index >= 0) index else fallback
    }
}
