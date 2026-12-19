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
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.ui.settings

import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.GlobalParameters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat

/**
 * phase39b oracle for the Compose settings mapper: pins the legacy
 * SettingsFragment summary/enable-gate rules (notification/ringtone/
 * vibrate variants, LM-compatibility extended-security lockout,
 * portrait/tablet exclusion, security composite summary, week-number
 * live summary, language codec labelling, mgt-dir external-storage gate).
 */
class SettingsUiStateMapperTest {
    private fun labels(): SettingsLabels =
        SettingsLabels(
            ringtoneAlways = "ringtone-always",
            ringtoneError = "ringtone-error",
            ringtoneSuccess = "ringtone-success",
            ringtoneNo = "ringtone-no",
            vibrateAlways = "vibrate-always",
            vibrateError = "vibrate-error",
            vibrateSuccess = "vibrate-success",
            vibrateNo = "vibrate-no",
            notifyAlways = "notify-always",
            notifyError = "notify-error",
            notifySuccess = "notify-success",
            notifyNo = "notify-no",
            conflictSummaryFormat = "limit=%s",
            logFileMaxSummaryFormat = "max=%s",
            weekNumberEntries = listOf("wk-default", "wk-usa", "wk-iso", "wk-me"),
            weekNumberCurrentDateFormat = "date=%1\$s week=%2\$s",
            themeEntries = listOf("theme-std", "theme-light", "theme-black"),
            fontScaleEntries = listOf("font-s", "font-n", "font-l", "font-xl"),
            logLevelEntries = listOf("log-0", "log-1", "log-2", "log-3"),
            languageEntries = listOf("System default", "English (en)", "Français (fr)", "日本語 (ja)"),
            languageValues = listOf("0", "en", "fr", "ja"),
            securityNotCreated = "pw-none",
            securityCreated = "pw-created",
            securityUseAuthTimeout = "pw-timeout",
            securityUseAppStartup = "pw-startup",
            securityUseEditTask = "pw-edit",
            securityUseExportTask = "pw-export",
            securityInitSmbAccount = "pw-smb",
        )

    @Test
    fun notificationSummaries_mapEveryVariantWithFallback() {
        val l = labels()
        assertEquals("ringtone-always", SettingsUiStateMapper.ringtoneSummary(Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ALWAYS, l))
        assertEquals("ringtone-error", SettingsUiStateMapper.ringtoneSummary(Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ERROR, l))
        assertEquals("ringtone-success", SettingsUiStateMapper.ringtoneSummary(Constants.SMBSYNC2_RINGTONE_NOTIFICATION_SUCCESS, l))
        assertEquals("ringtone-no", SettingsUiStateMapper.ringtoneSummary("0", l))
        assertEquals("ringtone-no", SettingsUiStateMapper.ringtoneSummary("garbage", l))
        assertEquals("vibrate-always", SettingsUiStateMapper.vibrateSummary(Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ALWAYS, l))
        assertEquals("vibrate-error", SettingsUiStateMapper.vibrateSummary(Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ERROR, l))
        assertEquals("vibrate-success", SettingsUiStateMapper.vibrateSummary(Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_SUCCESS, l))
        assertEquals("vibrate-no", SettingsUiStateMapper.vibrateSummary("unknown", l))
        assertEquals(
            "notify-always",
            SettingsUiStateMapper.notificationSummary(Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS, l),
        )
        assertEquals(
            "notify-error",
            SettingsUiStateMapper.notificationSummary(Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ERROR, l),
        )
        assertEquals(
            "notify-success",
            SettingsUiStateMapper.notificationSummary(Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_SUCCESS, l),
        )
        assertEquals("notify-no", SettingsUiStateMapper.notificationSummary("unknown", l))
    }

    @Test
    fun securitySummary_notCreatedOrCompositeCreatedLines() {
        val l = labels()
        assertEquals("pw-none", SettingsUiStateMapper.securitySummary(SettingsValues(), l))
        val created =
            SettingsValues(
                securityApplicationPasswordHash = "hash",
                securityUseAuthTimeout = true,
                securityUseAppStartup = false,
                securityUseEditTask = true,
                securityUseExportTask = false,
                securityInitSmbAccount = true,
            )
        assertEquals(
            "-pw-created\n-pw-timeout\n-pw-edit\n-pw-smb",
            SettingsUiStateMapper.securitySummary(created, l),
        )
    }

    @Test
    fun languageSummary_normalisesLegacyIndexAndCode() {
        val l = labels()
        assertEquals("English (en)", SettingsUiStateMapper.languageSummary("1", l))
        assertEquals("Français (fr)", SettingsUiStateMapper.languageSummary("fr", l))
        assertEquals("System default", SettingsUiStateMapper.languageSummary("0", l))
        assertEquals("System default", SettingsUiStateMapper.languageSummary("unknown", l))
    }

