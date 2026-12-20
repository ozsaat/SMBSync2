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
            dynamicColorTitle = "Dynamic colors",
            essentialsSummaryJoinFormat = "%1\$s · %2\$s",
            essentialsConflictSummaryFormat = "bulk=%s",
            essentialsSecurityOn = "security-on",
            essentialsSecurityOff = "security-off",
            essentialsBackgroundSummary = "background-summary",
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
                useDynamicColor = true,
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
                SettingsCategory.NOTIFICATION,
                SettingsCategory.APPEARANCE,
                SettingsCategory.SECURITY,
                SettingsCategory.LOGGING,
                SettingsCategory.ADVANCED,
            ),
            state.categories.map { it.category },
        )
        val rows = state.categories.flatMap { it.rows }.associateBy { it.entry }
        assertEquals("zip", rows[SettingsEntry.NO_COMPRESS_FILE_TYPE]?.summary)
        assertEquals("/storage/emulated/0/SMBSync2", rows[SettingsEntry.MGT_DIR]?.summary)
        assertFalse(rows[SettingsEntry.MGT_DIR]?.enabled ?: true)
        assertEquals("limit=0", rows[SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT]?.summary)
        assertEquals("theme-black", rows[SettingsEntry.SCREEN_THEME]?.summary)
        assertTrue(rows[SettingsEntry.USE_DYNAMIC_COLOR]?.checked ?: false)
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
        assertEquals(
            listOf(
                SettingsEssential.APPEARANCE,
                SettingsEssential.LANGUAGE,
                SettingsEssential.NOTIFICATIONS,
                SettingsEssential.BACKGROUND_RELIABILITY,
                SettingsEssential.SECURITY,
                SettingsEssential.CONFLICT_SAFETY,
            ),
            state.essentials.map { it.essential },
        )
        val essentials = state.essentials.associateBy { it.essential }
        assertEquals("theme-black · Dynamic colors", essentials[SettingsEssential.APPEARANCE]?.summary)
        assertEquals(SettingsCategory.APPEARANCE, essentials[SettingsEssential.APPEARANCE]?.targetCategory)
        assertEquals("日本語 (ja)", essentials[SettingsEssential.LANGUAGE]?.summary)
        assertEquals(SettingsEntry.SCREEN_THEME_LANGUAGE, essentials[SettingsEssential.LANGUAGE]?.targetEntry)
        assertEquals("notify-success", essentials[SettingsEssential.NOTIFICATIONS]?.summary)
        assertEquals(SettingsCategory.NOTIFICATION, essentials[SettingsEssential.NOTIFICATIONS]?.targetCategory)
        assertEquals("background-summary", essentials[SettingsEssential.BACKGROUND_RELIABILITY]?.summary)
        assertEquals(SettingsCategory.SYNC, essentials[SettingsEssential.BACKGROUND_RELIABILITY]?.targetCategory)
        assertEquals("security-off", essentials[SettingsEssential.SECURITY]?.summary)
        assertEquals(SettingsEntry.SECURITY_APPLICATION_PASSWORD, essentials[SettingsEssential.SECURITY]?.targetEntry)
        assertEquals("bulk=0", essentials[SettingsEssential.CONFLICT_SAFETY]?.summary)
        assertEquals(
            SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
            essentials[SettingsEssential.CONFLICT_SAFETY]?.targetEntry,
        )
    }

    @Test
    fun buildState_coversEverySettingsEntryExactlyOnce() {
        val state =
            SettingsUiStateMapper.buildState(
                SettingsValues(),
                labels(),
                advanced = false,
                nowMillis = 0L,
            )
        val rootEntries = state.categories.flatMap { it.rows }.map { it.entry }
        val allEntries = state.searchCategories.flatMap { it.rows }.map { it.entry }
        assertEquals(SettingsEntry.values().size, allEntries.size)
        assertEquals(SettingsEntry.values().toSet(), allEntries.toSet())
        val advancedSmbEntries =
            setOf(
                SettingsEntry.SMB_SET_DEFAULT_VALUE,
                SettingsEntry.SMB_LM_COMPATIBILITY,
                SettingsEntry.SMB_USE_EXTENDED_SECURITY,
                SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
                SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT,
            )
        assertTrue(rootEntries.containsAll(allEntries - advancedSmbEntries))
        assertEquals(rootEntries.size + 5, allEntries.size)
        assertEquals(
            listOf(SettingsCategory.SMB_ADVANCED),
            state.searchCategories.map { it.category }.filter { it == SettingsCategory.SMB_ADVANCED },
        )
        val byCategory = state.categories.associate { category -> category.category to category.rows.map { it.entry } }
        assertEquals(
            listOf(
                SettingsEntry.ERROR_OPTION,
                SettingsEntry.WIFI_LOCK,
                SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC,
                SettingsEntry.NO_COMPRESS_FILE_TYPE,
                SettingsEntry.MGT_DIR,
                SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
            ),
            byCategory[SettingsCategory.SYNC],
        )
        assertEquals(
            listOf(
                SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED,
                SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED,
                SettingsEntry.VIBRATE_WHEN_SYNC_ENDED,
            ),
            byCategory[SettingsCategory.NOTIFICATION],
        )
        assertEquals(
            listOf(
                SettingsEntry.SCREEN_THEME,
                SettingsEntry.USE_DYNAMIC_COLOR,
                SettingsEntry.SCREEN_THEME_LANGUAGE,
                SettingsEntry.SCREEN_THEME_WEEK_NUMBER,
                SettingsEntry.DISPLAY_FONT_SCALE_FACTOR,
                SettingsEntry.DEVICE_ORIENTATION_PORTRAIT,
                SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET,
                SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC,
            ),
            byCategory[SettingsCategory.APPEARANCE],
        )
        assertEquals(
            listOf(SettingsEntry.SECURITY_APPLICATION_PASSWORD),
            byCategory[SettingsCategory.SECURITY],
        )
        assertEquals(
            listOf(SettingsEntry.LOG_OPTION, SettingsEntry.PUT_LOGCAT_OPTION),
            byCategory[SettingsCategory.LOGGING],
        )
        assertEquals(
            listOf(
                SettingsEntry.SMB_ADVANCED_FOLD,
                SettingsEntry.LOG_LEVEL,
                SettingsEntry.LOG_FILE_MAX_COUNT,
                SettingsEntry.SYNC_HISTORY_LOG,
                SettingsEntry.ENABLE_USB_UUID_LIST,
                SettingsEntry.EXIT_CLEAN,
                SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW,
                SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR,
            ),
            byCategory[SettingsCategory.ADVANCED],
        )
        val smbAdvanced = state.searchCategories.first { it.category == SettingsCategory.SMB_ADVANCED }
        assertEquals(
            listOf(
                SettingsEntry.SMB_SET_DEFAULT_VALUE,
                SettingsEntry.SMB_LM_COMPATIBILITY,
                SettingsEntry.SMB_USE_EXTENDED_SECURITY,
                SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
                SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT,
            ),
            smbAdvanced.rows.map { it.entry },
        )
    }

    @Test
    fun buildState_movedAdvancedTogglesPreserveCheckedRules() {
        val state =
            SettingsUiStateMapper.buildState(
                SettingsValues(
                    syncHistoryLog = true,
                    enableUsbUuidList = true,
                    exitClean = true,
                    syncMessageUseStandardTextView = true,
                    suppressWarningAppSpecificDir = true,
                ),
                labels(),
                advanced = false,
                nowMillis = 0L,
            )
        val rows =
            state.categories
                .first { it.category == SettingsCategory.ADVANCED }
                .rows
                .associateBy { it.entry }
        assertTrue(rows[SettingsEntry.SYNC_HISTORY_LOG]?.checked ?: false)
        assertTrue(rows[SettingsEntry.ENABLE_USB_UUID_LIST]?.checked ?: false)
        assertTrue(rows[SettingsEntry.EXIT_CLEAN]?.checked ?: false)
        assertTrue(rows[SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW]?.checked ?: false)
        assertTrue(rows[SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR]?.checked ?: false)
    }

    @Test
    fun essentials_summaryBranches() {
        val defaults =
            SettingsUiStateMapper.buildState(
                SettingsValues(),
                labels(),
                advanced = false,
                nowMillis = 0L,
            )
        val defaultEssentials = defaults.essentials.associateBy { it.essential }
        assertEquals("theme-std", defaultEssentials[SettingsEssential.APPEARANCE]?.summary)
        assertEquals("security-off", defaultEssentials[SettingsEssential.SECURITY]?.summary)

        val fallbackLabels = labels().copy(essentialsSummaryJoinFormat = "", essentialsConflictSummaryFormat = "")
        val explicit =
            SettingsUiStateMapper.buildState(
                SettingsValues(
                    useDynamicColor = true,
                    screenTheme = "1",
                    conflictBulkCollisionLimit = "7",
                    securityApplicationPasswordHash = "hash",
                ),
                fallbackLabels,
                advanced = false,
                nowMillis = 0L,
            )
        val explicitEssentials = explicit.essentials.associateBy { it.essential }
        assertEquals("theme-light Dynamic colors", explicitEssentials[SettingsEssential.APPEARANCE]?.summary)
        assertEquals("security-on", explicitEssentials[SettingsEssential.SECURITY]?.summary)
        assertEquals("7", explicitEssentials[SettingsEssential.CONFLICT_SAFETY]?.summary)
    }

    @Test
    fun searchMatcher_matchesTitleSummaryCategoryAndMultiTerm() {
        val candidates =
            listOf(
                SettingsSearchCandidate(
                    SettingsEntry.SCREEN_THEME,
                    SettingsCategory.APPEARANCE,
                    "Screen Theme",
                    "Dark theme",
                    "Appearance",
                ),
                SettingsSearchCandidate(
                    SettingsEntry.SCREEN_THEME_LANGUAGE,
                    SettingsCategory.APPEARANCE,
                    "Language",
                    "Français (fr)",
                    "Appearance",
                ),
                SettingsSearchCandidate(
                    SettingsEntry.LOG_FILE_MAX_COUNT,
                    SettingsCategory.ADVANCED,
                    "Max Number of Log Files",
                    "Max Number of Log Files=10",
                    "Advanced",
                ),
                SettingsSearchCandidate(
                    SettingsEntry.SMB_LM_COMPATIBILITY,
                    SettingsCategory.SMB_ADVANCED,
                    "LmCompatibility Level (SMBv1)",
                    "2",
                    "Advanced SMB Options",
                ),
            )
        assertEquals(
            listOf(SettingsEntry.SCREEN_THEME),
            SettingsSearchMatcher.filter("DARK theme", candidates).map { it.entry },
        )
        assertEquals(
            listOf(SettingsEntry.SCREEN_THEME, SettingsEntry.SCREEN_THEME_LANGUAGE),
            SettingsSearchMatcher.filter("appearance", candidates).map { it.entry },
        )
        assertEquals(
            listOf(SettingsEntry.SCREEN_THEME_LANGUAGE),
            SettingsSearchMatcher.filter("APPEARANCE language", candidates).map { it.entry },
        )
        assertEquals(
            listOf(SettingsEntry.LOG_FILE_MAX_COUNT),
            SettingsSearchMatcher.filter("log files", candidates).map { it.entry },
        )
        assertEquals(
            listOf(SettingsEntry.SMB_LM_COMPATIBILITY),
            SettingsSearchMatcher.filter("advanced smb", candidates).map { it.entry },
        )
        assertEquals(
            listOf(SettingsEntry.SCREEN_THEME_LANGUAGE),
            SettingsSearchMatcher.filter("FRANÇAIS", candidates).map { it.entry },
        )
        assertTrue(SettingsSearchMatcher.filter("no-such-setting", candidates).isEmpty())
        assertEquals(candidates, SettingsSearchMatcher.filter("   ", candidates))
    }

    @Test
    fun searchMatcher_findsEntriesAcrossAllSixLocales() {
        val localizedTitles =
            listOf(
                "Screen Theme",
                "Thème de l'écran",
                "Tema dello schermo",
                "画面テーマ",
                "Тема экрана",
                "屏幕主题",
            )
        for ((index, title) in localizedTitles.withIndex()) {
            val candidate =
                SettingsSearchCandidate(
                    entry = SettingsEntry.SCREEN_THEME,
                    category = SettingsCategory.APPEARANCE,
                    title = title,
                    summary = "",
                    categoryLabel = "Category $index",
                )
            assertEquals(
                "locale $index ($title)",
                listOf(candidate),
                SettingsSearchMatcher.filter(title, listOf(candidate)),
            )
        }
        val cyrillic =
            SettingsSearchCandidate(
                SettingsEntry.SCREEN_THEME_LANGUAGE,
                SettingsCategory.APPEARANCE,
                "Язык",
                "",
                "Внешний вид",
            )
        assertEquals(
            listOf(cyrillic),
            SettingsSearchMatcher.filter("ЯЗЫК", listOf(cyrillic)),
        )
        val japanese =
            SettingsSearchCandidate(
                SettingsEntry.LOG_LEVEL,
                SettingsCategory.ADVANCED,
                "デバッグメッセージレベル",
                "",
                "詳細設定",
            )
        assertEquals(
            listOf(japanese),
            SettingsSearchMatcher.filter("詳細設定", listOf(japanese)),
        )
    }

    @Test
    fun presentationFor_coversEveryEntryWithExpectedAffordance() {
        val expectedToggle =
            setOf(
                SettingsEntry.ERROR_OPTION,
                SettingsEntry.WIFI_LOCK,
                SettingsEntry.SYNC_HISTORY_LOG,
                SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC,
                SettingsEntry.ENABLE_USB_UUID_LIST,
                SettingsEntry.EXIT_CLEAN,
                SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW,
                SettingsEntry.DEVICE_ORIENTATION_PORTRAIT,
                SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET,
                SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC,
                SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR,
                SettingsEntry.USE_DYNAMIC_COLOR,
                SettingsEntry.SMB_USE_EXTENDED_SECURITY,
                SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
                SettingsEntry.LOG_OPTION,
                SettingsEntry.PUT_LOGCAT_OPTION,
            )
        val expectedChoice =
            setOf(
                SettingsEntry.SCREEN_THEME,
                SettingsEntry.SCREEN_THEME_LANGUAGE,
                SettingsEntry.SCREEN_THEME_WEEK_NUMBER,
                SettingsEntry.DISPLAY_FONT_SCALE_FACTOR,
                SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED,
                SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED,
                SettingsEntry.VIBRATE_WHEN_SYNC_ENDED,
                SettingsEntry.SMB_LM_COMPATIBILITY,
                SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT,
                SettingsEntry.LOG_LEVEL,
                SettingsEntry.LOG_FILE_MAX_COUNT,
            )
        val expectedEdit =
            setOf(
                SettingsEntry.NO_COMPRESS_FILE_TYPE,
                SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
            )
        val expectedNavigation =
            setOf(
                SettingsEntry.SMB_ADVANCED_FOLD,
                SettingsEntry.SMB_SET_DEFAULT_VALUE,
                SettingsEntry.SECURITY_APPLICATION_PASSWORD,
            )
        for (entry in SettingsEntry.values()) {
            val expected =
                when {
                    entry in expectedToggle -> {
                        SettingsRowPresentation.TOGGLE
                    }

                    entry in expectedChoice -> {
                        SettingsRowPresentation.CHOICE
                    }

                    entry in expectedEdit -> {
                        SettingsRowPresentation.EDIT_VALUE
                    }

                    entry == SettingsEntry.MGT_DIR -> {
                        SettingsRowPresentation.DIRECTORY
                    }

                    else -> {
                        assertTrue(entry.name, entry in expectedNavigation)
                        SettingsRowPresentation.NAVIGATION
                    }
                }
            assertEquals(entry.name, expected, SettingsUiStateMapper.presentationFor(entry))
        }
        assertEquals(
            SettingsEntry.values().size,
            expectedToggle.size + expectedChoice.size + expectedEdit.size + 1 + expectedNavigation.size,
        )
    }

    @Test
    fun trailingValueAndSupportingText_avoidDuplicateLabels() {
        val l = labels()
        val state =
            SettingsUiStateMapper.buildState(
                SettingsValues(
                    screenTheme = "2",
                    screenThemeLanguage = "ja",
                    screenThemeWeekNumber = GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO,
                    displayFontScaleFactor = "3",
                    conflictBulkCollisionLimit = "-5",
                    logLevel = "2",
                    mgtDir = "/storage/emulated/0/SMBSync2",
                ),
                l,
                advanced = false,
                nowMillis = 1_700_000_000_000L,
            )
        val rows = state.categories.flatMap { it.rows }.associateBy { it.entry }
        val theme = rows.getValue(SettingsEntry.SCREEN_THEME)
        assertEquals("theme-black", theme.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(theme))

        val language = rows.getValue(SettingsEntry.SCREEN_THEME_LANGUAGE)
        assertEquals("日本語 (ja)", language.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(language))

        val font = rows.getValue(SettingsEntry.DISPLAY_FONT_SCALE_FACTOR)
        assertEquals("font-xl", font.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(font))

        val week = rows.getValue(SettingsEntry.SCREEN_THEME_WEEK_NUMBER)
        assertEquals("wk-iso", week.trailingValue)
        val expectedDate = SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(1_700_000_000_000L)
        val expectedWeek =
            GlobalParameters.getWeekNumber(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO, 1_700_000_000_000L).toString()
        assertEquals("date=$expectedDate week=$expectedWeek", SettingsUiStateMapper.supportingText(week))

        val conflict = rows.getValue(SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT)
        assertNull(conflict.trailingValue)
        assertEquals("limit=0", conflict.summary)
        assertEquals(conflict.summary, SettingsUiStateMapper.supportingText(conflict))

        val notify = rows.getValue(SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED)
        assertEquals("notify-always", notify.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(notify))

        val ringtone = rows.getValue(SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED)
        assertEquals("ringtone-no", ringtone.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(ringtone))

        val vibrate = rows.getValue(SettingsEntry.VIBRATE_WHEN_SYNC_ENDED)
        assertEquals("vibrate-no", vibrate.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(vibrate))

        val logMax = rows.getValue(SettingsEntry.LOG_FILE_MAX_COUNT)
        assertEquals("10", logMax.trailingValue)
        assertEquals("max=10", SettingsUiStateMapper.supportingText(logMax))

        val logLevel = rows.getValue(SettingsEntry.LOG_LEVEL)
        assertEquals("log-2", logLevel.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(logLevel))

        val mgtDir = rows.getValue(SettingsEntry.MGT_DIR)
        assertNull(mgtDir.trailingValue)
        assertEquals("/storage/emulated/0/SMBSync2", SettingsUiStateMapper.supportingText(mgtDir))

        val toggle = rows.getValue(SettingsEntry.USE_DYNAMIC_COLOR)
        assertNull(toggle.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(toggle))

        val trailingWithoutSummary =
            SettingsRowState(
                SettingsEntry.LOG_LEVEL,
                summary = null,
                trailingValue = "log-2",
            )
        assertNull(SettingsUiStateMapper.supportingText(trailingWithoutSummary))
    }

    @Test
    fun advancedSmbRows_exposeTrailingValues() {
        val state =
            SettingsUiStateMapper.buildState(
                SettingsValues(
                    smbLmCompatibility = "2",
                    smbClientResponseTimeout = "45000",
                ),
                labels(),
                advanced = true,
                nowMillis = 0L,
            )
        val rows =
            state.categories
                .first()
                .rows
                .associateBy { it.entry }
        val lm = rows.getValue(SettingsEntry.SMB_LM_COMPATIBILITY)
        assertEquals("2", lm.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(lm))
        val timeout = rows.getValue(SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT)
        assertEquals("45000 Millis", timeout.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(timeout))
        val defaults = rows.getValue(SettingsEntry.SMB_SET_DEFAULT_VALUE)
        assertNull(defaults.trailingValue)
        assertNull(SettingsUiStateMapper.supportingText(defaults))
    }

    @Test
    fun categoryAnchors_accountForSearchAndEssentialsItems() {
        val categories =
            listOf(
                SettingsCategory.SYNC,
                SettingsCategory.NOTIFICATION,
                SettingsCategory.ADVANCED,
            )
        assertEquals(
            mapOf(
                SettingsCategory.SYNC to 0,
                SettingsCategory.NOTIFICATION to 1,
                SettingsCategory.ADVANCED to 2,
            ),
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = false,
                includeEssentials = false,
                categories = categories,
            ),
        )
        assertEquals(
            mapOf(
                SettingsCategory.SYNC to 2,
                SettingsCategory.NOTIFICATION to 3,
                SettingsCategory.ADVANCED to 4,
            ),
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = true,
                includeEssentials = true,
                categories = categories,
            ),
        )
        assertEquals(
            mapOf(
                SettingsCategory.SYNC to 1,
                SettingsCategory.NOTIFICATION to 2,
                SettingsCategory.ADVANCED to 3,
            ),
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = true,
                includeEssentials = false,
                categories = categories,
            ),
        )
        assertEquals(
            mapOf(
                SettingsCategory.SYNC to 1,
                SettingsCategory.NOTIFICATION to 2,
                SettingsCategory.ADVANCED to 3,
            ),
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = false,
                includeEssentials = true,
                categories = categories,
            ),
        )
        assertEquals(
            emptyMap<SettingsCategory, Int>(),
            SettingsUiStateMapper.categoryAnchors(
                includeSearch = true,
                includeEssentials = true,
                categories = emptyList(),
            ),
        )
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

        val lockedFour =
            SettingsUiStateMapper.buildState(
                SettingsValues(smbLmCompatibility = "4", smbUseExtendedSecurity = true),
                l,
                advanced = true,
                nowMillis = 0L,
            )
        val lockedFourRows =
            lockedFour.categories
                .first()
                .rows
                .associateBy { it.entry }
        assertFalse(lockedFourRows[SettingsEntry.SMB_USE_EXTENDED_SECURITY]?.enabled ?: true)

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
