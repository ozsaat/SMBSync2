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

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.sentaroh.android.SMBSync2.ApplicationPasswordUtil
import com.sentaroh.android.SMBSync2.Constants
import com.sentaroh.android.SMBSync2.GlobalParameters
import com.sentaroh.android.SMBSync2.LanguagePreferenceCodec
import com.sentaroh.android.SMBSync2.R
import com.sentaroh.smbsync2.sync.SyncConflictPolicyResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * phase39b: the Compose settings tree replaces the phase32
 * PreferenceFragmentCompat surface. Every entry keeps its frozen
 * SharedPreferences key (resolved through SettingsKeys) and its legacy
 * summary/enable-gate rules (pure mapper, oracle SettingsUiStateMapperTest).
 */
enum class SettingsEntry {
    ERROR_OPTION,
    WIFI_LOCK,
    SYNC_HISTORY_LOG,
    FORCE_SCREEN_ON_WHILE_SYNC,
    NO_COMPRESS_FILE_TYPE,
    MGT_DIR,
    ENABLE_USB_UUID_LIST,
    EXIT_CLEAN,
    CONFLICT_BULK_COLLISION_LIMIT,
    SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW,
    SCREEN_THEME,
    USE_DYNAMIC_COLOR,
    SCREEN_THEME_LANGUAGE,
    SCREEN_THEME_WEEK_NUMBER,
    DISPLAY_FONT_SCALE_FACTOR,
    DEVICE_ORIENTATION_PORTRAIT,
    DEVICE_ORIENTATION_LANDSCAPE_TABLET,
    DIM_SCREEN_ON_WHILE_SYNC,
    SUPPRESS_WARNING_APP_SPECIFIC_DIR,
    NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED,
    PLAYBACK_RINGTONE_WHEN_SYNC_ENDED,
    VIBRATE_WHEN_SYNC_ENDED,
    SMB_ADVANCED_FOLD,
    SMB_SET_DEFAULT_VALUE,
    SMB_LM_COMPATIBILITY,
    SMB_USE_EXTENDED_SECURITY,
    SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
    SMB_CLIENT_RESPONSE_TIMEOUT,
    LOG_OPTION,
    PUT_LOGCAT_OPTION,
    LOG_LEVEL,
    LOG_FILE_MAX_COUNT,
    SECURITY_APPLICATION_PASSWORD,
}

enum class SettingsCategory {
    SYNC,
    NOTIFICATION,
    APPEARANCE,
    SECURITY,
    LOGGING,
    ADVANCED,
    SMB_ADVANCED,
}

enum class SettingsEssential {
    APPEARANCE,
    LANGUAGE,
    NOTIFICATIONS,
    BACKGROUND_RELIABILITY,
    SECURITY,
    CONFLICT_SAFETY,
}

data class SettingsEssentialState(
    val essential: SettingsEssential,
    val summary: String,
    val targetCategory: SettingsCategory? = null,
    val targetEntry: SettingsEntry? = null,
)

enum class SettingsRowPresentation {
    TOGGLE,
    CHOICE,
    EDIT_VALUE,
    DIRECTORY,
    NAVIGATION,
}

data class SettingsRowState(
    val entry: SettingsEntry,
    val summary: String?,
    val enabled: Boolean = true,
    val checked: Boolean = false,
    val currentValue: String = "",
    val trailingValue: String? = null,
)

data class SettingsCategoryState(
    val category: SettingsCategory,
    val rows: List<SettingsRowState>,
)

data class SettingsUiState(
    val advanced: Boolean = false,
    val essentials: List<SettingsEssentialState> = emptyList(),
    val categories: List<SettingsCategoryState> = emptyList(),
    val searchCategories: List<SettingsCategoryState> = emptyList(),
)

data class SettingsSearchCandidate(
    val entry: SettingsEntry,
    val category: SettingsCategory,
    val title: String,
    val summary: String,
    val categoryLabel: String,
)

/**
 * phase43 pure search matcher: case-insensitive, whitespace-trimmed,
 * multi-term AND match across the localized title, summary and category
 * label. All callers pass already-localized strings; the oracle pins
 * mixed-case, accented, non-Latin and multi-word behaviour.
 */
object SettingsSearchMatcher {
    fun normalize(value: String): String = value.trim().lowercase(Locale.ROOT)

    fun matches(
        query: String,
        title: String,
        summary: String,
        categoryLabel: String,
    ): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return true
        val haystack = normalize("$title\n$summary\n$categoryLabel")
        val terms = normalizedQuery.split(WHITESPACE).filter { it.isNotEmpty() }
        return terms.all { haystack.contains(it) }
    }

    fun matches(
        query: String,
        candidate: SettingsSearchCandidate,
    ): Boolean =
        matches(
            query = query,
            title = candidate.title,
            summary = candidate.summary,
            categoryLabel = candidate.categoryLabel,
        )

    fun filter(
        query: String,
        candidates: List<SettingsSearchCandidate>,
    ): List<SettingsSearchCandidate> {
        if (normalize(query).isEmpty()) return candidates
        return candidates.filter { matches(query, it) }
    }

    private val WHITESPACE = Regex("\\s+")
}

class SettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun publish(state: SettingsUiState) {
        _uiState.value = state
    }
}

/**
 * Frozen SharedPreferences key carriers (S2): the preferences resources
 * stay the single source of the stored key literals; the legacy literal
 * carriers are kept byte-identical.
 */
class SettingsKeys private constructor() {
    private val keys = HashMap<SettingsEntry, String>()

    @JvmField
    var useAuthTimeout: String = ""

    @JvmField
    var useAppStartup: String = ""

    @JvmField
    var useEditTask: String = ""

    @JvmField
    var useExportTask: String = ""

    @JvmField
    var initSmbAccount: String = ""

    fun keyFor(entry: SettingsEntry): String = keys[entry] ?: error("missing key for $entry")

    companion object {
        private const val KEY_EXIT_CLEAN = "settings_exit_clean"
        private const val KEY_SYNC_MESSAGE_STANDARD = "settings_sync_message_use_standard_text_view"
        private const val KEY_SMB_CLIENT_TIMEOUT = "settings_smb_client_reponse_timeout"
        private const val KEY_LOG_OPTION = "settings_log_option"
        private const val KEY_PUT_LOGCAT = "settings_put_logcat_option"
        private const val KEY_LOG_LEVEL = "settings_log_level"
        private const val KEY_LOG_FILE_MAX = "settings_log_file_max_count"

        @JvmStatic
        fun fromContext(c: Context): SettingsKeys {
            val k = SettingsKeys()

            fun put(
                entry: SettingsEntry,
                key: String,
            ) {
                k.keys[entry] = key
            }
            put(SettingsEntry.ERROR_OPTION, c.getString(R.string.settings_error_option))
            put(SettingsEntry.WIFI_LOCK, c.getString(R.string.settings_wifi_lock))
            put(SettingsEntry.SYNC_HISTORY_LOG, c.getString(R.string.settings_sync_history_log))
            put(SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC, c.getString(R.string.settings_force_screen_on_while_sync))
            put(SettingsEntry.NO_COMPRESS_FILE_TYPE, c.getString(R.string.settings_no_compress_file_type))
            put(SettingsEntry.MGT_DIR, c.getString(R.string.settings_mgt_dir))
            put(SettingsEntry.ENABLE_USB_UUID_LIST, c.getString(R.string.settings_enable_usb_uuid_list))
            put(SettingsEntry.EXIT_CLEAN, KEY_EXIT_CLEAN)
            put(
                SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
                c.getString(R.string.settings_conflict_bulk_collision_limit),
            )
            put(SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW, KEY_SYNC_MESSAGE_STANDARD)
            put(SettingsEntry.SCREEN_THEME, c.getString(R.string.settings_screen_theme))
            put(SettingsEntry.USE_DYNAMIC_COLOR, c.getString(R.string.settings_use_dynamic_color))
            put(SettingsEntry.SCREEN_THEME_LANGUAGE, c.getString(R.string.settings_screen_theme_language))
            put(
                SettingsEntry.SCREEN_THEME_WEEK_NUMBER,
                c.getString(R.string.settings_screen_theme_week_number),
            )
            put(
                SettingsEntry.DISPLAY_FONT_SCALE_FACTOR,
                c.getString(R.string.settings_display_font_scale_factor),
            )
            put(SettingsEntry.DEVICE_ORIENTATION_PORTRAIT, c.getString(R.string.settings_device_orientation_portrait))
            put(
                SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET,
                c.getString(R.string.settings_device_orientation_landscape_tablet),
            )
            put(
                SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC,
                c.getString(R.string.settings_dim_screen_on_while_sync),
            )
            put(
                SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR,
                c.getString(R.string.settings_suppress_warning_app_specific_dir),
            )
            put(
                SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED,
                c.getString(R.string.settings_notification_message_when_sync_ended),
            )
            put(
                SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED,
                c.getString(R.string.settings_playback_ringtone_when_sync_ended),
            )
            put(
                SettingsEntry.VIBRATE_WHEN_SYNC_ENDED,
                c.getString(R.string.settings_vibrate_when_sync_ended),
            )
            put(SettingsEntry.SMB_LM_COMPATIBILITY, c.getString(R.string.settings_smb_lm_compatibility))
            put(
                SettingsEntry.SMB_USE_EXTENDED_SECURITY,
                c.getString(R.string.settings_smb_use_extended_security),
            )
            put(
                SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
                c.getString(R.string.settings_smb_disable_plain_text_passwords),
            )
            put(SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT, KEY_SMB_CLIENT_TIMEOUT)
            put(SettingsEntry.LOG_OPTION, KEY_LOG_OPTION)
            put(SettingsEntry.PUT_LOGCAT_OPTION, KEY_PUT_LOGCAT)
            put(SettingsEntry.LOG_LEVEL, KEY_LOG_LEVEL)
            put(SettingsEntry.LOG_FILE_MAX_COUNT, KEY_LOG_FILE_MAX)
            put(
                SettingsEntry.SECURITY_APPLICATION_PASSWORD,
                c.getString(R.string.settings_security_application_password),
            )
            k.useAuthTimeout = c.getString(R.string.settings_security_use_auth_timeout)
            k.useAppStartup = c.getString(R.string.settings_security_application_password_use_app_startup)
            k.useEditTask = c.getString(R.string.settings_security_application_password_use_edit_task)
            k.useExportTask = c.getString(R.string.settings_security_application_password_use_export_task)
            k.initSmbAccount = c.getString(R.string.settings_security_init_smb_account_password)
            return k
        }
    }
}