    @Test
    fun weekNumberSummary_computesLabelAndCurrentWeek() {
        val l = labels()
        val now = 1_700_000_000_000L
        val expectedDate = SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(now)
        val expectedWeek = GlobalParameters.getWeekNumber(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO, now).toString()
        assertEquals(
            "wk-iso\ndate=$expectedDate week=$expectedWeek",
            SettingsUiStateMapper.weekNumberSummary(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO, now, l),
        )
        assertEquals(
            "wk-default\ndate=$expectedDate week=" +
                GlobalParameters.getWeekNumber(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_DEFAULT, now).toString(),
            SettingsUiStateMapper.weekNumberSummary(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_DEFAULT, now, l),
        )
    }

    @Test
    fun buildState_rootCategoriesAndDynamicRows() {
        val l = labels()
        val values =
            SettingsValues(
                noCompressFileType = "zip",
                mgtDir = "/storage/emulated/0/SMBSync2",
                externalStorageAvailable = false,
                conflictBulkCollisionLimit = "-5",
                screenTheme = "2",
                screenThemeLanguage = "ja",
                displayFontScaleFactor = "3",
                deviceOrientationPortrait = true,
                deviceOrientationLandscapeTablet = true,
                notificationMessageWhenSyncEnded = "2",
                playbackRingtoneWhenSyncEnded = "3",
                vibrateWhenSyncEnded = "1",
                logLevel = "2",
                logFileMaxCount = "20",
                securityApplicationPasswordHash = "",
            )
        val state = SettingsUiStateMapper.buildState(values, l, advanced = false, nowMillis = 1_700_000_000_000L)
        assertFalse(state.advanced)
        assertEquals(
            listOf(
                SettingsCategory.SYNC,
                SettingsCategory.UI,
                SettingsCategory.NOTIFICATION,
                SettingsCategory.SMB,
                SettingsCategory.LOG,
                SettingsCategory.SECURITY,
            ),
            state.categories.map { it.category },
        )
        val rows = state.categories.flatMap { it.rows }.associateBy { it.entry }
        assertEquals("zip", rows[SettingsEntry.NO_COMPRESS_FILE_TYPE]?.summary)
        assertEquals("/storage/emulated/0/SMBSync2", rows[SettingsEntry.MGT_DIR]?.summary)
        assertFalse(rows[SettingsEntry.MGT_DIR]?.enabled ?: true)
        assertEquals("limit=0", rows[SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT]?.summary)
        assertEquals("theme-black", rows[SettingsEntry.SCREEN_THEME]?.summary)
        assertEquals("日本語 (ja)", rows[SettingsEntry.SCREEN_THEME_LANGUAGE]?.summary)
        assertEquals("font-xl", rows[SettingsEntry.DISPLAY_FONT_SCALE_FACTOR]?.summary)
        assertTrue(rows[SettingsEntry.DEVICE_ORIENTATION_PORTRAIT]?.checked ?: false)
        assertFalse(rows[SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET]?.enabled ?: true)
        assertEquals("notify-success", rows[SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED]?.summary)
        assertEquals("ringtone-error", rows[SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED]?.summary)
        assertEquals("vibrate-always", rows[SettingsEntry.VIBRATE_WHEN_SYNC_ENDED]?.summary)
        assertEquals("log-2", rows[SettingsEntry.LOG_LEVEL]?.summary)
        assertEquals("max=20", rows[SettingsEntry.LOG_FILE_MAX_COUNT]?.summary)
        assertEquals("pw-none", rows[SettingsEntry.SECURITY_APPLICATION_PASSWORD]?.summary)
        assertNull(rows[SettingsEntry.SMB_ADVANCED_FOLD]?.summary)
        assertTrue(rows.containsKey(SettingsEntry.SMB_ADVANCED_FOLD))
    }

    @Test
    fun buildState_advancedSmbGatesExtendedSecurity() {
        val l = labels()
        val locked =
            SettingsUiStateMapper.buildState(
                SettingsValues(smbLmCompatibility = "3", smbUseExtendedSecurity = true),
                l,
                advanced = true,
                nowMillis = 0L,
            )
        assertTrue(locked.advanced)
        assertEquals(listOf(SettingsCategory.SMB_ADVANCED), locked.categories.map { it.category })
        val lockedRows =
            locked.categories
                .first()
                .rows
                .associateBy { it.entry }
        assertEquals("3", lockedRows[SettingsEntry.SMB_LM_COMPATIBILITY]?.summary)
        assertFalse(lockedRows[SettingsEntry.SMB_USE_EXTENDED_SECURITY]?.enabled ?: true)
        assertTrue(lockedRows[SettingsEntry.SMB_USE_EXTENDED_SECURITY]?.checked ?: false)
        assertEquals("30000 Millis", lockedRows[SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT]?.summary)

        val unlocked =
            SettingsUiStateMapper.buildState(
                SettingsValues(smbLmCompatibility = "2"),
                l,
                advanced = true,
                nowMillis = 0L,
            )
        val unlockedRows =
            unlocked.categories
                .first()
                .rows
                .associateBy { it.entry }
        assertTrue(unlockedRows[SettingsEntry.SMB_USE_EXTENDED_SECURITY]?.enabled ?: false)
        assertEquals("2", unlockedRows[SettingsEntry.SMB_LM_COMPATIBILITY]?.summary)
    }
}
