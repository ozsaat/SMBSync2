/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.compose.ui.platform.ComposeView;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.sentaroh.android.SMBSync2.compose.SettingsHost;
import com.sentaroh.android.SMBSync2.compose.SettingsScreenListener;
import com.sentaroh.android.Utilities.LocalMountPoint;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.smbsync2.ui.settings.SettingsEntry;
import com.sentaroh.smbsync2.ui.settings.SettingsKeys;
import com.sentaroh.smbsync2.ui.settings.SettingsLabels;
import com.sentaroh.smbsync2.ui.settings.SettingsUiStateMapper;
import com.sentaroh.smbsync2.ui.settings.SettingsValues;
import com.sentaroh.smbsync2.ui.settings.SettingsViewModel;

/**
 * phase39b: Compose settings host. Replaces the phase32
 * PreferenceFragmentCompat (SettingsFragment + settings_frag.xml) with
 * the Compose settings tree (SettingsHost / SettingsScreen driven by
 * SettingsViewModel + pure SettingsUiStateMapper). Every preference row
 * keeps its S2 frozen SharedPreferences key byte-identical
 * (SettingsKeys) and the legacy summary/enable/relaunch behaviour is
 * carried over 1:1:
 * - per-key summary/enable-gates (ringtone/notification/vibrate
 *   summaries, LM-level extended-security lockout, portrait/tablet
 *   exclusion, language/theme/font relaunch flows, week-number live
 *   computation, log-level labels, mgt-dir seeding/disable);
 * - the SMB restore-defaults action and the Advanced SMB sub-screen
 *   (back returns to the root list);
 * - the absorbed security panel (application password create/change/
 *   remove + five protect-item toggles) behind the same
 *   ApplicationPasswordUtil.authentication gate, still a legacy
 *   FLAG_SECURE Dialog until the phase39 polish pass;
 * - the SMB timeout literal key typo (settings_smb_client_reponse_timeout)
 *   and other legacy hardcoded literal keys stay byte-identical.
 */
public class ActivitySettings extends AppCompatActivity {

    private static final String STATE_ADVANCED = "phase39b_advanced";

    private GlobalParameters mGp = null;
    private CommonUtilities mUtil = null;
    private SettingsKeys mKeys = null;
    private SettingsLabels mLabels = null;
    private SettingsViewModel mViewModel = null;
    private SharedPreferences mSharedPref = null;

    private boolean mAdvanced = false;
    private String mCurrentScreenTheme = Constants.SMBSYNC2_SCREEN_THEME_STANDARD;
    private String mCurrentThemeLanguage = Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;
    private String mCurrentFontScaleFactor = GlobalParameters.FONT_SCALE_FACTOR_NORMAL;