data class SettingsValues(
    val errorOption: Boolean = false,
    val wifiLock: Boolean = false,
    val syncHistoryLog: Boolean = false,
    val forceScreenOnWhileSync: Boolean = false,
    val noCompressFileType: String = "",
    val mgtDir: String = "",
    val enableUsbUuidList: Boolean = false,
    val exitClean: Boolean = false,
    val conflictBulkCollisionLimit: String = "",
    val syncMessageUseStandardTextView: Boolean = false,
    val screenTheme: String = Constants.SMBSYNC2_SCREEN_THEME_STANDARD,
    val useDynamicColor: Boolean = false,
    val screenThemeLanguage: String = Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM,
    val screenThemeWeekNumber: String = GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_DEFAULT,
    val displayFontScaleFactor: String = GlobalParameters.FONT_SCALE_FACTOR_NORMAL,
    val deviceOrientationPortrait: Boolean = false,
    val deviceOrientationLandscapeTablet: Boolean = false,
    val dimScreenOnWhileSync: Boolean = false,
    val suppressWarningAppSpecificDir: Boolean = false,
    val notificationMessageWhenSyncEnded: String = "1",
    val playbackRingtoneWhenSyncEnded: String = "0",
    val vibrateWhenSyncEnded: String = "0",
    val smbLmCompatibility: String = "3",
    val smbUseExtendedSecurity: Boolean = false,
    val smbDisablePlainTextPasswords: Boolean = false,
    val smbClientResponseTimeout: String = "30000",
    val logOption: Boolean = false,
    val putLogcatOption: Boolean = false,
    val logLevel: String = "0",
    val logFileMaxCount: String = "10",
    val securityApplicationPasswordHash: String = "",
    val securityUseAuthTimeout: Boolean = true,
    val securityUseAppStartup: Boolean = false,
    val securityUseEditTask: Boolean = false,
    val securityUseExportTask: Boolean = false,
    val securityInitSmbAccount: Boolean = false,
    val externalStorageAvailable: Boolean = true,
) {
    companion object {
        @JvmStatic
        fun fromPreferences(
            prefs: SharedPreferences,
            keys: SettingsKeys,
            managementDirectoryDefault: String,
            externalStorageAvailable: Boolean,
        ): SettingsValues {
            fun bool(entry: SettingsEntry): Boolean = prefs.getBoolean(keys.keyFor(entry), false)

            fun str(
                entry: SettingsEntry,
                def: String,
            ): String = prefs.getString(keys.keyFor(entry), def) ?: def
            return SettingsValues(
                errorOption = bool(SettingsEntry.ERROR_OPTION),
                wifiLock = bool(SettingsEntry.WIFI_LOCK),
                syncHistoryLog = bool(SettingsEntry.SYNC_HISTORY_LOG),
                forceScreenOnWhileSync = bool(SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC),
                noCompressFileType = str(SettingsEntry.NO_COMPRESS_FILE_TYPE, ""),
                mgtDir = str(SettingsEntry.MGT_DIR, managementDirectoryDefault),
                enableUsbUuidList = bool(SettingsEntry.ENABLE_USB_UUID_LIST),
                exitClean = bool(SettingsEntry.EXIT_CLEAN),
                conflictBulkCollisionLimit = str(SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT, ""),
                syncMessageUseStandardTextView = bool(SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW),
                screenTheme = str(SettingsEntry.SCREEN_THEME, Constants.SMBSYNC2_SCREEN_THEME_STANDARD),
                useDynamicColor = bool(SettingsEntry.USE_DYNAMIC_COLOR),
                screenThemeLanguage =
                    str(SettingsEntry.SCREEN_THEME_LANGUAGE, Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM),
                screenThemeWeekNumber =
                    str(
                        SettingsEntry.SCREEN_THEME_WEEK_NUMBER,
                        GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_DEFAULT,
                    ),
                displayFontScaleFactor =
                    str(SettingsEntry.DISPLAY_FONT_SCALE_FACTOR, GlobalParameters.FONT_SCALE_FACTOR_NORMAL),
                deviceOrientationPortrait = bool(SettingsEntry.DEVICE_ORIENTATION_PORTRAIT),
                deviceOrientationLandscapeTablet = bool(SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET),
                dimScreenOnWhileSync = bool(SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC),
                suppressWarningAppSpecificDir = bool(SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR),
                notificationMessageWhenSyncEnded =
                    str(SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED, "1"),
                playbackRingtoneWhenSyncEnded =
                    str(SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED, "0"),
                vibrateWhenSyncEnded = str(SettingsEntry.VIBRATE_WHEN_SYNC_ENDED, "0"),
                smbLmCompatibility = str(SettingsEntry.SMB_LM_COMPATIBILITY, "3"),
                smbUseExtendedSecurity = bool(SettingsEntry.SMB_USE_EXTENDED_SECURITY),
                smbDisablePlainTextPasswords = bool(SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS),
                smbClientResponseTimeout = str(SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT, "30000"),
                logOption = bool(SettingsEntry.LOG_OPTION),
                putLogcatOption = bool(SettingsEntry.PUT_LOGCAT_OPTION),
                logLevel = str(SettingsEntry.LOG_LEVEL, "0"),
                logFileMaxCount = str(SettingsEntry.LOG_FILE_MAX_COUNT, "10"),
                securityApplicationPasswordHash = ApplicationPasswordUtil.getApplicationPasswordHashValue(prefs),
                securityUseAuthTimeout = prefs.getBoolean(keys.useAuthTimeout, true),
                securityUseAppStartup =
                    GlobalParameters.readAppStartupPasswordGatePref(keys.useAppStartup, prefs),
                securityUseEditTask = prefs.getBoolean(keys.useEditTask, false),
                securityUseExportTask = prefs.getBoolean(keys.useExportTask, false),
                securityInitSmbAccount = prefs.getBoolean(keys.initSmbAccount, false),
                externalStorageAvailable = externalStorageAvailable,
            )
        }
    }
}

