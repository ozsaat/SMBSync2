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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.PreferenceManager;


/**
 * phase32: the modernised settings host. The deprecated framework
 * PreferenceActivity (headers multipane map, six child
 * PreferenceFragments) is replaced by AppCompatActivity + ONE
 * androidx PreferenceFragmentCompat (SettingsFragment) hosting the
 * single settings_frag.xml tree — the phase31-review multipane
 * fragments are gone with it.
 *
 * The phase29 legacy locale shim (attachBaseContext setNewLocale wrap,
 * kept BY DECISION while this class was a framework PreferenceActivity
 * AppCompatDelegate cannot locale-overlay) is RETIRED here:
 * AppCompatActivity receives the per-app locales natively through its
 * AppCompatDelegate on every tier (the appcompat autoStoreLocales
 * backing store below 33, the system store on 33+).
 *
 * The locale-hardcoded tablet multipane widths (en=500dp, fr=540dp,
 * ja=500dp, ru=1000dp — translation-length tuning baked into code that
 * no longer has a multipane to size) are DEAD with the framework
 * screen; isTablet() had zero remaining consumers (verified) and is
 * deleted with it. The landscape-force preference
 * (settings_device_orientation_landscape_tablet) keeps its readers in
 * GlobalParameters/debug dumps — unaffected.
 */
public class ActivitySettings extends AppCompatActivity
        implements PreferenceFragmentCompat.OnPreferenceStartScreenCallback {

    private GlobalParameters mGp = null;
    private CommonUtilities mUtil = null;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        Context c = ActivitySettings.this;
        mGp = GlobalWorkArea.getGlobalParameters(c);
        SharedPreferences sharedPref = PreferenceManager.getDefaultSharedPreferences(c);
        String theme = sharedPref.getString(getString(R.string.settings_screen_theme), Constants.SMBSYNC2_SCREEN_THEME_STANDARD);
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

        setContentView(R.layout.activity_settings);
        if (savedInstanceState == null) {
            FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
            ft.replace(R.id.settings_fragment_container, SettingsFragment.newInstance(null));
            ft.commit();
        }
        setTitle(R.string.settings_main_title);
    }

    // phase32 (review fix): androidx.preference does NOT auto-navigate
    // nested PreferenceScreens — PreferenceScreen.onClick fires
    // onNavigateToScreen, whose handler ladder walks the callback
    // fragment, the parent chain, then the CONTEXT; without this
    // override the "Advanced SMB Options" fold would be an inert row
    // and its five SMB controls unreachable. Swapping in a new
    // SettingsFragment bound to the nested screen's key is the
    // canonical androidx recipe (the sub-screen renders the nested
    // PreferenceScreen's children; the system back key returns).
    @Override
    public boolean onPreferenceStartScreen(PreferenceFragmentCompat caller, PreferenceScreen prefScreen) {
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        Fragment sub = SettingsFragment.newInstance(prefScreen.getKey());
        ft.replace(R.id.settings_fragment_container, sub);
        ft.addToBackStack(null);
        ft.commit();
        return true;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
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
    final public void onStop() {
        super.onStop();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }

    @Override
    final public void onDestroy() {
        super.onDestroy();
        if (mGp.settingDebugLevel > 0)
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }
}