    private final SharedPreferences.OnSharedPreferenceChangeListener mPrefChangeListener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
                    publishState();
                }
            };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        Context c = ActivitySettings.this;
        mGp = GlobalWorkArea.getGlobalParameters(c);
        mKeys = SettingsKeys.fromContext(c);
        mLabels = SettingsLabels.fromContext(c);
        mSharedPref = PreferenceManager.getDefaultSharedPreferences(c);
        String theme = mSharedPref.getString(getString(R.string.settings_screen_theme), Constants.SMBSYNC2_SCREEN_THEME_STANDARD);
        if (theme.equals(Constants.SMBSYNC2_SCREEN_THEME_STANDARD)) setTheme(R.style.Main);
        else if (theme.equals(Constants.SMBSYNC2_SCREEN_THEME_LIGHT)) setTheme(R.style.MainLight);
        else if (theme.equals(Constants.SMBSYNC2_SCREEN_THEME_BLACK)) setTheme(R.style.MainBlack);
        // phase33a: dynamic color AFTER setTheme (see Smbsync2Application
        // docblock for why the pre-created MDC callback cannot be used).
        Smbsync2Application.applyDynamicColorIfEnabled(ActivitySettings.this);

        super.onCreate(savedInstanceState);

        mUtil = new CommonUtilities(ActivitySettings.this, "SettingsActivity", mGp, null);
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        if (mGp.settingFixDeviceOrientationToPortrait)
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        if (savedInstanceState != null)
            mAdvanced = savedInstanceState.getBoolean(STATE_ADVANCED, false);
        mCurrentScreenTheme = theme;
        mCurrentThemeLanguage = LanguagePreferenceCodec.toLanguageCode(
                mSharedPref.getString(getString(R.string.settings_screen_theme_language),
                        Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM));
        mCurrentFontScaleFactor = mSharedPref.getString(
                getString(R.string.settings_display_font_scale_factor),
                GlobalParameters.FONT_SCALE_FACTOR_NORMAL);

        // legacy init seeding parity: SettingsFragment.applyKey seeded the
        // no-compress list when empty on every settings open.
        String ncKey = mKeys.keyFor(SettingsEntry.NO_COMPRESS_FILE_TYPE);
        if (mSharedPref.getString(ncKey, "").equals("")) {
            mSharedPref.edit().putString(ncKey, GlobalParameters.DEFAULT_NOCOMPRESS_FILE_TYPE).commit();
        }

        mViewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        setTitle(mAdvanced ? R.string.settings_smb_advanced_fold_title : R.string.settings_main_title);

        SettingsScreenListener listener = new SettingsScreenListenerImpl();
        ComposeView composeView = SettingsHost.createView(
                ActivitySettings.this, mCurrentScreenTheme, mGp.settingUseDynamicColor, mViewModel, listener);
        setContentView(composeView);
        publishState();

        mSharedPref.registerOnSharedPreferenceChangeListener(mPrefChangeListener);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mAdvanced) {
                    showRootScreen();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_ADVANCED, mAdvanced);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        setTitle(mAdvanced ? R.string.settings_smb_advanced_fold_title : R.string.settings_main_title);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        // refresh the orientation-pref gate every foreground pass (the
        // legacy screen applied it in onCreate only; the phase30/31
        // single-activity flow can toggle the pref while we are paused)
        if (mGp.settingFixDeviceOrientationToPortrait)
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }

    @Override
    public final void onStop() {
        super.onStop();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }

    @Override
    public final void onDestroy() {
        mSharedPref.unregisterOnSharedPreferenceChangeListener(mPrefChangeListener);
        super.onDestroy();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }

    private void publishState() {
        SettingsValues values = SettingsValues.fromPreferences(
                mSharedPref, mKeys,
                mGp.getManagementDirectory(this),
                LocalMountPoint.isExternalStorageAvailable());
        mViewModel.publish(SettingsUiStateMapper.buildState(
                values, mLabels, mAdvanced, System.currentTimeMillis()));
    }

    private void handleChange(SettingsEntry entry) {
        publishState();
        if (entry == SettingsEntry.SCREEN_THEME) {
            String newTheme = mSharedPref.getString(
                    mKeys.keyFor(SettingsEntry.SCREEN_THEME), Constants.SMBSYNC2_SCREEN_THEME_STANDARD);
            if (newTheme != null && !newTheme.equals(mCurrentScreenTheme)) {
                mCurrentScreenTheme = newTheme;
                relaunchSettings();
            }
        } else if (entry == SettingsEntry.SCREEN_THEME_LANGUAGE) {
            String langValue = LanguagePreferenceCodec.toLanguageCode(
                    mSharedPref.getString(mKeys.keyFor(SettingsEntry.SCREEN_THEME_LANGUAGE),
                            Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM));
            if (!langValue.equals(mCurrentThemeLanguage)) {
                mCurrentThemeLanguage = langValue;
                GlobalParameters.applyLanguagePreference(ActivitySettings.this, langValue);
                mGp.loadLanguagePreference(ActivitySettings.this);
                relaunchSettings();
            }
        } else if (entry == SettingsEntry.DISPLAY_FONT_SCALE_FACTOR) {
            String fontScaleId = mSharedPref.getString(
                    mKeys.keyFor(SettingsEntry.DISPLAY_FONT_SCALE_FACTOR),
                    GlobalParameters.FONT_SCALE_FACTOR_NORMAL);
            if (fontScaleId != null && !fontScaleId.equals(mCurrentFontScaleFactor)) {
                mCurrentFontScaleFactor = fontScaleId;
                GlobalParameters.setDisplayFontScale(ActivitySettings.this, mCurrentFontScaleFactor);
                relaunchSettings();
            }
        }
    }

    private void relaunchSettings() {
        finish();
        Intent intent = new Intent(ActivitySettings.this, ActivitySettings.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void showRootScreen() {
        mAdvanced = false;
        setTitle(R.string.settings_main_title);
        publishState();
    }

    private void showAdvancedScreen() {
        mAdvanced = true;
        setTitle(R.string.settings_smb_advanced_fold_title);
        publishState();
    }

    private void restoreSmbDefaults() {
        mSharedPref.edit()
                .putBoolean(getString(R.string.settings_smb_use_extended_security), true)
                .putBoolean(getString(R.string.settings_smb_disable_plain_text_passwords), false)
                .putString(getString(R.string.settings_smb_lm_compatibility), "3")
                .putString("settings_smb_client_reponse_timeout", "30000")
                .commit();
        publishState();
    }

    private class SettingsScreenListenerImpl implements SettingsScreenListener {
        @Override
        public void onCheckboxChanged(SettingsEntry entry, boolean checked) {
            mSharedPref.edit().putBoolean(mKeys.keyFor(entry), checked).commit();
            handleChange(entry);
        }

        @Override
        public void onValueSelected(SettingsEntry entry, String value) {
            mSharedPref.edit().putString(mKeys.keyFor(entry), value).commit();
            handleChange(entry);
        }

        @Override
        public void onEditValueConfirmed(SettingsEntry entry, String value) {
            mSharedPref.edit().putString(mKeys.keyFor(entry), value).commit();
            handleChange(entry);
        }

        @Override
        public void onDirectorySelected(String value) {
            mSharedPref.edit().putString(mKeys.keyFor(SettingsEntry.MGT_DIR), value).commit();
            handleChange(SettingsEntry.MGT_DIR);
        }

        @Override
        public void onEntryClicked(SettingsEntry entry) {
            if (entry == SettingsEntry.SMB_ADVANCED_FOLD) {
                showAdvancedScreen();
            } else if (entry == SettingsEntry.SMB_SET_DEFAULT_VALUE) {
                restoreSmbDefaults();
            } else if (entry == SettingsEntry.SECURITY_APPLICATION_PASSWORD) {
                showApplicationPasswordSettings();
            }
        }
    }

    // ---- absorbed ActivityPasswordSettings (legacy FLAG_SECURE Dialog) -----

    private void showApplicationPasswordSettings() {
        Context c = ActivitySettings.this;
        NotifyEvent ntfyAuth = new NotifyEvent(c);
        ntfyAuth.setListener(new NotifyEvent.NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                showPasswordPanel();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        ApplicationPasswordUtil.applicationPasswordAuthentication(
                mGp,
                ActivitySettings.this,
                getSupportFragmentManager(),
                mUtil,
                true,
                ntfyAuth,
                ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_INVOKE_SECURITY_SETTINGS);
    }

    private void showPasswordPanel() {
        final Context c = ActivitySettings.this;
        final SharedPreferences sharedPref = PreferenceManager.getDefaultSharedPreferences(c);
        final Dialog pd = new Dialog(ActivitySettings.this, mGp.applicationTheme);
        pd.requestWindowFeature(Window.FEATURE_NO_TITLE);
        // phase30 credential-surface hardening: no screenshots/recents of
        // this panel
        pd.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        pd.setContentView(R.layout.preference_application_password_dlg);

        final LinearLayout prefView = (LinearLayout) pd.findViewById(R.id.preference_application_password_dlg_view);
        prefView.setVisibility(LinearLayout.INVISIBLE);

        final CommonUtilities util = new CommonUtilities(ActivitySettings.this, "AppPswd", mGp, getSupportFragmentManager());

        final TextView appPswdMsg = (TextView) pd.findViewById(R.id.preference_application_password_password_status);
        final Button btnCreate = (Button) pd.findViewById(R.id.preference_application_password_create_button);
        final Button btnChange = (Button) pd.findViewById(R.id.preference_application_password_change_button);
        final Button btnRemove = (Button) pd.findViewById(R.id.preference_application_password_remove_button);

        final CheckedTextView ctvTimeOut = (CheckedTextView) pd.findViewById(R.id.preference_application_password_setting_time_out);
        final CheckedTextView ctvAppStartup = (CheckedTextView) pd.findViewById(R.id.preference_application_password_setting_use_app_startup);
        final CheckedTextView ctvUseEditTask = (CheckedTextView) pd.findViewById(R.id.preference_application_password_setting_use_edit_task);
        final CheckedTextView ctvUseExportTask = (CheckedTextView) pd.findViewById(R.id.preference_application_password_setting_use_export_task);
        final CheckedTextView ctvInitSmbAccount = (CheckedTextView) pd.findViewById(R.id.preference_application_password_setting_init_smb_account_password);

        final Runnable setPswdStatus = new Runnable() {
            @Override
            public void run() {
                String hv = ApplicationPasswordUtil.getApplicationPasswordHashValue(sharedPref);
                boolean created = !hv.equals("");
                if (!created) {
                    appPswdMsg.setText(c.getString(R.string.settings_security_application_password_not_created));
                } else {
                    appPswdMsg.setText(c.getString(R.string.settings_security_application_password_created));
                }
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, btnCreate, !created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, btnChange, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, btnRemove, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, ctvTimeOut, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, ctvAppStartup, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, ctvUseEditTask, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, ctvUseExportTask, created);
                com.sentaroh.android.Utilities.Dialog.CommonDialog.setViewEnabled(ActivitySettings.this, ctvInitSmbAccount, created);
            }
        };

        btnCreate.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                NotifyEvent ntfyCreate = new NotifyEvent(c);
                ntfyCreate.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        String newHv = (String) objects[0];
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, newHv);
                        setPswdStatus.run();
                        publishState();
                    }

                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                        setPswdStatus.run();
                    }
                });
                ApplicationPasswordUtil.createApplicationPassword(
                        mGp,
                        ActivitySettings.this,
                        getSupportFragmentManager(),
                        util,
                        c.getString(R.string.settings_security_application_password_desc_create),
                        ntfyCreate);
            }
        });

        btnChange.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                NotifyEvent ntfyCreate = new NotifyEvent(c);
                ntfyCreate.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        String newHv = (String) objects[0];
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, newHv);
                        setPswdStatus.run();
                        publishState();
                    }

                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                        setPswdStatus.run();
                    }
                });
                ApplicationPasswordUtil.createApplicationPassword(
                        mGp,
                        ActivitySettings.this,
                        getSupportFragmentManager(),
                        util,
                        c.getString(R.string.settings_security_application_password_desc_change),
                        ntfyCreate);
            }
        });

        btnRemove.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                NotifyEvent ntfyConfirm = new NotifyEvent(c);
                ntfyConfirm.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        ApplicationPasswordUtil.saveApplicationPasswordHashValue(mGp, sharedPref, "");
                        setPswdStatus.run();
                        publishState();
                    }

                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                    }
                });
                util.showCommonDialog(
                        true,
                        "W",
                        c.getString(R.string.settings_security_application_password_confirm_remove),
                        "",
                        ntfyConfirm);
            }
        });

        bindPasswordToggle(ctvTimeOut, new PasswordToggle() {
            @Override
            public boolean read() {
                return sharedPref.getBoolean(mKeys.useAuthTimeout, true);
            }

            @Override
            public void write(boolean value) {
                sharedPref.edit().putBoolean(mKeys.useAuthTimeout, value).commit();
            }
        });
        bindPasswordToggle(ctvAppStartup, new PasswordToggle() {
            @Override
            public boolean read() {
                return GlobalParameters.readAppStartupPasswordGatePref(c, sharedPref);
            }

            @Override
            public void write(boolean value) {
                GlobalParameters.writeAppStartupPasswordGatePref(c, sharedPref, value);
            }
        });
        bindPasswordToggle(ctvUseEditTask, new PasswordToggle() {
            @Override
            public boolean read() {
                return sharedPref.getBoolean(mKeys.useEditTask, false);
            }

            @Override
            public void write(boolean value) {
                sharedPref.edit().putBoolean(mKeys.useEditTask, value).commit();
            }
        });
        bindPasswordToggle(ctvUseExportTask, new PasswordToggle() {
            @Override
            public boolean read() {
                return sharedPref.getBoolean(mKeys.useExportTask, false);
            }

            @Override
            public void write(boolean value) {
                sharedPref.edit().putBoolean(mKeys.useExportTask, value).commit();
            }
        });
        bindPasswordToggle(ctvInitSmbAccount, new PasswordToggle() {
            @Override
            public boolean read() {
                return sharedPref.getBoolean(mKeys.initSmbAccount, false);
            }

            @Override
            public void write(boolean value) {
                sharedPref.edit().putBoolean(mKeys.initSmbAccount, value).commit();
            }
        });

        setPswdStatus.run();
        prefView.setVisibility(LinearLayout.VISIBLE);
        pd.setCancelable(true);
        pd.show();
    }

    private interface PasswordToggle {
        boolean read();

        void write(boolean value);
    }

    private void bindPasswordToggle(final CheckedTextView ctv, final PasswordToggle toggle) {
        ctv.setChecked(toggle.read());
        ctv.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                boolean isChecked = !((CheckedTextView) v).isChecked();
                ((CheckedTextView) v).setChecked(isChecked);
                toggle.write(isChecked);
                // the toggle feeds the Security row's composite summary
                publishState();
            }
        });
    }
}