/**
 * Dynamic summary labels for the settings mapper. Static row titles /
 * checkbox summaries resolve directly through R.string in the Compose
 * screen (locale parity by construction); only the derived summaries and
 * option tables live here so the mapper stays a pure-JVM oracle seam.
 */
data class SettingsLabels(
    val ringtoneAlways: String = "",
    val ringtoneError: String = "",
    val ringtoneSuccess: String = "",
    val ringtoneNo: String = "",
    val vibrateAlways: String = "",
    val vibrateError: String = "",
    val vibrateSuccess: String = "",
    val vibrateNo: String = "",
    val notifyAlways: String = "",
    val notifyError: String = "",
    val notifySuccess: String = "",
    val notifyNo: String = "",
    val conflictSummaryFormat: String = "",
    val logFileMaxSummaryFormat: String = "",
    val weekNumberEntries: List<String> = emptyList(),
    val weekNumberCurrentDateFormat: String = "",
    val themeEntries: List<String> = emptyList(),
    val fontScaleEntries: List<String> = emptyList(),
    val logLevelEntries: List<String> = emptyList(),
    val languageEntries: List<String> = emptyList(),
    val languageValues: List<String> = emptyList(),
    val securityNotCreated: String = "",
    val securityCreated: String = "",
    val securityUseAuthTimeout: String = "",
    val securityUseAppStartup: String = "",
    val securityUseEditTask: String = "",
    val securityUseExportTask: String = "",
    val securityInitSmbAccount: String = "",
    val dynamicColorTitle: String = "",
    val essentialsSummaryJoinFormat: String = "",
    val essentialsConflictSummaryFormat: String = "",
    val essentialsSecurityOn: String = "",
    val essentialsSecurityOff: String = "",
    val essentialsBackgroundSummary: String = "",
) {
    companion object {
        @JvmStatic
        fun fromContext(c: Context): SettingsLabels {
            val res = c.resources
            return SettingsLabels(
                ringtoneAlways = c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_always),
                ringtoneError = c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_error),
                ringtoneSuccess = c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_success),
                ringtoneNo = c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_no),
                vibrateAlways = c.getString(R.string.settings_vibrate_when_sync_ended_summary_always),
                vibrateError = c.getString(R.string.settings_vibrate_when_sync_ended_summary_error),
                vibrateSuccess = c.getString(R.string.settings_vibrate_when_sync_ended_summary_success),
                vibrateNo = c.getString(R.string.settings_vibrate_when_sync_ended_summary_no),
                notifyAlways = c.getString(R.string.settings_notification_message_when_sync_ended_summary_always),
                notifyError = c.getString(R.string.settings_notification_message_when_sync_ended_summary_error),
                notifySuccess = c.getString(R.string.settings_notification_message_when_sync_ended_summary_success),
                notifyNo = c.getString(R.string.settings_notification_message_when_sync_ended_summary_no),
                conflictSummaryFormat = c.getString(R.string.settings_conflict_bulk_collision_limit_summary),
                logFileMaxSummaryFormat = c.getString(R.string.settings_log_file_max_count_summary),
                weekNumberEntries =
                    res.getStringArray(R.array.settings_screen_theme_week_number_list_entries).toList(),
                weekNumberCurrentDateFormat =
                    c.getString(R.string.settings_screen_theme_week_number_current_date),
                themeEntries = res.getStringArray(R.array.settings_screen_theme_list_entries).toList(),
                fontScaleEntries =
                    res.getStringArray(R.array.settings_display_font_scale_factor_list_entries).toList(),
                logLevelEntries = res.getStringArray(R.array.settings_log_level_list_entries).toList(),
                languageEntries =
                    res.getStringArray(R.array.settings_screen_theme_language_list_entries).toList(),
                languageValues =
                    res.getStringArray(R.array.settings_screen_theme_language_list_values).toList(),
                securityNotCreated = c.getString(R.string.settings_security_application_password_not_created),
                securityCreated = c.getString(R.string.settings_security_application_password_created),
                securityUseAuthTimeout = c.getString(R.string.settings_security_use_auth_timeout_title),
                securityUseAppStartup =
                    c.getString(R.string.settings_security_application_password_use_app_startup_title),
                securityUseEditTask =
                    c.getString(R.string.settings_security_application_password_use_edit_task_title),
                securityUseExportTask =
                    c.getString(R.string.settings_security_application_password_use_export_task_title),
                securityInitSmbAccount = c.getString(R.string.settings_security_init_smb_account_password_title),
                dynamicColorTitle = c.getString(R.string.settings_use_dynamic_color_title),
                essentialsSummaryJoinFormat = c.getString(R.string.settings_essentials_appearance_summary_join),
                essentialsConflictSummaryFormat = c.getString(R.string.settings_essentials_conflict_summary),
                essentialsSecurityOn = c.getString(R.string.settings_essentials_security_on),
                essentialsSecurityOff = c.getString(R.string.settings_essentials_security_off),
                essentialsBackgroundSummary = c.getString(R.string.settings_essentials_background_summary),
            )
        }
    }
}

