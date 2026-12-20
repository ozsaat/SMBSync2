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

package com.sentaroh.smbsync2.ui.about

import android.content.Context
import com.sentaroh.android.SMBSync2.R

/**
 * phase52: the Compose About page offers the same local documentation
 * links as the retired about_dialog WebView (phase33 assets) plus local
 * bundled help topics and the existing utilities actions.
 */
enum class AboutDocument {
    FUNCTIONS,
    PRIVACY,
    CHANGE_LOG,
    OSS_NOTICES,
}

enum class AboutHelpTopic {
    TASK,
    EDIT_TASK_LIST,
    SCHEDULE,
    CONFLICT_POLICY,
    FOLDER_INTERNAL,
    FOLDER_SDCARD,
    FOLDER_USB,
    FOLDER_SMB,
    FOLDER_ZIP,
}

enum class AboutUtility {
    BATTERY_OPTIMIZATION,
    SYSTEM_INFO,
    DB_MAINTENANCE,
    USB_UUID_LIST,
    SELECT_STORAGE,
}

data class AboutDocumentState(
    val document: AboutDocument,
    val title: String,
    val asset: String,
)

data class AboutHelpState(
    val topic: AboutHelpTopic,
    val title: String,
    val asset: String,
)

data class AboutUtilityState(
    val utility: AboutUtility,
    val label: String,
)

data class AboutLabels(
    val title: String,
    val versionFormat: String,
    val informationTitle: String,
    val helpTitle: String,
    val utilitiesTitle: String,
    val close: String,
    val functions: String,
    val functionsAsset: String,
    val privacy: String,
    val privacyAsset: String,
    val changeLog: String,
    val changeLogAsset: String,
    val ossNotices: String,
    val ossNoticesAsset: String,
    val helpTaskTitle: String,
    val helpTaskAsset: String,
    val helpEditTaskTitle: String,
    val helpEditTaskAsset: String,
    val helpScheduleTitle: String,
    val helpScheduleAsset: String,
    val helpConflictTitle: String,
    val helpConflictAsset: String,
    val helpInternalTitle: String,
    val helpInternalAsset: String,
    val helpSdcardTitle: String,
    val helpSdcardAsset: String,
    val helpUsbTitle: String,
    val helpUsbAsset: String,
    val helpSmbTitle: String,
    val helpSmbAsset: String,
    val helpZipTitle: String,
    val helpZipAsset: String,
    val utilityBattery: String,
    val utilitySystemInfo: String,
    val utilityDbMaintenance: String,
    val utilityUsbUuid: String,
    val utilitySelectStorage: String,
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): AboutLabels =
            AboutLabels(
                title = c.getString(R.string.msgs_dlg_title_about),
                versionFormat = c.getString(R.string.msgs_about_version_format),
                informationTitle = c.getString(R.string.msgs_about_dlg_information_title),
                helpTitle = c.getString(R.string.msgs_help),
                utilitiesTitle = c.getString(R.string.msgs_about_dlg_utils_btn),
                close = c.getString(R.string.msgs_common_dialog_close),
                functions = c.getString(R.string.msgs_about_dlg_func_btn),
                functionsAsset = c.getString(R.string.msgs_dlg_title_about_func_desc),
                privacy = c.getString(R.string.msgs_about_dlg_privacy_btn),
                privacyAsset = c.getString(R.string.msgs_dlg_title_about_privacy_desc),
                changeLog = c.getString(R.string.msgs_about_dlg_change_btn),
                changeLogAsset = c.getString(R.string.msgs_dlg_title_about_change_desc),
                ossNotices = c.getString(R.string.msgs_about_dlg_oss_btn),
                ossNoticesAsset = c.getString(R.string.msgs_dlg_title_about_oss_desc),
                helpTaskTitle = c.getString(R.string.msgs_help_sync_task_title),
                helpTaskAsset = c.getString(R.string.msgs_help_sync_task_file),
                helpEditTaskTitle = c.getString(R.string.msgs_edit_sync_task_list_help_title),
                helpEditTaskAsset = c.getString(R.string.msgs_edit_sync_task_list_help_file),
                helpScheduleTitle = c.getString(R.string.msgs_help_schedule_title),
                helpScheduleAsset = c.getString(R.string.msgs_help_schedule_file),
                helpConflictTitle = c.getString(R.string.msgs_help_sync_conflict_policy_title),
                helpConflictAsset = c.getString(R.string.msgs_help_sync_conflict_policy_file),
                helpInternalTitle = c.getString(R.string.msgs_help_sync_folder_internal_title),
                helpInternalAsset = c.getString(R.string.msgs_help_sync_folder_internal_file),
                helpSdcardTitle = c.getString(R.string.msgs_help_sync_folder_sdcard_title),
                helpSdcardAsset = c.getString(R.string.msgs_help_sync_folder_sdcard_file),
                helpUsbTitle = c.getString(R.string.msgs_help_sync_folder_usb_title),
                helpUsbAsset = c.getString(R.string.msgs_help_sync_folder_usb_file),
                helpSmbTitle = c.getString(R.string.msgs_help_sync_folder_smb_title),
                helpSmbAsset = c.getString(R.string.msgs_help_sync_folder_smb_file),
                helpZipTitle = c.getString(R.string.msgs_help_sync_folder_zip_title),
                helpZipAsset = c.getString(R.string.msgs_help_sync_folder_zip_file),
                utilityBattery = c.getString(R.string.msgs_menu_show_battery_optimization_screen),
                utilitySystemInfo = c.getString(R.string.msgs_menu_list_storage_info),
                utilityDbMaintenance = c.getString(R.string.msgs_menu_housekeep),
                utilityUsbUuid = c.getString(R.string.msgs_edit_usb_uuid_menu_tittle),
                utilitySelectStorage = c.getString(R.string.msgs_profile_edit_sync_folder_dlg_select_sdcard),
            )
    }
}

