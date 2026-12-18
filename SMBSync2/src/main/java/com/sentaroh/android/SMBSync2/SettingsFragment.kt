@file:Suppress("ktlint:standard:package-name")

/*
 * phase32: the modernised settings surface. ONE androidx
 * PreferenceFragmentCompat hosting the whole settings_frag.xml tree —
 * successor to ActivitySettings' six framework PreferenceFragment
 * classes (Sync/Ui/Smb/Log/Misc/Security) — plus the absorbed
 * ActivityPasswordSettings screen (the password-group preference tree
 * that the Security row opens in-place, replacing the separate
 * activity + startActivityForResult round-trip).
 *
 * S2 (frozen keys): every preference row keeps its literal
 * SharedPreferences key byte-identical with the pre-migration surface
 * (the @string-indirected carriers + the hardcoded literals in the XML
 * tree) — GlobalParameters.loadSettingsParms and the settings
 * import/export round-trip read these exact keys.
 *
 * Behaviour carried over 1:1 from the framework screens:
 * - the per-key summaries/enable-gates of the legacy checkSettingValue
 *   blocks (ringtone enable-gating, LM-level extended-security lockout,
 *   portrait/tablet-orientation mutual exclusion, language/theme/font
 *   relaunch flows, week-number live computation, log-level labels,
 *   mgt-dir default seeding);
 * - the in-app language change flow: phase29's
 *   applyLanguagePreference propagation + activity relaunch (the
 *   settings_screen_theme_language pref remains the settings-screen
 *   persistence; BCP-47 codes are the stored values — NOT regressed);
 * - the SMB restore-defaults button;
 * - the security row's status summary (phase30 read-old shim for the
 *   app-startup gate retained via GlobalParameters helpers);
 * - the app-password create/change/remove + five protect-item toggles
 *   (absorbed ActivityPasswordSettings), behind the same
 *   ApplicationPasswordUtil.authentication gate.
 */

package com.sentaroh.android.SMBSync2

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.CheckedTextView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.sentaroh.android.Utilities.NotifyEvent
import com.sentaroh.android.Utilities.Preference.DirectorySelectPreferenceCompat
import com.sentaroh.smbsync2.sync.SyncConflictPolicyResolver
import java.text.SimpleDateFormat

class SettingsFragment : PreferenceFragmentCompat() {
    private lateinit var mGp: GlobalParameters
    private var mUtil: CommonUtilities? = null

    private var mCurrentScreenTheme = Constants.SMBSYNC2_SCREEN_THEME_STANDARD
    private var mCurrentThemeLanguage = Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM
    private var mCurrentFontScaleFactor: String? = null

    // ---- lifecycle --------------------------------------------------------

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mGp = GlobalWorkArea.getGlobalParameters(context)
        if (mUtil == null) {
            mUtil = CommonUtilities(context, "SettingsFragment", mGp, null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (mUtil == null) {
            mUtil = CommonUtilities(requireContext(), "SettingsFragment", mGp, null)
        }
    }

    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        addPreferencesFromResource(R.xml.settings_frag)
        // phase32 fold navigation: when launched for a NESTED
        // PreferenceScreen (the Advanced SMB fold), re-bind this
        // fragment to that sub-screen so only its children render.
        val rootKeyArg = arguments?.getString(ARG_ROOT_KEY)
        if (rootKeyArg != null) {
            val nested = findPreference<androidx.preference.PreferenceScreen>(rootKeyArg)
            if (nested != null) preferenceScreen = nested
            if (rootKeyArg == SMB_ADVANCED_FOLD_KEY) {
                requireActivity().setTitle(R.string.settings_smb_advanced_fold_title)
            }
        } else {
            requireActivity().setTitle(R.string.settings_main_title)
        }
        val sharedPref =
            androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(requireContext())

        mCurrentScreenTheme =
            sharedPref.getString(getString(R.string.settings_screen_theme), Constants.SMBSYNC2_SCREEN_THEME_STANDARD)!!
        mCurrentThemeLanguage =
            LanguagePreferenceCodec.toLanguageCode(
                sharedPref.getString(
                    getString(R.string.settings_screen_theme_language),
                    Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM,
                ),
            )
        mCurrentFontScaleFactor =
            sharedPref.getString(
                getString(R.string.settings_display_font_scale_factor),
                GlobalParameters.FONT_SCALE_FACTOR_NORMAL,
            )

        buildSummaries()

        preferenceScreen.sharedPreferences
            ?.registerOnSharedPreferenceChangeListener(sharedPrefListener)
    }