/**
 * Pure formatting/gate mapper (oracle-pinned by SettingsUiStateMapperTest).
 * Mirrors SettingsFragment.applyKey + updateSecurityRowSummary 1:1.
 */
object SettingsUiStateMapper {
    // Legacy literal suffix (SettingsFragment line " + \" Millis\"") kept
    // byte-identical for the timeout summary.
    private const val SMB_TIMEOUT_SUFFIX = " Millis"

    @JvmStatic
    fun ringtoneSummary(
        value: String,
        labels: SettingsLabels,
    ): String =
        when (value) {
            Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ALWAYS -> labels.ringtoneAlways
            Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ERROR -> labels.ringtoneError
            Constants.SMBSYNC2_RINGTONE_NOTIFICATION_SUCCESS -> labels.ringtoneSuccess
            else -> labels.ringtoneNo
        }

    @JvmStatic
    fun vibrateSummary(
        value: String,
        labels: SettingsLabels,
    ): String =
        when (value) {
            Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ALWAYS -> labels.vibrateAlways
            Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ERROR -> labels.vibrateError
            Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_SUCCESS -> labels.vibrateSuccess
            else -> labels.vibrateNo
        }

    @JvmStatic
    fun notificationSummary(
        value: String,
        labels: SettingsLabels,
    ): String =
        when (value) {
            Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS -> labels.notifyAlways
            Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ERROR -> labels.notifyError
            Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_SUCCESS -> labels.notifySuccess
            else -> labels.notifyNo
        }

    @JvmStatic
    fun securitySummary(
        values: SettingsValues,
        labels: SettingsLabels,
    ): String {
        if (values.securityApplicationPasswordHash == "") {
            return labels.securityNotCreated
        }
        val sb = StringBuilder()
        sb.append("-").append(labels.securityCreated)
        if (values.securityUseAuthTimeout) {
            sb.append("\n-").append(labels.securityUseAuthTimeout)
        }
        if (values.securityUseAppStartup) {
            sb.append("\n-").append(labels.securityUseAppStartup)
        }
        if (values.securityUseEditTask) {
            sb.append("\n-").append(labels.securityUseEditTask)
        }
        if (values.securityUseExportTask) {
            sb.append("\n-").append(labels.securityUseExportTask)
        }
        if (values.securityInitSmbAccount) {
            sb.append("\n-").append(labels.securityInitSmbAccount)
        }
        return sb.toString()
    }