data class AboutUiState(
    val title: String,
    val versionText: String,
    val informationTitle: String,
    val helpTitle: String,
    val utilitiesTitle: String,
    val closeLabel: String,
    val documents: List<AboutDocumentState>,
    val helpTopics: List<AboutHelpState>,
    val utilities: List<AboutUtilityState>,
)

object AboutUiStateMapper {
    @JvmStatic
    fun formatVersion(
        version: String?,
        labels: AboutLabels,
    ): String = if (version.isNullOrEmpty()) "" else String.format(labels.versionFormat, version)

    @JvmStatic
    @JvmOverloads
    fun build(
        version: String?,
        labels: AboutLabels,
        usbUuidVisible: Boolean = false,
        selectStorageVisible: Boolean = false,
    ): AboutUiState {
        val documents =
            listOf(
                AboutDocumentState(AboutDocument.FUNCTIONS, labels.functions, labels.functionsAsset),
                AboutDocumentState(AboutDocument.PRIVACY, labels.privacy, labels.privacyAsset),
                AboutDocumentState(AboutDocument.CHANGE_LOG, labels.changeLog, labels.changeLogAsset),
                AboutDocumentState(AboutDocument.OSS_NOTICES, labels.ossNotices, labels.ossNoticesAsset),
            )
        val helpTopics =
            listOf(
                AboutHelpState(AboutHelpTopic.TASK, labels.helpTaskTitle, labels.helpTaskAsset),
                AboutHelpState(AboutHelpTopic.EDIT_TASK_LIST, labels.helpEditTaskTitle, labels.helpEditTaskAsset),
                AboutHelpState(AboutHelpTopic.SCHEDULE, labels.helpScheduleTitle, labels.helpScheduleAsset),
                AboutHelpState(AboutHelpTopic.CONFLICT_POLICY, labels.helpConflictTitle, labels.helpConflictAsset),
                AboutHelpState(AboutHelpTopic.FOLDER_INTERNAL, labels.helpInternalTitle, labels.helpInternalAsset),
                AboutHelpState(AboutHelpTopic.FOLDER_SDCARD, labels.helpSdcardTitle, labels.helpSdcardAsset),
                AboutHelpState(AboutHelpTopic.FOLDER_USB, labels.helpUsbTitle, labels.helpUsbAsset),
                AboutHelpState(AboutHelpTopic.FOLDER_SMB, labels.helpSmbTitle, labels.helpSmbAsset),
                AboutHelpState(AboutHelpTopic.FOLDER_ZIP, labels.helpZipTitle, labels.helpZipAsset),
            )
        val utilities = ArrayList<AboutUtilityState>()
        utilities.add(AboutUtilityState(AboutUtility.BATTERY_OPTIMIZATION, labels.utilityBattery))
        utilities.add(AboutUtilityState(AboutUtility.SYSTEM_INFO, labels.utilitySystemInfo))
        utilities.add(AboutUtilityState(AboutUtility.DB_MAINTENANCE, labels.utilityDbMaintenance))
        if (usbUuidVisible) {
            utilities.add(AboutUtilityState(AboutUtility.USB_UUID_LIST, labels.utilityUsbUuid))
        }
        if (selectStorageVisible) {
            utilities.add(AboutUtilityState(AboutUtility.SELECT_STORAGE, labels.utilitySelectStorage))
        }
        return AboutUiState(
            title = labels.title,
            versionText = formatVersion(version, labels),
            informationTitle = labels.informationTitle,
            helpTitle = labels.helpTitle,
            utilitiesTitle = labels.utilitiesTitle,
            closeLabel = labels.close,
            documents = documents,
            helpTopics = helpTopics,
            utilities = utilities,
        )
    }
}