    override fun onDestroy() {
        preferenceScreen.sharedPreferences
            ?.unregisterOnSharedPreferenceChangeListener(sharedPrefListener)
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        // phase32-review: a back-stack pop restores this fragment WITHOUT
        // re-running onCreatePreferences — without this re-assert the root
        // screen kept the fold's action-bar title after BACK returned from
        // the Advanced SMB Options sub-screen (device-proven: title node
        // still read the fold title over the root list).
        val rootKeyArg = arguments?.getString(ARG_ROOT_KEY)
        if (rootKeyArg == SMB_ADVANCED_FOLD_KEY) {
            requireActivity().setTitle(R.string.settings_smb_advanced_fold_title)
        } else {
            requireActivity().setTitle(R.string.settings_main_title)
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // phase30/32: the password subscreen hosts credential surfaces.
        // The absorbed ActivityPasswordSettings panel is a Dialog that
        // owns its own FLAG_SECURE window (see showPasswordPanel); the
        // host window itself is NOT flagged — pairing discipline
        // (phase31 lesson: flagging lives with the credential surface's
        // open/close edges).
    }

    // ---- preference dialog hosting (DirectorySelectPreferenceCompat) ------

    override fun onDisplayPreferenceDialog(preference: Preference) {
        if (preference is DirectorySelectPreferenceCompat) {
            // targetFragment links the dialog's lifecycle to this
            // fragment; the modern replacement (fragment result APIs)
            // is unnecessary — the androidx PreferenceDialogFragment
            // pattern itself still routes through targetFragment.
            val dlg =
                DirectorySelectPreferenceCompat.CompatDialog
                    .newInstance(preference.key)
            @Suppress("DEPRECATION")
            dlg.setTargetFragment(this, 0)
            dlg.show(parentFragmentManager, "androidx.preference.PreferenceFragment.DIALOG")
        } else {
            super.onDisplayPreferenceDialog(preference)
        }
    }

    // ---- initial summaries + click flows -----------------------------------

    private fun buildSummaries() {
        val sharedPref =
            androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(requireContext())
        // every key row: derive summaries + enable-gates from the store
        for (k in allRowKeys()) applyKey(sharedPref, k)
        setupClickFlows()
    }

    private fun allRowKeys(): List<String> =
        listOf(
            getString(R.string.settings_error_option),
            getString(R.string.settings_wifi_lock),
            getString(R.string.settings_sync_history_log),
            getString(R.string.settings_force_screen_on_while_sync),
            getString(R.string.settings_no_compress_file_type),
            getString(R.string.settings_mgt_dir),
            getString(R.string.settings_enable_usb_uuid_list),
            "settings_exit_clean",
            getString(R.string.settings_conflict_bulk_collision_limit),
            "settings_sync_message_use_standard_text_view",
            getString(R.string.settings_screen_theme),
            getString(R.string.settings_screen_theme_language),
            getString(R.string.settings_screen_theme_week_number),
            getString(R.string.settings_display_font_scale_factor),
            getString(R.string.settings_device_orientation_portrait),
            getString(R.string.settings_device_orientation_landscape_tablet),
            getString(R.string.settings_dim_screen_on_while_sync),
            getString(R.string.settings_suppress_warning_app_specific_dir),
            getString(R.string.settings_notification_message_when_sync_ended),
            getString(R.string.settings_playback_ringtone_when_sync_ended),
            getString(R.string.settings_vibrate_when_sync_ended),
            getString(R.string.settings_smb_lm_compatibility),
            getString(R.string.settings_smb_use_extended_security),
            getString(R.string.settings_smb_disable_plain_text_passwords),
            "settings_smb_client_reponse_timeout",
            "settings_log_option",
            "settings_put_logcat_option",
            "settings_log_level",
            "settings_log_file_max_count",
            getString(R.string.settings_security_application_password),
        )

    private fun setupClickFlows() {
        // SMB restore-defaults row (the legacy
        // settings_smb_set_default_value PreferenceScreen click listener)
        findPref("settings_smb_set_default_value")
            ?.setOnPreferenceClickListener {
                val sharedPref =
                    androidx.preference.PreferenceManager
                        .getDefaultSharedPreferences(requireContext())
                sharedPref
                    .edit()
                    .putBoolean(getString(R.string.settings_smb_use_extended_security), true)
                    .commit()
                sharedPref
                    .edit()
                    .putBoolean(getString(R.string.settings_smb_disable_plain_text_passwords), false)
                    .commit()
                sharedPref
                    .edit()
                    .putString(getString(R.string.settings_smb_lm_compatibility), "3")
                    .commit()
                sharedPref
                    .edit()
                    .putString("settings_smb_client_reponse_timeout", "30000")
                    .commit()
                true
            }
        // Security password row: absorb ActivityPasswordSettings in-place
        findPref(getString(R.string.settings_security_application_password))
            ?.setOnPreferenceClickListener {
                showApplicationPasswordSettings()
                true
            }
    }

    private fun findPref(key: String): Preference? = findPreference<Preference>(key)

    // ---- per-key summary/gate logic (legacy checkSettingValue) ------------

    // Idempotent: derives summary + enable-gate purely from the store. At
    // init it renders current values; from the change listener it refreshes
    // the touched row. The relaunch triggers compare against the values
    // captured at onCreate (mCurrent*) — at init they are equal, so no
    // spurious relaunch can fire.
    private fun applyKey(
        sharedPref: SharedPreferences,
        key: String,
    ): Boolean {
        val prefKey: Preference? = findPreference<Preference>(key)
        val c: Context = requireContext()
        if (key == c.getString(R.string.settings_playback_ringtone_when_sync_ended)) {
            val v = sharedPref.getString(key, "0")!!
            prefKey?.summary =
                when (v) {
                    Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ALWAYS -> {
                        c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_always)
                    }

                    Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ERROR -> {
                        c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_error)
                    }

                    Constants.SMBSYNC2_RINGTONE_NOTIFICATION_SUCCESS -> {
                        c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_success)
                    }

                    else -> {
                        c.getString(R.string.settings_playback_ringtone_when_sync_ended_summary_no)
                    }
                }
            return true
        }
        if (key == c.getString(R.string.settings_vibrate_when_sync_ended)) {
            val v = sharedPref.getString(key, "0")!!
            prefKey?.summary =
                when (v) {
                    Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ALWAYS -> {
                        c.getString(R.string.settings_vibrate_when_sync_ended_summary_always)
                    }

                    Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ERROR -> {
                        c.getString(R.string.settings_vibrate_when_sync_ended_summary_error)
                    }

                    Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_SUCCESS -> {
                        c.getString(R.string.settings_vibrate_when_sync_ended_summary_success)
                    }

                    else -> {
                        c.getString(R.string.settings_vibrate_when_sync_ended_summary_no)
                    }
                }
            return true
        }
        if (key == c.getString(R.string.settings_notification_message_when_sync_ended)) {
            val v = sharedPref.getString(key, "1")!!
            prefKey?.summary =
                when (v) {
                    Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS -> {
                        c.getString(R.string.settings_notification_message_when_sync_ended_summary_always)
                    }

                    Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ERROR -> {
                        c.getString(R.string.settings_notification_message_when_sync_ended_summary_error)
                    }

                    Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_SUCCESS -> {
                        c.getString(R.string.settings_notification_message_when_sync_ended_summary_success)
                    }

                    else -> {
                        c.getString(R.string.settings_notification_message_when_sync_ended_summary_no)
                    }
                }
            return true
        }
        if (key == c.getString(R.string.settings_no_compress_file_type)) {
            if (sharedPref.getString(key, "") == "") {
                sharedPref.edit().putString(key, GlobalParameters.DEFAULT_NOCOMPRESS_FILE_TYPE).commit()
            }
            prefKey?.summary = sharedPref.getString(key, GlobalParameters.DEFAULT_NOCOMPRESS_FILE_TYPE)
            return true
        }
        if (key == c.getString(R.string.settings_mgt_dir)) {
            // legacy parity: the row is DISABLED when external storage is
            // unavailable (the directory picker cannot browse).
            if (!com.sentaroh.android.Utilities.LocalMountPoint
                    .isExternalStorageAvailable()
            ) {
                prefKey?.isEnabled = false
            }
            prefKey?.summary = sharedPref.getString(key, mGp.getManagementDirectory(c))
            return true
        }
        if (key == c.getString(R.string.settings_conflict_bulk_collision_limit)) {
            // phase34: expert row — summary carries the translated
            // explanation WITH the EFFECTIVE value (the log-file-max
            // pattern), parsed through the same resolver function the
            // engine reads (empty/garbage -> default 25, negative ->
            // 0 = disabled): display and engine can never diverge.
            val effective =
                SyncConflictPolicyResolver.parseBulkLimit(sharedPref.getString(key, "")!!)
            prefKey?.summary =
                String.format(
                    c.getString(R.string.settings_conflict_bulk_collision_limit_summary),
                    effective.toString(),
                )
            // androidx.preference 1.2.1 ignores android:inputType on
            // EditTextPreference (styleable declares only
            // useSimpleSummaryProvider; issuetracker 37076470 class) —
            // bind the numeric keyboard programmatically instead.
            (prefKey as? EditTextPreference)?.setOnBindEditTextListener { editText ->
                editText.inputType = InputType.TYPE_CLASS_NUMBER
            }
            return true
        }
        if (key == c.getString(R.string.settings_screen_theme)) {
            val tid = sharedPref.getString(key, "0")!!
            val wlLabel = c.resources.getStringArray(R.array.settings_screen_theme_list_entries)
            prefKey?.summary = wlLabel[Integer.parseInt(tid)]
            if (tid != mCurrentScreenTheme) {
                mCurrentScreenTheme = tid
                relaunchSettings()
            }
            return true
        }
        if (key == c.getString(R.string.settings_screen_theme_language)) {
            val langValue =
                LanguagePreferenceCodec.toLanguageCode(sharedPref.getString(key, Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM)!!)
            prefKey?.summary = GlobalParameters.languageEntryLabel(c, langValue)
            if (langValue != mCurrentThemeLanguage) {
                GlobalParameters.applyLanguagePreference(activity, langValue)
                mGp.loadLanguagePreference(c)
                relaunchSettings()
            }
            return true
        }
        if (key == c.getString(R.string.settings_display_font_scale_factor)) {
            val fontScaleId = sharedPref.getString(key, GlobalParameters.FONT_SCALE_FACTOR_NORMAL)!!
            val labels = c.resources.getStringArray(R.array.settings_display_font_scale_factor_list_entries)
            prefKey?.summary = labels[Integer.parseInt(fontScaleId)]
            if (fontScaleId != mCurrentFontScaleFactor) {
                mCurrentFontScaleFactor = fontScaleId
                GlobalParameters.setDisplayFontScale(c, mCurrentFontScaleFactor)
                relaunchSettings()
            }
            return true
        }
        if (key == c.getString(R.string.settings_screen_theme_week_number)) {
            val tid = sharedPref.getString(key, GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_DEFAULT)!!
            val wkMsgs = c.resources.getStringArray(R.array.settings_screen_theme_week_number_list_entries)
            val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm:ss")
            val cTime = System.currentTimeMillis()
            val cDate = sdf.format(cTime)
            val cWno = GlobalParameters.getWeekNumber(tid, cTime).toString()
            val index =
                when (tid) {
                    GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_USA -> 1
                    GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO -> 2
                    GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ME -> 3
                    else -> 0
                }
            prefKey?.summary = wkMsgs[index] + "\n" +
                c.getString(R.string.settings_screen_theme_week_number_current_date, cDate, cWno)
            return true
        }
        if (key == c.getString(R.string.settings_device_orientation_portrait)) {
            val forcePortrait = sharedPref.getBoolean(key, false)
            val tabletLand =
                findPreference<Preference>(c.getString(R.string.settings_device_orientation_landscape_tablet))
            tabletLand?.isEnabled = !forcePortrait
            return true
        }
        if (key == c.getString(R.string.settings_smb_lm_compatibility)) {
            val lmc = sharedPref.getString(key, "3")!!
            val extSec =
                findPreference<CheckBoxPreference>(c.getString(R.string.settings_smb_use_extended_security))
            if (lmc == "3" || lmc == "4") {
                extSec?.isEnabled = false
            } else {
                extSec?.isEnabled = true
            }
            prefKey?.summary = lmc
            return true
        }
        if (key == "settings_smb_client_reponse_timeout") {
            prefKey?.summary = (sharedPref.getString(key, "30000") ?: "30000") + " Millis"
            return true
        }
        if (key == "settings_log_level") {
            val wlLabel = c.resources.getStringArray(R.array.settings_log_level_list_entries)
            prefKey?.summary = wlLabel[Integer.parseInt(sharedPref.getString(key, "0")!!)]
            return true
        }
        if (key == "settings_log_file_max_count") {
            prefKey?.summary =
                String.format(
                    c.getString(R.string.settings_log_file_max_count_summary),
                    sharedPref.getString(key, "10"),
                )
            return true
        }
        if (key == c.getString(R.string.settings_security_application_password)) {
            updateSecurityRowSummary()
            return true
        }
        return false
    }

    // ---- change listener (summaries + relaunch flows) ----------------------

    private val sharedPrefListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null) {
                val sharedPref =
                    androidx.preference.PreferenceManager
                        .getDefaultSharedPreferences(requireContext())
                applyKey(sharedPref, key)
            }
        }

    private fun relaunchSettings() {
        requireActivity().finish()
        val intent = Intent(requireContext(), ActivitySettings::class.java)
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    // ---- absorbed ActivityPasswordSettings ---------------------------------

    private fun showApplicationPasswordSettings() {
        val c = requireContext()
        val ntfyAuth = NotifyEvent(c)
        ntfyAuth.setListener(
            object : NotifyEvent.NotifyEventListener {
                override fun positiveResponse(
                    context: Context,
                    objects: Array<Any?>?,
                ) {
                    showPasswordPanel()
                }

                override fun negativeResponse(
                    context: Context,
                    objects: Array<Any?>?,
                ) {}
            },
        )
        ApplicationPasswordUtil.applicationPasswordAuthentication(
            mGp,
            activity,
            parentFragmentManager,
            mUtil,
            true,
            ntfyAuth,
            ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_INVOKE_SECURITY_SETTINGS,
        )
    }

    private fun showPasswordPanel() {
        val c = requireContext()
        val sharedPref =
            androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(c)
        val pd = android.app.Dialog(requireActivity(), mGp.applicationTheme)
        pd.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        // phase30 credential-surface hardening (carried over from the
        // absorbed activity): no screenshots/recents of this panel
        pd.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        pd.setContentView(R.layout.preference_application_password_dlg)

        val prefView = pd.findViewById<LinearLayout>(R.id.preference_application_password_dlg_view)
        prefView.visibility = LinearLayout.INVISIBLE

        val util = CommonUtilities(requireActivity(), "AppPswd", mGp, parentFragmentManager)

        val appPswdMsg = pd.findViewById<TextView>(R.id.preference_application_password_password_status)
        val btnCreate = pd.findViewById<Button>(R.id.preference_application_password_create_button)
        val btnChange = pd.findViewById<Button>(R.id.preference_application_password_change_button)
        val btnRemove = pd.findViewById<Button>(R.id.preference_application_password_remove_button)

        val ctvTimeOut = pd.findViewById<CheckedTextView>(R.id.preference_application_password_setting_time_out)
        val ctvAppStartup = pd.findViewById<CheckedTextView>(R.id.preference_application_password_setting_use_app_startup)
        val ctvUseEditTask = pd.findViewById<CheckedTextView>(R.id.preference_application_password_setting_use_edit_task)
        val ctvUseExportTask = pd.findViewById<CheckedTextView>(R.id.preference_application_password_setting_use_export_task)
        val ctvInitSmbAccount = pd.findViewById<CheckedTextView>(R.id.preference_application_password_setting_init_smb_account_password)

        fun setPswdStatus() {
            val hv = ApplicationPasswordUtil.getApplicationPasswordHashValue(sharedPref)
            if (hv == "") {
                appPswdMsg.text = c.getString(R.string.settings_security_application_password_not_created)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnCreate, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnChange, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnRemove, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvTimeOut, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvAppStartup, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvUseEditTask, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvUseExportTask, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvInitSmbAccount, false)
            } else {
                appPswdMsg.text = c.getString(R.string.settings_security_application_password_created)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnCreate, false)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnChange, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), btnRemove, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvTimeOut, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvAppStartup, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvUseEditTask, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvUseExportTask, true)
                com.sentaroh.android.Utilities.Dialog.CommonDialog
                    .setViewEnabled(requireActivity(), ctvInitSmbAccount, true)
            }
        }

        btnCreate.setOnClickListener {
            val ntfyCreate = NotifyEvent(c)
            ntfyCreate.setListener(
                object : NotifyEvent.NotifyEventListener {
                    override fun positiveResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {
                        val newHv = objects!![0] as String
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, newHv)
                        setPswdStatus()
                        updateSecurityRowSummary()
                    }

                    override fun negativeResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {
                        setPswdStatus()
                    }
                },
            )
            ApplicationPasswordUtil.createApplicationPassword(
                mGp,
                requireActivity(),
                parentFragmentManager,
                util,
                c.getString(R.string.settings_security_application_password_desc_create),
                ntfyCreate,
            )
        }

        btnChange.setOnClickListener {
            val ntfyCreate = NotifyEvent(c)
            ntfyCreate.setListener(
                object : NotifyEvent.NotifyEventListener {
                    override fun positiveResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {
                        val newHv = objects!![0] as String
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, newHv)
                    }

                    override fun negativeResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {
                        setPswdStatus()
                    }
                },
            )
            ApplicationPasswordUtil.createApplicationPassword(
                mGp,
                requireActivity(),
                parentFragmentManager,
                util,
                c.getString(R.string.settings_security_application_password_desc_change),
                ntfyCreate,
            )
        }

        btnRemove.setOnClickListener {
            val ntfyConfirm = NotifyEvent(c)
            ntfyConfirm.setListener(
                object : NotifyEvent.NotifyEventListener {
                    override fun positiveResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, "")
                        setPswdStatus()
                        updateSecurityRowSummary()
                    }

                    override fun negativeResponse(
                        context: Context,
                        objects: Array<Any?>?,
                    ) {}
                },
            )
            util.showCommonDialog(
                true,
                "W",
                c.getString(R.string.settings_security_application_password_confirm_remove),
                "",
                ntfyConfirm,
            )
        }

        fun bindToggle(
            ctv: CheckedTextView,
            read: () -> Boolean,
            write: (Boolean) -> Unit,
        ) {
            ctv.isChecked = read()
            ctv.setOnClickListener { v ->
                val isChecked = !(v as CheckedTextView).isChecked
                v.isChecked = isChecked
                write(isChecked)
                // the toggle feeds the Security row's composite summary —
                // refresh it live (legacy parity: the old panel relaunched
                // through onActivityResult, which re-derived the summary)
                updateSecurityRowSummary()
            }
        }

        bindToggle(
            ctvTimeOut,
            { sharedPref.getBoolean(c.getString(R.string.settings_security_use_auth_timeout), true) },
            { v -> sharedPref.edit().putBoolean(c.getString(R.string.settings_security_use_auth_timeout), v).commit() },
        )
        bindToggle(
            ctvAppStartup,
            { GlobalParameters.readAppStartupPasswordGatePref(c, sharedPref) },
            { v -> GlobalParameters.writeAppStartupPasswordGatePref(c, sharedPref, v) },
        )
        bindToggle(
            ctvUseEditTask,
            { sharedPref.getBoolean(c.getString(R.string.settings_security_application_password_use_edit_task), false) },
            { v ->
                sharedPref.edit().putBoolean(c.getString(R.string.settings_security_application_password_use_edit_task), v).commit()
            },
        )
        bindToggle(
            ctvUseExportTask,
            { sharedPref.getBoolean(c.getString(R.string.settings_security_application_password_use_export_task), false) },
            { v ->
                sharedPref.edit().putBoolean(c.getString(R.string.settings_security_application_password_use_export_task), v).commit()
            },
        )
        bindToggle(
            ctvInitSmbAccount,
            { sharedPref.getBoolean(c.getString(R.string.settings_security_init_smb_account_password), false) },
            { v -> sharedPref.edit().putBoolean(c.getString(R.string.settings_security_init_smb_account_password), v).commit() },
        )

        setPswdStatus()
        prefView.visibility = LinearLayout.VISIBLE
        pd.setCancelable(true)
        pd.show()
    }

    fun updateSecurityRowSummary() {
        val c = requireContext()
        val sharedPref =
            androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(c)
        val prefKey =
            findPreference<Preference>(c.getString(R.string.settings_security_application_password))
        val hv = ApplicationPasswordUtil.getApplicationPasswordHashValue(sharedPref)
        var contents = ""
        if (hv == "") {
            contents = c.getString(R.string.settings_security_application_password_not_created)
        } else {
            contents = "-" + c.getString(R.string.settings_security_application_password_created)
            if (sharedPref.getBoolean(c.getString(R.string.settings_security_use_auth_timeout), true)) {
                contents += "\n-" + c.getString(R.string.settings_security_use_auth_timeout_title)
            }
            if (GlobalParameters.readAppStartupPasswordGatePref(c, sharedPref)) {
                contents += "\n-" + c.getString(R.string.settings_security_application_password_use_app_startup_title)
            }
            if (sharedPref.getBoolean(c.getString(R.string.settings_security_application_password_use_edit_task), false)) {
                contents += "\n-" + c.getString(R.string.settings_security_application_password_use_edit_task_title)
            }
            if (sharedPref.getBoolean(c.getString(R.string.settings_security_application_password_use_export_task), false)) {
                contents += "\n-" + c.getString(R.string.settings_security_application_password_use_export_task_title)
            }
            if (sharedPref.getBoolean(c.getString(R.string.settings_security_init_smb_account_password), false)) {
                contents += "\n-" + c.getString(R.string.settings_security_init_smb_account_password_title)
            }
        }
        prefKey?.summary = contents
    }

    companion object {
        private const val TAG = "SettingsFragment"

        // literal key of the settings_frag.xml Advanced SMB fold
        // (container row — non-persistent, never a SharedPreferences key)
        const val SMB_ADVANCED_FOLD_KEY = "settings_smb_advanced_fold"

        // when set, the fragment re-binds to the NESTED PreferenceScreen
        // carrying this key (the phase32 fold navigation path)
        private const val ARG_ROOT_KEY = "phase32_root_key"

        @JvmStatic
        fun newInstance(rootKey: String?): SettingsFragment {
            val f = SettingsFragment()
            if (rootKey != null) {
                val b = Bundle()
                b.putString(ARG_ROOT_KEY, rootKey)
                f.arguments = b
            }
            return f
        }
    }
}
