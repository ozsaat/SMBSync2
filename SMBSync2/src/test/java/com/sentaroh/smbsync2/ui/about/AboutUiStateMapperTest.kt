@file:Suppress("ktlint:standard:package-name")

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * phase52 oracle for the Compose About page mapper: version formatting,
 * the phase33 documentation links, every bundled help entry and the
 * conditional utility actions (USB UUID + debug storage).
 */
class AboutUiStateMapperTest {
    private fun labels(): AboutLabels =
        AboutLabels(
            title = "About SMBSync2",
            versionFormat = "Version %1\$s",
            informationTitle = "Information",
            helpTitle = "Help",
            utilitiesTitle = "Utilities",
            close = "Close",
            functions = "Functions",
            functionsAsset = "desc.md",
            privacy = "Privacy",
            privacyAsset = "privacy.md",
            changeLog = "Change log",
            changeLogAsset = "change.md",
            ossNotices = "OSS notices",
            ossNoticesAsset = "oss.md",
            helpTaskTitle = "Task help",
            helpTaskAsset = "task.md",
            helpEditTaskTitle = "Task list help",
            helpEditTaskAsset = "task_list.md",
            helpScheduleTitle = "Schedule help",
            helpScheduleAsset = "schedule.md",
            helpConflictTitle = "Conflict help",
            helpConflictAsset = "conflict.md",
            helpInternalTitle = "Internal help",
            helpInternalAsset = "internal.md",
            helpSdcardTitle = "SD card help",
            helpSdcardAsset = "sdcard.md",
            helpUsbTitle = "USB help",
            helpUsbAsset = "usb.md",
            helpSmbTitle = "SMB help",
            helpSmbAsset = "smb.md",
            helpZipTitle = "ZIP help",
            helpZipAsset = "zip.md",
            utilityBattery = "Battery",
            utilitySystemInfo = "System info",
            utilityDbMaintenance = "DB maintenance",
            utilityUsbUuid = "USB UUID",
            utilitySelectStorage = "Select storage",
        )

    @Test
    fun build_mapsAllDocumentsAndHelpEntries() {
        val state = AboutUiStateMapper.build("3.4.0(295)", labels())
        assertEquals("About SMBSync2", state.title)
        assertEquals("Version 3.4.0(295)", state.versionText)
        assertEquals(
            listOf(
                AboutDocument.FUNCTIONS,
                AboutDocument.PRIVACY,
                AboutDocument.CHANGE_LOG,
                AboutDocument.OSS_NOTICES,
            ),
            state.documents.map { it.document },
        )
        assertEquals(listOf("desc.md", "privacy.md", "change.md", "oss.md"), state.documents.map { it.asset })
        assertEquals(
            listOf(
                AboutHelpTopic.TASK,
                AboutHelpTopic.EDIT_TASK_LIST,
                AboutHelpTopic.SCHEDULE,
                AboutHelpTopic.CONFLICT_POLICY,
                AboutHelpTopic.FOLDER_INTERNAL,
                AboutHelpTopic.FOLDER_SDCARD,
                AboutHelpTopic.FOLDER_USB,
                AboutHelpTopic.FOLDER_SMB,
                AboutHelpTopic.FOLDER_ZIP,
            ),
            state.helpTopics.map { it.topic },
        )
        assertTrue(state.helpTopics.all { it.title.isNotBlank() && it.asset.isNotBlank() })
    }

    @Test
    fun build_hidesOptionalUtilitiesByDefaultAndShowsThemWhenEnabled() {
        val hidden = AboutUiStateMapper.build("v", labels())
        assertEquals(
            listOf(
                AboutUtility.BATTERY_OPTIMIZATION,
                AboutUtility.SYSTEM_INFO,
                AboutUtility.DB_MAINTENANCE,
            ),
            hidden.utilities.map { it.utility },
        )
        assertFalse(hidden.utilities.any { it.utility == AboutUtility.USB_UUID_LIST })
        assertFalse(hidden.utilities.any { it.utility == AboutUtility.SELECT_STORAGE })

        val shown = AboutUiStateMapper.build("v", labels(), usbUuidVisible = true, selectStorageVisible = true)
        assertTrue(shown.utilities.any { it.utility == AboutUtility.USB_UUID_LIST })
        assertTrue(shown.utilities.any { it.utility == AboutUtility.SELECT_STORAGE })
    }

    @Test
    fun formatVersion_normalisesBlankAndNull() {
        assertEquals("", AboutUiStateMapper.formatVersion(null, labels()))
        assertEquals("", AboutUiStateMapper.formatVersion("", labels()))
        assertEquals("Version 1.0", AboutUiStateMapper.formatVersion("1.0", labels()))
    }
}