    @JvmStatic
    fun languageSummary(
        storedValue: String,
        labels: SettingsLabels,
    ): String {
        val normalized = LanguagePreferenceCodec.toLanguageCode(storedValue)
        val idx = labels.languageValues.indexOf(normalized)
        return if (idx >= 0 && idx < labels.languageEntries.size) {
            labels.languageEntries[idx]
        } else {
            labels.languageEntries.firstOrNull() ?: ""
        }
    }

    @JvmStatic
    fun weekNumberSummary(
        method: String,
        nowMillis: Long,
        labels: SettingsLabels,
    ): String {
        val index =
            when (method) {
                GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_USA -> 1
                GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO -> 2
                GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ME -> 3
                else -> 0
            }
        val cDate = SimpleDateFormat("yyyy/MM/dd HH:mm:ss").format(nowMillis)
        val cWno = GlobalParameters.getWeekNumber(method, nowMillis).toString()
        val label = labels.weekNumberEntries.getOrElse(index) { "" }
        return label + "\n" + String.format(labels.weekNumberCurrentDateFormat, cDate, cWno)
    }

    private fun labelAt(
        entries: List<String>,
        rawIndex: String,
    ): String {
        val idx = rawIndex.toIntOrNull() ?: 0
        return entries.getOrElse(idx) { entries.firstOrNull() ?: "" }
    }

    @JvmStatic
    fun presentationFor(entry: SettingsEntry): SettingsRowPresentation =
        when (entry) {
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
            -> {
                SettingsRowPresentation.TOGGLE
            }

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
            -> {
                SettingsRowPresentation.CHOICE
            }

            SettingsEntry.NO_COMPRESS_FILE_TYPE,
            SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
            -> {
                SettingsRowPresentation.EDIT_VALUE
            }

            SettingsEntry.MGT_DIR -> {
                SettingsRowPresentation.DIRECTORY
            }

            SettingsEntry.SMB_ADVANCED_FOLD,
            SettingsEntry.SMB_SET_DEFAULT_VALUE,
            SettingsEntry.SECURITY_APPLICATION_PASSWORD,
            -> {
                SettingsRowPresentation.NAVIGATION
            }
        }

    @JvmStatic
    fun supportingText(row: SettingsRowState): String? {
        val trailing = row.trailingValue ?: return row.summary
        val summary = row.summary ?: return null
        if (summary == trailing) return null
        val prefix = trailing + "\n"
        return if (summary.startsWith(prefix)) summary.substring(prefix.length) else summary
    }

    @JvmStatic
    fun categoryAnchors(
        includeSearch: Boolean,
        includeEssentials: Boolean,
        categories: List<SettingsCategory>,
    ): Map<SettingsCategory, Int> {
        var index = 0
        if (includeSearch) index++
        if (includeEssentials) index++
        val anchors = LinkedHashMap<SettingsCategory, Int>()
        for (category in categories) {
            anchors[category] = index
            index++
        }
        return anchors
    }

    @JvmStatic
    fun buildState(
        values: SettingsValues,
        labels: SettingsLabels,
        advanced: Boolean,
        nowMillis: Long,
    ): SettingsUiState {
        val lmc = values.smbLmCompatibility
        val extendedEnabled = !(lmc == "3" || lmc == "4")
        val bulkLimit = SyncConflictPolicyResolver.parseBulkLimit(values.conflictBulkCollisionLimit).toString()
        val weekSummary = weekNumberSummary(values.screenThemeWeekNumber, nowMillis, labels)
        val smbAdvancedCategory =
            SettingsCategoryState(
                category = SettingsCategory.SMB_ADVANCED,
                rows =
                    listOf(
                        SettingsRowState(SettingsEntry.SMB_SET_DEFAULT_VALUE, summary = null),
                        SettingsRowState(
                            SettingsEntry.SMB_LM_COMPATIBILITY,
                            summary = lmc,
                            currentValue = lmc,
                            trailingValue = lmc,
                        ),
                        SettingsRowState(
                            SettingsEntry.SMB_USE_EXTENDED_SECURITY,
                            summary = null,
                            enabled = extendedEnabled,
                            checked = values.smbUseExtendedSecurity,
                        ),
                        SettingsRowState(
                            SettingsEntry.SMB_DISABLE_PLAIN_TEXT_PASSWORDS,
                            summary = null,
                            checked = values.smbDisablePlainTextPasswords,
                        ),
                        SettingsRowState(
                            SettingsEntry.SMB_CLIENT_RESPONSE_TIMEOUT,
                            summary = values.smbClientResponseTimeout + SMB_TIMEOUT_SUFFIX,
                            currentValue = values.smbClientResponseTimeout,
                            trailingValue = values.smbClientResponseTimeout + SMB_TIMEOUT_SUFFIX,
                        ),
                    ),
            )
        val syncRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.ERROR_OPTION,
                    summary = null,
                    checked = values.errorOption,
                ),
                SettingsRowState(
                    SettingsEntry.WIFI_LOCK,
                    summary = null,
                    checked = values.wifiLock,
                ),
                SettingsRowState(
                    SettingsEntry.FORCE_SCREEN_ON_WHILE_SYNC,
                    summary = null,
                    checked = values.forceScreenOnWhileSync,
                ),
                SettingsRowState(
                    SettingsEntry.NO_COMPRESS_FILE_TYPE,
                    summary = values.noCompressFileType,
                    currentValue = values.noCompressFileType,
                ),
                SettingsRowState(
                    SettingsEntry.MGT_DIR,
                    summary = values.mgtDir,
                    enabled = values.externalStorageAvailable,
                    currentValue = values.mgtDir,
                ),
                SettingsRowState(
                    SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
                    summary = String.format(labels.conflictSummaryFormat, bulkLimit),
                    currentValue = values.conflictBulkCollisionLimit,
                ),
            )
        val notificationRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED,
                    summary = notificationSummary(values.notificationMessageWhenSyncEnded, labels),
                    currentValue = values.notificationMessageWhenSyncEnded,
                    trailingValue = notificationSummary(values.notificationMessageWhenSyncEnded, labels),
                ),
                SettingsRowState(
                    SettingsEntry.PLAYBACK_RINGTONE_WHEN_SYNC_ENDED,
                    summary = ringtoneSummary(values.playbackRingtoneWhenSyncEnded, labels),
                    currentValue = values.playbackRingtoneWhenSyncEnded,
                    trailingValue = ringtoneSummary(values.playbackRingtoneWhenSyncEnded, labels),
                ),
                SettingsRowState(
                    SettingsEntry.VIBRATE_WHEN_SYNC_ENDED,
                    summary = vibrateSummary(values.vibrateWhenSyncEnded, labels),
                    currentValue = values.vibrateWhenSyncEnded,
                    trailingValue = vibrateSummary(values.vibrateWhenSyncEnded, labels),
                ),
            )
        val appearanceRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.SCREEN_THEME,
                    summary = labelAt(labels.themeEntries, values.screenTheme),
                    currentValue = values.screenTheme,
                    trailingValue = labelAt(labels.themeEntries, values.screenTheme),
                ),
                SettingsRowState(
                    SettingsEntry.USE_DYNAMIC_COLOR,
                    summary = null,
                    checked = values.useDynamicColor,
                ),
                SettingsRowState(
                    SettingsEntry.SCREEN_THEME_LANGUAGE,
                    summary = languageSummary(values.screenThemeLanguage, labels),
                    currentValue = values.screenThemeLanguage,
                    trailingValue = languageSummary(values.screenThemeLanguage, labels),
                ),
                SettingsRowState(
                    SettingsEntry.SCREEN_THEME_WEEK_NUMBER,
                    summary = weekSummary,
                    currentValue = values.screenThemeWeekNumber,
                    trailingValue = weekSummary.substringBefore('\n'),
                ),
                SettingsRowState(
                    SettingsEntry.DISPLAY_FONT_SCALE_FACTOR,
                    summary = labelAt(labels.fontScaleEntries, values.displayFontScaleFactor),
                    currentValue = values.displayFontScaleFactor,
                    trailingValue = labelAt(labels.fontScaleEntries, values.displayFontScaleFactor),
                ),
                SettingsRowState(
                    SettingsEntry.DEVICE_ORIENTATION_PORTRAIT,
                    summary = null,
                    checked = values.deviceOrientationPortrait,
                ),
                SettingsRowState(
                    SettingsEntry.DEVICE_ORIENTATION_LANDSCAPE_TABLET,
                    summary = null,
                    enabled = !values.deviceOrientationPortrait,
                    checked = values.deviceOrientationLandscapeTablet,
                ),
                SettingsRowState(
                    SettingsEntry.DIM_SCREEN_ON_WHILE_SYNC,
                    summary = null,
                    checked = values.dimScreenOnWhileSync,
                ),
            )
        val securityRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.SECURITY_APPLICATION_PASSWORD,
                    summary = securitySummary(values, labels),
                ),
            )
        val loggingRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.LOG_OPTION,
                    summary = null,
                    checked = values.logOption,
                ),
                SettingsRowState(
                    SettingsEntry.PUT_LOGCAT_OPTION,
                    summary = null,
                    checked = values.putLogcatOption,
                ),
            )
        val advancedRows =
            listOf(
                SettingsRowState(
                    SettingsEntry.SMB_ADVANCED_FOLD,
                    summary = null,
                ),
                SettingsRowState(
                    SettingsEntry.LOG_LEVEL,
                    summary = labelAt(labels.logLevelEntries, values.logLevel),
                    currentValue = values.logLevel,
                    trailingValue = labelAt(labels.logLevelEntries, values.logLevel),
                ),
                SettingsRowState(
                    SettingsEntry.LOG_FILE_MAX_COUNT,
                    summary = String.format(labels.logFileMaxSummaryFormat, values.logFileMaxCount),
                    currentValue = values.logFileMaxCount,
                    trailingValue = values.logFileMaxCount,
                ),
                SettingsRowState(
                    SettingsEntry.SYNC_HISTORY_LOG,
                    summary = null,
                    checked = values.syncHistoryLog,
                ),
                SettingsRowState(
                    SettingsEntry.ENABLE_USB_UUID_LIST,
                    summary = null,
                    checked = values.enableUsbUuidList,
                ),
                SettingsRowState(
                    SettingsEntry.EXIT_CLEAN,
                    summary = null,
                    checked = values.exitClean,
                ),
                SettingsRowState(
                    SettingsEntry.SYNC_MESSAGE_USE_STANDARD_TEXT_VIEW,
                    summary = null,
                    checked = values.syncMessageUseStandardTextView,
                ),
                SettingsRowState(
                    SettingsEntry.SUPPRESS_WARNING_APP_SPECIFIC_DIR,
                    summary = null,
                    checked = values.suppressWarningAppSpecificDir,
                ),
            )
        val rootCategories =
            listOf(
                SettingsCategoryState(SettingsCategory.SYNC, syncRows),
                SettingsCategoryState(SettingsCategory.NOTIFICATION, notificationRows),
                SettingsCategoryState(SettingsCategory.APPEARANCE, appearanceRows),
                SettingsCategoryState(SettingsCategory.SECURITY, securityRows),
                SettingsCategoryState(SettingsCategory.LOGGING, loggingRows),
                SettingsCategoryState(SettingsCategory.ADVANCED, advancedRows),
            )
        val searchCategories = rootCategories + smbAdvancedCategory
        val themeLabel = labelAt(labels.themeEntries, values.screenTheme)
        val appearanceSummary =
            if (values.useDynamicColor) {
                if (labels.essentialsSummaryJoinFormat.isNotEmpty()) {
                    String.format(labels.essentialsSummaryJoinFormat, themeLabel, labels.dynamicColorTitle)
                } else {
                    themeLabel + " " + labels.dynamicColorTitle
                }
            } else {
                themeLabel
            }
        val conflictSummary =
            if (labels.essentialsConflictSummaryFormat.isNotEmpty()) {
                String.format(labels.essentialsConflictSummaryFormat, bulkLimit)
            } else {
                bulkLimit
            }
        val essentials =
            listOf(
                SettingsEssentialState(
                    essential = SettingsEssential.APPEARANCE,
                    summary = appearanceSummary,
                    targetCategory = SettingsCategory.APPEARANCE,
                ),
                SettingsEssentialState(
                    essential = SettingsEssential.LANGUAGE,
                    summary = languageSummary(values.screenThemeLanguage, labels),
                    targetEntry = SettingsEntry.SCREEN_THEME_LANGUAGE,
                ),
                SettingsEssentialState(
                    essential = SettingsEssential.NOTIFICATIONS,
                    summary = notificationSummary(values.notificationMessageWhenSyncEnded, labels),
                    targetCategory = SettingsCategory.NOTIFICATION,
                ),
                SettingsEssentialState(
                    essential = SettingsEssential.BACKGROUND_RELIABILITY,
                    summary = labels.essentialsBackgroundSummary,
                    targetCategory = SettingsCategory.SYNC,
                ),
                SettingsEssentialState(
                    essential = SettingsEssential.SECURITY,
                    summary =
                        if (values.securityApplicationPasswordHash == "") {
                            labels.essentialsSecurityOff
                        } else {
                            labels.essentialsSecurityOn
                        },
                    targetEntry = SettingsEntry.SECURITY_APPLICATION_PASSWORD,
                ),
                SettingsEssentialState(
                    essential = SettingsEssential.CONFLICT_SAFETY,
                    summary = conflictSummary,
                    targetEntry = SettingsEntry.CONFLICT_BULK_COLLISION_LIMIT,
                ),
            )
        return SettingsUiState(
            advanced = advanced,
            essentials = essentials,
            categories = if (advanced) listOf(smbAdvancedCategory) else rootCategories,
            searchCategories = searchCategories,
        )
    }
}
