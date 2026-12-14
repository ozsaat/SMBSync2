package com.sentaroh.android.SMBSync2;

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
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiManager.WifiLock;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.LocaleList;
import android.os.PowerManager;
import android.os.PowerManager.WakeLock;
import android.preference.PreferenceManager;
import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat.BigTextStyle;
import androidx.core.app.NotificationCompat.Builder;
import android.util.DisplayMetrics;
import android.view.View.OnClickListener;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.sentaroh.android.SMBSync2.Log.LogUtil;
import com.sentaroh.android.SMBSync2.SyncConflictPolicyResolver;
import com.sentaroh.android.Utilities.CommonGlobalParms;
import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThreadCtrl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.LoggerWriter;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;

import static android.content.Context.WINDOW_SERVICE;
import static com.sentaroh.android.SMBSync2.Constants.APPLICATION_TAG;
import static com.sentaroh.android.SMBSync2.Constants.LOG_FILE_NAME;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_RINGTONE_NOTIFICATION_ALWAYS;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_BLACK;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_INIT;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_LIGHT;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SCREEN_THEME_STANDARD;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ALWAYS;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_ENABLED_KEY;

public class GlobalParameters extends CommonGlobalParms {
    public boolean debuggable = false;

    public boolean activityIsFinished = true;

    public boolean serviceIsActive = false;

    public boolean activityRestartRequired=false;

    public boolean externalStorageIsMounted = false;
    public boolean externalStorageAccessIsPermitted = false;
    public String internalRootDirectory = "/";
    public String applicationRootDirectory = "/";

    public String profilePassword = "";
    public final String profileKeyPrefix = "*SMBSync2*";
    public final String profileKeyPrefixOld = "*SMBSync*";

    private final static String GRANT_COARSE_LOCATION_REQUIRED_KEY="settings_sync_grant_coarse_location_required";

    // phase30 (S2 read-old/write-new, the phase29-review IT-typo quirk):
    // the IT locale's key-carrying string value for
    // settings_security_application_password_use_app_startup shipped the
    // TYPOED literal "..._startsu" — so under Italian the app-password
    // startup gate read/wrote a DIFFERENT SharedPreferences key than every
    // other locale. The canonical value is now in all 6 locales; every
    // READ goes through this shim (canonical first, then the typoed
    // legacy literal — a pre-phase30 IT install may hold its gate value
    // under it); every WRITE goes canonical, and the first read-migration
    // COPIES a surviving legacy value over so it is never lost. Export
    // always wrote the EN table literal (the settings-file writer ran on
    // the default locale), so imported files are unaffected.
    private final static String APP_STARTUP_PASSWORD_PREF_KEY_LEGACY_IT_TYPO =
            "settings_security_application_password_use_app_startsu";
    public static boolean readAppStartupPasswordGatePref(Context c, SharedPreferences prefs) {
        return readAppStartupPasswordGatePref(
                c.getString(R.string.settings_security_application_password_use_app_startup), prefs);
    }
    public static void writeAppStartupPasswordGatePref(Context c, SharedPreferences prefs, boolean value) {
        writeAppStartupPasswordGatePref(
                c.getString(R.string.settings_security_application_password_use_app_startup), value, prefs);
    }
    // String-key core (JVM-oracle seam — mirrors the AppStartupPrefShimTest
    // harness; Context-bound callers resolve the canonical key above).
    public static boolean readAppStartupPasswordGatePref(String canonical_key, SharedPreferences prefs) {
        if (prefs.contains(canonical_key)) return prefs.getBoolean(canonical_key, false);
        if (prefs.contains(APP_STARTUP_PASSWORD_PREF_KEY_LEGACY_IT_TYPO)) {
            boolean legacy_value = prefs.getBoolean(APP_STARTUP_PASSWORD_PREF_KEY_LEGACY_IT_TYPO, false);
            // one-shot migration: canonicalise without deleting the
            // legacy key (a pre-phase30 IT binary must keep finding its
            // own value on downgrade — deletion would silently flip the
            // gate back under an older build).
            prefs.edit().putBoolean(canonical_key, legacy_value).commit();
            return legacy_value;
        }
        return false;
    }
    public static void writeAppStartupPasswordGatePref(String canonical_key, boolean value, SharedPreferences prefs) {
        prefs.edit().putBoolean(canonical_key, value).commit();
    }

    public ArrayBlockingQueue<SyncRequestItem> syncRequestQueue = new ArrayBlockingQueue<SyncRequestItem>(1000);

    public ThreadCtrl syncThreadConfirm = new ThreadCtrl();
    public ThreadCtrl syncThreadCtrl = new ThreadCtrl();

    public boolean activityIsBackground = true;
    public boolean syncThreadEnabled = true;
    public boolean syncThreadActive = false;
    public boolean syncThreadConfirmWait = false;
    public String syncThreadRequestID = "";
    public String syncThreadRequestIDdisplay = "";

    public ISvcCallback callbackStub = null;

//	public boolean activityIsBackgroud=false;

    public boolean sampleProfileCreateRequired = false;

//    public boolean themeIsLight = true;
    public String settingScreenTheme =SMBSYNC2_SCREEN_THEME_STANDARD;
    public int applicationTheme = -1;
    // phase33a: dynamic color opt-in — read in loadSettingsParms,
    // consumed by Smbsync2Application.applyDynamicColorIfEnabled.
    public boolean settingUseDynamicColor = false;
    public ThemeColorList themeColorList = null;

    public static String settingScreenThemeLanguage = SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;//holds language code (fr, en... or "0" for system default)
    public static String settingScreenThemeLanguageValue = SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;//phase29: language value — a CODE ("en".."it") or "0" for system default (codec-normalised; pre-phase29 index records are read through LanguagePreferenceCodec's shim)
    public static String onStartSettingScreenThemeLanguageValue = SMBSYNC2_SCREEN_THEME_LANGUAGE_INIT;//on first App start, it will be assigned the active language value
    private static final boolean LANGUAGE_LOCALE_USE_NEW_API = true;//set false to force using deprecated setLocale() and not createConfigurationContext() in attachBaseContext

//	public boolean scheduleSyncEnabled=false;
//	public ArrayList<ScheduleItem> scheduleInfoList =new ArrayList<ScheduleItem>();

    //	Settings parameter
    public boolean settingExitClean = true;
    public boolean settingSyncMessageUseStandardTextView =false;
    public int settingDebugLevel = 0;
//    public boolean settingUseLightTheme = false;
    public int settingLogMaxFileCount = 5;
    public String settingMgtFileDir = "", settingLogMsgFilename = LOG_FILE_NAME;
    public boolean settingLogOption = false;
    public int settingLogFileMaxSize = 1024 * 1024 * 20;

    public boolean settingWriteSyncResultLog = true;

    public boolean settingErrorOption = false;
    public boolean settingWifiLockRequired = true;

    public boolean settingEnableUsbUuidList = false;

    public String settingNoCompressFileType = DEFAULT_NOCOMPRESS_FILE_TYPE;
    static final public String DEFAULT_NOCOMPRESS_FILE_TYPE =
            "aac;apk;avi;gif;ico;gz;jar;jpe;jpeg;jpg;m3u;m4a;m4u;mov;movie;mp2;mp3;mpe;mpeg;mpg;mpga;png;qt;ra;ram;svg;tgz;wmv;zip;";

    // phase34: bulk-collision safeguard threshold for the
    // KEEP_BOTH_LADDER conflict policy — once a single destination
    // folder has resolved this many conflicts, the remainder in that
    // folder auto-skip and roll into the end-of-sync alert. 0 disables
    // the safeguard (expert row). Read in loadSettingsParms; consumed
    // by the sync engine via SyncConflictPolicyResolver.bulkAutoSkip.
    public int settingConflictBulkCollisionLimit = SyncConflictPolicyResolver.BULK_COLLISION_LIMIT_DEFAULT;

    public boolean settingSupressAppSpecifiDirWarning = false;
//    public boolean settingSupressLocationServiceWarning =false;
    public boolean settingSuppressShortcutWarning = true;
    public boolean settingFixDeviceOrientationToPortrait = false;
    public boolean settingForceDeviceTabletViewInLandscape = false;

    public String settingSecurityApplicationPasswordHashValue = "";
//    public boolean settingSecurityApplicationPassword = false;
    public boolean settingSecurityApplicationPasswordUseAppStartup = false;
    public boolean settingSecurityApplicationPasswordUseEditTask = false;
    public boolean settingSecurityApplicationPasswordUseExport = false;
    public boolean settingSecurityReinitSmbAccountPasswordValue = false;

    public boolean appPasswordAuthValidated=false;
    public long appPasswordAuthLastTime=0L;

    public boolean settingPreventSyncStartDelay = true;
    public boolean settingScreenOnIfScreenOnAtStartOfSync = false;

    public boolean settingExportedProfileEncryptRequired = true;

    public boolean settingGrantLocationRequired = true;

    public String settingNotificationMessageWhenSyncEnded = SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS;
    public String settingVibrateWhenSyncEnded = SMBSYNC2_VIBRATE_WHEN_SYNC_ENDED_ALWAYS;
    public String settingRingtoneWhenSyncEnded = SMBSYNC2_RINGTONE_NOTIFICATION_ALWAYS;

    public int settingNotificationVolume = 100;

    public boolean settingScheduleSyncEnabled=true;

    public ArrayList<String> forceUsbUuidList =new ArrayList<String>();

    public Handler uiHandler = null;

    public NotificationManager notificationManager = null;
    public boolean notificationEnabled = true;
    public int notificationSmallIcon = R.drawable.ic_48_smbsync_wait;
    public Notification notification = null;
    public Builder notificationBuilder = null;
    public BigTextStyle notificationBigTextStyle = null;
    public Intent notificationIntent = null;
    public PendingIntent notificationPendingIntent = null;
    public String notificationLastShowedMessage = null, notificationLastShowedTitle = "";
    public long notificationLastShowedWhen = 0;
    public String notificationAppName = "";
    //	public boolean notiifcationEnabled=false;
    public long notificationNextShowedTime = 0;
//    public Bitmap notificationLargeIcon = null;

    public ArrayList<SyncMessageItem> syncMessageList = null; //new ArrayList<SyncMessageItem>();
    public boolean freezeMessageViewScroll = false;
    public AdapterSyncMessage syncMessageListAdapter = null;
    public ListView syncMessageListView = null;
    public boolean messageListViewMoveToBottomRequired =false;

    public ArrayList<SyncHistoryItem> syncHistoryList = null;
    public AdapterSyncHistory syncHistoryAdapter = null;
    public ListView syncHistoryListView = null;

    public ArrayList<ScheduleItem> syncScheduleList = null;
    public AdapterScheduleList syncScheduleAdapter = null;
    public ListView syncScheduleListView = null;
    public TextView syncScheduleMessage =null;

    public ArrayList<SyncTaskItem> syncTaskList = null;
    public AdapterSyncTask syncTaskAdapter = null;
    public ListView syncTaskListView = null;
    public TextView syncTaskEmptyMessage=null;

    public TextView scheduleInfoView = null;
    public String scheduleInfoText = "";
    public TextView scheduleErrorView = null;
    public String scheduleErrorText = "";

    public boolean dialogWindowShowed = false;
    public String progressSpinSyncprofText = "", progressSpinMsgText = "";

    public boolean confirmDialogShowed = false;
    public String confirmDialogFilePathPairA = "";
    public long confirmDialogFileLengthPairA = 0L, confirmDialogFileLastModPairA = 0L;
    public String confirmDialogFilePathPairB = "";
    public long confirmDialogFileLengthPairB = 0L, confirmDialogFileLastModPairB = 0L;
    public String confirmDialogMethod = "";
    public String confirmDialogMessage = "";

    public LinearLayout confirmView = null;
    public LinearLayout confirmOverrideView = null;
    public LinearLayout confirmConflictView = null;
    public TextView confirmMsg = null;
    public Button confirmCancel = null;
    public OnClickListener confirmCancelListener = null;
    public Button confirmYes = null;
    public OnClickListener confirmYesListener = null;
    public Button confirmNo = null;
    public OnClickListener confirmNoListener = null;
    public Button confirmYesAll = null;
    public OnClickListener confirmYesAllListener = null;
    public Button confirmNoAll = null;
    public OnClickListener confirmNoAllListener = null;

    public TextView confirmDialogConflictFilePathA=null;
    public TextView confirmDialogConflictFileLengthA=null;
    public TextView confirmDialogConflictFileLastModA=null;
    public TextView confirmDialogConflictFilePathB=null;
    public TextView confirmDialogConflictFileLengthB=null;
    public TextView confirmDialogConflictFileLastModB=null;

    public Button confirmDialogConflictButtonSelectA=null;
    public OnClickListener confirmDialogConflictButtonSelectAListener = null;
    public Button confirmDialogConflictButtonSelectB=null;
    public OnClickListener confirmDialogConflictButtonSelectBListener = null;
    public Button confirmDialogConflictButtonSyncIgnoreFile=null;
    public OnClickListener confirmDialogConflictButtonSyncIgnoreFileListener = null;
    public Button confirmDialogConflictButtonCancelSyncTask=null;
    public OnClickListener confirmDialogConflictButtonCancelSyncTaskListener = null;


    public LinearLayout progressBarView = null;
    public TextView progressBarMsg = null;
    public ProgressBar progressBarPb = null;
    public Button progressBarCancel = null;
    public OnClickListener progressBarCancelListener = null;
    public Button progressBarImmed = null;
    public OnClickListener progressBarImmedListener = null;

    public LinearLayout progressSpinView = null;
    public TextView progressSpinSyncprof = null;
    public TextView progressSpinMsg = null;
    public Button progressSpinCancel = null;
    public OnClickListener progressSpinCancelListener = null;

    public SafManager safMgr = null;

    private static Logger slf4jLog = LoggerFactory.getLogger(GlobalParameters.class);

    public GlobalParameters() {
    }

//    @SuppressLint("Wakelock")
//    @SuppressWarnings("deprecation")
//    @Override
//    public void onCreate() {
//        super.onCreate();
////		Log.v("","onCreate dir="+getFilesDir().toString());
//        c = this.getApplicationContext();
//        uiHandler = new Handler();
//        debuggable = isDebuggable();
//
//        mDimWakeLock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
//                .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "SMBSync2-thread-dim");
//        mPartialWakeLock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
//                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "SMBSync2-thread-partial");
//        WifiManager wm = (WifiManager) c.getSystemService(Context.WIFI_SERVICE);
//        mWifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "SMBSync2-thread");
//
//        internalRootDirectory = Environment.getExternalStorageDirectory().toString();//getInternalStorageRootDirectory();
//        applicationRootDirectory = getFilesDir().toString();
//
//        initStorageStatus();
//
//        initSettingsParms();
//        loadSettingsParms();
//        setLogParms(this);
//
////        scheduleInfoList = ScheduleUtil.loadScheduleData(this);
//    }

    synchronized public void initGlobalParamter(Context c) {
//		Log.v("","onCreate dir="+getFilesDir().toString());
        uiHandler = new Handler();
        debuggable = isDebuggable(c);

        mDimWakeLock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "SMBSync2-thread-dim");
        forceDimScreenWakelock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "SMBSync2-thread-force-dim");
        mPartialWakeLock = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "SMBSync2-thread-partial");
        WifiManager wm = (WifiManager) c.getSystemService(Context.WIFI_SERVICE);
        mWifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "SMBSync2-thread");

        try {
            String fp=c.getExternalFilesDirs(null)[0].getPath();
            internalRootDirectory = fp.substring(0, fp.indexOf("/Android/data"));
        } catch(Exception ex) {
            internalRootDirectory = Environment.getExternalStorageDirectory().toString();
        }
        applicationRootDirectory = c.getFilesDir().toString();

        // phase27 (targetSdk 30): the default management directory moved
        // from the legacy world-readable /storage/emulated/0/SMBSync2 to
        // app-scoped external storage (invisible to other apps). Existing
        // installs pointing at the legacy default are migrated one-time
        // below; a user-chosen custom directory is left untouched.
        migrateLegacyManagementDirectory(c);

        final LogUtil jcifs_ng_lu = new LogUtil(c, "SLF4J", this);

        // phase06: the SMB1-era jcifs.util.LogStream bridge (feeding the
        // "JCIFS-V1" log) is gone with the jcifs-1.3.17 backend; the
        // consolidated org.codelibs:jcifs logs through slf4j, routed by
        // the writer installed below.
        JcifsNgLogWriter jcifs_ng_lw=new JcifsNgLogWriter(jcifs_ng_lu);
        slf4jLog.setWriter(jcifs_ng_lw);

        initStorageStatus(c);

        initSettingsParms(c);
        loadSettingsParms(c);
        setLogParms(c, this);

        if (syncMessageList == null) {
            syncMessageList =CommonUtilities.loadMsgList(this);
        }

//        scheduleInfoList = ScheduleUtil.loadScheduleData(this);
    }

    public void clearParms() {
    }

    @SuppressLint("NewApi")
    public void initStorageStatus(Context c) {
        if (!Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
            externalStorageIsMounted = false;
        } else {
            externalStorageIsMounted = true;
        }

        // phase27 (targetSdk 30): WRITE_EXTERNAL_STORAGE is capped at
        // maxSdkVersion="29" in the manifest, so on API 30+ the runtime
        // check would read DENIED even with All-Files-Access granted —
        // era-guard to the MANAGE_EXTERNAL_STORAGE state instead.
        if (Build.VERSION.SDK_INT >= 30) {
            externalStorageAccessIsPermitted = Environment.isExternalStorageManager();
        } else if (Build.VERSION.SDK_INT >= 23) {
            externalStorageAccessIsPermitted =
                    (c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED);
        } else {
            externalStorageAccessIsPermitted = true;
        }

        refreshMediaDir(c);
    }

    public void refreshMediaDir(Context c) {
        if (safMgr == null) {
            safMgr = new SafManager(c, settingDebugLevel > 1);
            if (settingEnableUsbUuidList) safMgr.setUsbUuidList(forceUsbUuidList);
            safMgr.loadSafFile();
        } else {
            safMgr.setDebugEnabled(settingDebugLevel > 1);
            if (settingEnableUsbUuidList) safMgr.setUsbUuidList(forceUsbUuidList);
            safMgr.loadSafFile();
        }
    }

    public void setLogParms(Context c, GlobalParameters gp) {
        setDebugLevel(gp.settingDebugLevel);
//        setLogcatEnabled(gp.settingPutLogcatOption);
        setLogLimitSize(10 * 1024 * 1024);
        setLogMaxFileCount(gp.settingLogMaxFileCount);
        setLogEnabled(gp.settingLogOption);

        if (Build.VERSION.SDK_INT>=23) setLogDirName(c.getFilesDir()+"/log/");
        else setLogDirName(c.getExternalFilesDir(null)+"/log/");
        setLogFileName(gp.settingLogMsgFilename);
        setApplicationTag(APPLICATION_TAG);
        setLogFileProviderAuth(c.getPackageName()+".provider");
    }

    public void initSettingsParms(Context c) {

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);

        if (prefs.getString(c.getString(R.string.settings_mgt_dir), "-1").equals("-1")) {
            Editor pe = prefs.edit();

            sampleProfileCreateRequired = true;

            pe.putString(c.getString(R.string.settings_mgt_dir), getManagementDirectory(c));

            pe.putBoolean(c.getString(R.string.settings_exit_clean), true);

            pe.putString(c.getString(R.string.settings_smb_lm_compatibility), "3");
            pe.putBoolean(c.getString(R.string.settings_smb_use_extended_security), true);
            pe.putString(c.getString(R.string.settings_smb_client_response_timeout), "30000");
            pe.putBoolean(c.getString(R.string.settings_smb_disable_plain_text_passwords),false);

///*For debug*/pe.putString(c.getString(R.string.settings_log_level), "1").commit();
///*For debug*/pe.putBoolean(c.getString(R.string.settings_log_option), true).commit();

            pe.commit();
        }

        if (!prefs.contains(c.getString(R.string.settings_screen_theme)))
            prefs.edit().putString(c.getString(R.string.settings_screen_theme), SMBSYNC2_SCREEN_THEME_STANDARD).commit();

        // phase33a: dynamic color seeds OFF (the M3 palette replaces
        // nothing until the user opts in — AppUsedTheme/ThemeColorList
        // stay the render truth by default).
        if (!prefs.contains(c.getString(R.string.settings_use_dynamic_color)))
            prefs.edit().putBoolean(c.getString(R.string.settings_use_dynamic_color), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_screen_theme_language)))
            prefs.edit().putString(c.getString(R.string.settings_screen_theme_language), SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM).commit();

        if (!prefs.contains(c.getString(R.string.settings_dim_screen_on_while_sync)))
            prefs.edit().putBoolean(c.getString(R.string.settings_dim_screen_on_while_sync), true).commit();
        if (!prefs.contains(c.getString(R.string.settings_device_orientation_landscape_tablet)))
            prefs.edit().putBoolean(c.getString(R.string.settings_device_orientation_landscape_tablet), false).commit();
        if (!prefs.contains(c.getString(R.string.settings_notification_message_when_sync_ended)))
            prefs.edit().putString(c.getString(R.string.settings_notification_message_when_sync_ended),
                    SMBSYNC2_NOTIFICATION_MESSAGE_WHEN_SYNC_ENDED_ALWAYS).commit();
        if (!prefs.contains(c.getString(R.string.settings_playback_ringtone_volume)))
            prefs.edit().putInt(c.getString(R.string.settings_playback_ringtone_volume), 100).commit();

        if (!prefs.contains(c.getString(R.string.settings_sync_history_log)))
            prefs.edit().putBoolean(c.getString(R.string.settings_sync_history_log), true).commit();

        if (!prefs.contains(GRANT_COARSE_LOCATION_REQUIRED_KEY))
            prefs.edit().putBoolean(GRANT_COARSE_LOCATION_REQUIRED_KEY, true).commit();

        if (!prefs.contains(c.getString(R.string.settings_security_application_password)))
            prefs.edit().putBoolean(c.getString(R.string.settings_security_application_password), false).commit();

        // phase30: seed-migration through the read-old shim — a pre-
        // phase30 IT install's legacy-keyed value is copied into the
        // canonical key on first load (readAppStartupPasswordGatePref
        // performs the copy), then the canonical key is present.
        if (!prefs.contains(c.getString(R.string.settings_security_application_password_use_app_startup)))
            readAppStartupPasswordGatePref(c, prefs);
        if (!prefs.contains(c.getString(R.string.settings_security_application_password_use_app_startup)))
            prefs.edit().putBoolean(c.getString(R.string.settings_security_application_password_use_app_startup), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_security_application_password_use_edit_task)))
            prefs.edit().putBoolean(c.getString(R.string.settings_security_application_password_use_edit_task), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_security_application_password_use_export_task)))
            prefs.edit().putBoolean(c.getString(R.string.settings_security_application_password_use_export_task), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_security_init_smb_account_password)))
            prefs.edit().putBoolean(c.getString(R.string.settings_security_init_smb_account_password), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_wifi_lock)))
            prefs.edit().putBoolean(c.getString(R.string.settings_wifi_lock), true).commit();

        if (!prefs.contains(c.getString(R.string.settings_display_font_scale_factor)))
            prefs.edit().putString(c.getString(R.string.settings_display_font_scale_factor), FONT_SCALE_FACTOR_NORMAL).commit();

        if (!prefs.contains(c.getString(R.string.settings_enable_usb_uuid_list)))
            prefs.edit().putBoolean(c.getString(R.string.settings_enable_usb_uuid_list), false).commit();

        if (!prefs.contains(c.getString(R.string.settings_screen_theme_week_number)))
            prefs.edit().putString(c.getString(R.string.settings_screen_theme_week_number), WEEK_NUMBER_CALCULATE_METHOD_DEFAULT).commit();
    }

    public String settingWeekNumberCaculateMethod =WEEK_NUMBER_CALCULATE_METHOD_DEFAULT;
    public static String WEEK_NUMBER_CALCULATE_METHOD_DEFAULT="default";
    public static String WEEK_NUMBER_CALCULATE_METHOD_USA="USA";
    public static String WEEK_NUMBER_CALCULATE_METHOD_ISO="ISO";
    public static String WEEK_NUMBER_CALCULATE_METHOD_ME="MIDDLE_EAST";

    public int getWeekNumber(long time) {
        return getWeekNumber(settingWeekNumberCaculateMethod, time);
    }

    static public int getWeekNumber(String method, long time) {
        Calendar cal = Calendar.getInstance();
        int result=-1;
        if (method.equals(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_USA)) {
            cal.setMinimalDaysInFirstWeek(1);
            cal.setFirstDayOfWeek(1);
            result=cal.get(Calendar.WEEK_OF_YEAR);
        } else if (method.equals(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ISO)) {
            cal.setMinimalDaysInFirstWeek(4);
            cal.setFirstDayOfWeek(2);
            result=cal.get(Calendar.WEEK_OF_YEAR);
        } else if (method.equals(GlobalParameters.WEEK_NUMBER_CALCULATE_METHOD_ME)) {
            cal.setMinimalDaysInFirstWeek(1);
            cal.setFirstDayOfWeek(7);
            result=cal.get(Calendar.WEEK_OF_YEAR);
        } else {
            result=cal.get(Calendar.WEEK_OF_YEAR);
        }
        return result;
    }

    public void setSettingOptionLogEnabled(Context c, boolean enabled) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().putBoolean(c.getString(R.string.settings_log_option), enabled).commit();
        if (settingDebugLevel == 0 && enabled) {
            prefs.edit().putString(c.getString(R.string.settings_log_level), "1").commit();
        }
    }

    public void setSettingGrantCoarseLocationRequired(Context c, boolean enabled) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().putBoolean(GRANT_COARSE_LOCATION_REQUIRED_KEY, enabled).commit();
        settingGrantLocationRequired =enabled;
    }

    public void loadSettingsParms(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);

        settingDebugLevel = Integer.parseInt(prefs.getString(c.getString(R.string.settings_log_level), "0"));
        slf4jLog.setAppendTime(false);
        if (settingDebugLevel==0) {
            slf4jLog.setLogOption(false, true, false, false, false);
        } else if (settingDebugLevel==1) {
            slf4jLog.setLogOption(false, true, true, false, false);
        } else if (settingDebugLevel==2) {
            slf4jLog.setLogOption(true, true, true, false, true);
        } else if (settingDebugLevel==3) {
            slf4jLog.setLogOption(true, true, true, true, true);
        }
        settingExitClean=prefs.getBoolean(c.getString(R.string.settings_exit_clean), true);

        settingLogMaxFileCount = Integer.valueOf(prefs.getString(c.getString(R.string.settings_log_file_max_count), "5"));
        settingMgtFileDir = prefs.getString(c.getString(R.string.settings_mgt_dir), getManagementDirectory(c));
        settingLogOption = prefs.getBoolean(c.getString(R.string.settings_log_option), false);
//        settingPutLogcatOption = prefs.getBoolean(c.getString(R.string.settings_put_logcat_option), false);
        settingErrorOption = prefs.getBoolean(c.getString(R.string.settings_error_option), false);
        settingWifiLockRequired = prefs.getBoolean(c.getString(R.string.settings_wifi_lock), true);

        if (prefs.getString(c.getString(R.string.settings_no_compress_file_type), "").equals("")) {
            Editor ed = prefs.edit();
            ed.putString(c.getString(R.string.settings_no_compress_file_type), DEFAULT_NOCOMPRESS_FILE_TYPE);
            ed.commit();
        }
        settingNoCompressFileType = prefs.getString(c.getString(R.string.settings_no_compress_file_type), DEFAULT_NOCOMPRESS_FILE_TYPE);

        settingNotificationMessageWhenSyncEnded = prefs.getString(c.getString(R.string.settings_notification_message_when_sync_ended), "1");
        settingRingtoneWhenSyncEnded = prefs.getString(c.getString(R.string.settings_playback_ringtone_when_sync_ended), "0");
        settingVibrateWhenSyncEnded = prefs.getString(c.getString(R.string.settings_vibrate_when_sync_ended), "0");
        settingExportedProfileEncryptRequired = prefs.getBoolean(c.getString(R.string.settings_exported_profile_encryption), true);
        settingSupressAppSpecifiDirWarning = prefs.getBoolean(c.getString(R.string.settings_suppress_warning_app_specific_dir), false);
        // phase34: bulk-collision safeguard limit (expert row). Parsing
        // + clamping live in the resolver's pure parseBulkLimit (empty/
        // garbage -> default 25, negative -> 0 = disabled) — the SAME
        // function the settings row summary delegates to, so the
        // displayed value and the engine value cannot diverge.
        settingConflictBulkCollisionLimit = SyncConflictPolicyResolver.parseBulkLimit(
                prefs.getString(c.getString(R.string.settings_conflict_bulk_collision_limit), ""));

        settingScreenTheme =prefs.getString(c.getString(R.string.settings_screen_theme), SMBSYNC2_SCREEN_THEME_STANDARD);
        if (prefs.contains("settings_use_light_theme")) {
            boolean themeIsLight = prefs.getBoolean("settings_use_light_theme", false);
            if (themeIsLight) {
                prefs.edit().remove("settings_use_light_theme").commit();
                settingScreenTheme=SMBSYNC2_SCREEN_THEME_LIGHT;
                prefs.edit().putString(c.getString(R.string.settings_screen_theme), SMBSYNC2_SCREEN_THEME_LIGHT).commit();
            }
        }
        if (settingScreenTheme.equals(SMBSYNC2_SCREEN_THEME_LIGHT)) applicationTheme = R.style.MainLight;
        else if (settingScreenTheme.equals(SMBSYNC2_SCREEN_THEME_BLACK)) applicationTheme = R.style.MainBlack;
        else applicationTheme = R.style.Main;
//        if (settingUseLightTheme) {
//            applicationTheme = R.style.MainLight;
//        } else {
//            applicationTheme = R.style.MainBlack;
//        }
        // phase33a: dynamic color opt-in (Material You, API 31+ —
        // DynamicColors.isDynamicColorAvailable() is a no-op below, so
        // the flag degrades cleanly on the 21–25 tiers).
        settingUseDynamicColor = prefs.getBoolean(c.getString(R.string.settings_use_dynamic_color), false);
        settingWeekNumberCaculateMethod =prefs.getString(c.getString(R.string.settings_screen_theme_week_number), WEEK_NUMBER_CALCULATE_METHOD_DEFAULT);
        loadLanguagePreference(c);
        setDisplayFontScale(c);

        settingForceDeviceTabletViewInLandscape = prefs.getBoolean(c.getString(R.string.settings_device_orientation_landscape_tablet), false);

        settingFixDeviceOrientationToPortrait = prefs.getBoolean(c.getString(R.string.settings_device_orientation_portrait), false);

        settingPreventSyncStartDelay = prefs.getBoolean(c.getString(R.string.settings_dim_screen_on_while_sync), true);

        settingNotificationVolume = prefs.getInt(c.getString(R.string.settings_playback_ringtone_volume), 100);

        settingWriteSyncResultLog = prefs.getBoolean(c.getString(R.string.settings_sync_history_log), true);

        settingGrantLocationRequired = prefs.getBoolean(GRANT_COARSE_LOCATION_REQUIRED_KEY, true);

        settingScreenOnIfScreenOnAtStartOfSync =prefs.getBoolean(c.getString(R.string.settings_force_screen_on_while_sync), false);

        settingSyncMessageUseStandardTextView =prefs.getBoolean(c.getString(R.string.settings_sync_message_use_standard_text_view), false);

        settingSecurityApplicationPasswordHashValue =ApplicationPasswordUtil.getApplicationPasswordHashValue(prefs);
        // phase30: S2 read-old/write-new shim — see
        // readAppStartupPasswordGatePref (IT-typo legacy key migration).
        settingSecurityApplicationPasswordUseAppStartup = readAppStartupPasswordGatePref(c, prefs);
        settingSecurityApplicationPasswordUseEditTask = prefs.getBoolean(c.getString(R.string.settings_security_application_password_use_edit_task), false);
        settingSecurityApplicationPasswordUseExport = prefs.getBoolean(c.getString(R.string.settings_security_application_password_use_export_task), false);
        settingSecurityReinitSmbAccountPasswordValue = prefs.getBoolean(c.getString(R.string.settings_security_init_smb_account_password), false);

        settingScheduleSyncEnabled=prefs.getBoolean(SCHEDULER_ENABLED_KEY, true);

        settingEnableUsbUuidList=prefs.getBoolean(c.getString(R.string.settings_enable_usb_uuid_list), false);

        String uuid_list=prefs.getString(FORCE_USB_UUID_LIST_KEY, "");
        forceUsbUuidList.clear();
        if (!uuid_list.equals("") && settingEnableUsbUuidList) {
            String[]uuid_array=uuid_list.split(";");
            for(String item:uuid_array) {
                if (!item.equals("")) forceUsbUuidList.add(item);
            }
        }
    }
    final static public String FORCE_USB_UUID_LIST_KEY="force_usb_uuid_list";

    public void saveForceUsbUuidList(Context c) {
        if (!settingEnableUsbUuidList) return;
        String out="";
        for(String item:forceUsbUuidList) {
            out+=item+";";
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().putString(FORCE_USB_UUID_LIST_KEY, out).commit();
    }


    // phase27: the default management directory is now app-scoped
    // (Android/data/<pkg>/files/SMBSync2) — history/messages/lflm/result
    // logs carry paths, IPs and hostnames and are no longer left in a
    // world-readable primary-volume directory.
    public String getManagementDirectory(Context c) {
        return getAppScopedManagementDirectory(c);
    }

    public String getLegacyManagementDirectory() {
        return internalRootDirectory + "/" + APPLICATION_TAG;
    }

    static public String getAppScopedManagementDirectory(Context c) {
        File[] fds = c.getExternalFilesDirs(null);
        String base = null;
        if (fds != null && fds.length > 0 && fds[0] != null) base = fds[0].getPath();
        if (base == null) base = c.getFilesDir().getPath();
        return base + "/" + APPLICATION_TAG;
    }

    // phase27 one-time migration: existing installs whose persisted
    // settings_mgt_dir still equals the legacy default (or fresh prefs
    // that have not been seeded) move history.txt, .messages, lflm/,
    // result_log/, autosave/ and .saved_sync_task_file_list into the
    // app-scoped directory (phase27-review: autosave/ holds the *.stf
    // task-list recovery backups surfaced by the import dialog, and
    // .saved_sync_task_file_list is the manual-export bookkeeping —
    // leaving either behind is silent data loss). The legacy directory is
    // LEFT IN PLACE (never silently destroyed) — files there are copied,
    // not moved, and the old location remains readable to the user with a
    // file manager for manual cleanup. Failures are non-fatal: the app
    // falls back to fresh files in the new location.
    // Timing (phase27-review): this runs from initGlobalParamter BEFORE
    // the user has granted All-Files-Access on an upgraded API-30+
    // install, when the legacy primary-volume dir is still invisible —
    // the migration is therefore NOT one-shot: it retries (idempotent,
    // copy-not-move, per-file size guard) on every init until the legacy
    // dir is finally readable and copied. A custom (non-legacy)
    // persisted dir or a completed copy sets the done-marker permanently.
    // phase27-review: the return value is now tri-state meaning for the
    // CALLERS' in-memory bookkeeping — the copy can complete mid-session
    // (post-grant re-drive from ActivityMain), and everything cached in
    // memory that was loaded from the OLD dir (message/history lists)
    // must be reloaded from the NEW one, or the next periodic save
    // (onPause/sync-end writes saveMsgList/saveHistoryList straight to
    // settingMgtFileDir) silently clobbers the just-migrated files with
    // the stale pre-grant (invisible-legacy-dir => empty) lists.
    static private final String MGT_DIR_MIGRATED_KEY="settings_mgt_dir_migrated_to_app_scoped";
    static public final int MGT_DIR_MIGRATION_NOT_REQUIRED = 0;
    static public final int MGT_DIR_MIGRATION_REPOINTED = 1;
    static public int migrateLegacyManagementDirectory(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        if (prefs.getBoolean(MGT_DIR_MIGRATED_KEY, false)) return MGT_DIR_MIGRATION_NOT_REQUIRED;
        Editor pe = prefs.edit();
        pe.putBoolean(MGT_DIR_MIGRATED_KEY, true);

        String legacy_dir = null;
        try {
            String fp=c.getExternalFilesDirs(null)[0].getPath();
            String internal_root = fp.substring(0, fp.indexOf("/Android/data"));
            legacy_dir = internal_root + "/" + APPLICATION_TAG;
        } catch(Exception ex) {
            legacy_dir = Environment.getExternalStorageDirectory().toString() + "/" + APPLICATION_TAG;
        }

        // Only migrate when the persisted (or default) directory is the
        // legacy one — a user-customised directory is deliberately left
        // untouched. NOTE: settings_mgt_dir is only REPOINTED at the
        // app-scoped dir in the same commit that seals the done-marker
        // (below) — repointing eagerly on a pre-grant first pass would
        // make the NEXT pass see persisted != legacy and seal the marker
        // without ever copying the legacy files.
        String persisted = prefs.getString(c.getString(R.string.settings_mgt_dir), legacy_dir);
        boolean should_migrate = persisted.equals(legacy_dir);

        if (should_migrate) {
            // phase27-review lens2: only attempt (and therefore only
            // seal) a LEGACY-dir migration while the storage view is
            // TRUSTWORTHY — copy "success" against a source that
            // exists()==false is a lie on pre-grant platforms (API 30+
            // FUSE variants can report invisibility that way instead
            // of the exists()-true/EACCES-on-open behaviour the drill
            // observed; on API 23-29 File.exists() is false before the
            // WRITE grant and this runs from the GlobalParameters ctor
            // BEFORE the runtime grant flow). Era-guard mirrors
            // initStorageStatus: API 30+ waits for All-Files-Access,
            // 23-29 waits for the WRITE permission (23-29 upgrades
            // normally inherit the grant from 2.55 — this covers the
            // revoke-then-upgrade arc). Below 23 storage is
            // install-time granted. Deferring keeps the marker
            // unsealed and retries — never a false "nothing to copy"
            // seal that would strand the legacy files while repointing
            // the setting. A custom (non-legacy) dir copies nothing, so
            // its marker still seals below regardless of grant state.
            if (Build.VERSION.SDK_INT >= 30) {
                if (!Environment.isExternalStorageManager()) {
                    pe.putBoolean(MGT_DIR_MIGRATED_KEY, false);
                    pe.commit();
                    return MGT_DIR_MIGRATION_NOT_REQUIRED;
                }
            } else if (Build.VERSION.SDK_INT >= 23) {
                if (c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED) {
                    pe.putBoolean(MGT_DIR_MIGRATED_KEY, false);
                    pe.commit();
                    return MGT_DIR_MIGRATION_NOT_REQUIRED;
                }
            }
            File src = new File(legacy_dir);
            if (src.exists() && src.isDirectory() && src.canRead()) {
                File dst_dir = new File(getAppScopedManagementDirectory(c));
                if (!dst_dir.exists()) dst_dir.mkdirs();
                if (dst_dir.isDirectory() && dst_dir.canWrite()) {
                    // phase27-review red-first evidence: at target 30 the
                    // File API LIES pre-grant — exists()/canRead() return
                    // true while open() throws EACCES through the scoped
                    // FUSE view, so the original code sealed its
                    // done-marker and repointed the setting with ZERO
                    // bytes copied (logcat: FileNotFoundException EACCES
                    // from copyLegacyMgtFile on the pre-grant onCreate
                    // pass). The seal therefore gates on the RESULT of
                    // the copies themselves, not on pre-copy probes.
                    boolean copied_history = copyLegacyMgtFile(new File(legacy_dir + "/history.txt"), new File(dst_dir + "/history.txt"));
                    boolean copied_messages = copyLegacyMgtFile(new File(legacy_dir + "/.messages"), new File(dst_dir + "/.messages"));
                    boolean copied_saved_list = copyLegacyMgtFile(new File(legacy_dir + "/.saved_sync_task_file_list"), new File(dst_dir + "/.saved_sync_task_file_list"));
                    boolean copied_lflm = copyLegacyMgtTree(new File(legacy_dir + "/lflm"), new File(dst_dir + "/lflm"));
                    boolean copied_result_log = copyLegacyMgtTree(new File(legacy_dir + "/result_log"), new File(dst_dir + "/result_log"));
                    boolean copied_autosave = copyLegacyMgtTree(new File(legacy_dir + "/autosave"), new File(dst_dir + "/autosave"));
                    if (copied_history && copied_messages && copied_saved_list
                            && copied_lflm && copied_result_log && copied_autosave) {
                        // Readable pass complete — seal the marker AND
                        // repoint the setting in the SAME commit: the
                        // migration is done, and the done-marker order
                        // cannot resurrect a stale legacy dir on a later
                        // pass.
                        pe.putString(c.getString(R.string.settings_mgt_dir), getAppScopedManagementDirectory(c));
                        pe.commit();
                        return MGT_DIR_MIGRATION_REPOINTED;
                    } else {
                        // Some copy failed (EACCES pre-grant is the normal
                        // case on the API-30 upgrade path; an unreadable
                        // legacy file is the pathological one). NEVER
                        // seal: retry next init / post-grant re-drive.
                        // Staying unsealed is SAFE — the setting keeps
                        // pointing at the legacy dir, which remains the
                        // live (and post-grant readable) management dir,
                        // so nothing is lost while the retries continue.
                        // (Reuse the pending editor rather than minting
                        // a fresh prefs.edit() per retry — matches the
                        // repo-wide ApplySharedPref posture.)
                        pe.putBoolean(MGT_DIR_MIGRATED_KEY, false);
                        pe.commit();
                    }
                } else {
                    // Destination not writable yet — retry next init.
                    pe.putBoolean(MGT_DIR_MIGRATED_KEY, false);
                    pe.commit();
                }
            } else {
                // Legacy dir not readable YET (pre-grant on API 30+) or
                // truly absent. Absent means a genuinely fresh install or
                // an install that never used the legacy default: done.
                // Invisible-yet (upgraded, pre-grant): retry next init.
                // These two states are indistinguishable pre-grant, so
                // the key is only sealed AFTER a readable pass above —
                // a fresh install burns its retry attempts harmlessly
                // (idempotent no-ops) and never copies anything.
                pe.putBoolean(MGT_DIR_MIGRATED_KEY, false);
                pe.commit();
            }
        } else {
            pe.commit();
        }
        return MGT_DIR_MIGRATION_NOT_REQUIRED;
    }

    static private boolean copyLegacyMgtFile(File src, File dst) {
        if (!src.exists() || !src.isFile()) return true;
        if (dst.exists() && dst.length() >= src.length()) return true;
        InputStream is = null;
        OutputStream os = null;
        try {
            is = new FileInputStream(src);
            os = new FileOutputStream(dst);
            byte[] buf = new byte[32 * 1024];
            int len;
            while ((len = is.read(buf)) > 0) os.write(buf, 0, len);
            os.flush();
            return true;
        } catch (IOException e) {
            // Swallowing is NOT enough for the seal decision — report
            // failure so the caller retries instead of sealing. Partial
            // destination files are overwritten by the retried copy (the
            // size guard skips only complete >=src copies).
            return false;
        } finally {
            try {
                if (os != null) os.close();
            } catch (IOException ignored) {
            }
            try {
                if (is != null) is.close();
            } catch (IOException ignored) {
            }
        }
    }

    static private boolean copyLegacyMgtTree(File src_dir, File dst_dir) {
        if (!src_dir.exists() || !src_dir.isDirectory()) return true;
        if (!dst_dir.exists()) dst_dir.mkdirs();
        File[] fl = src_dir.listFiles();
        // listFiles() returning null on a dir that "exists" is the FUSE
        // invisibility tell at target 30 — count it as a failed pass.
        if (fl == null) return false;
        boolean all_ok = true;
        for (File src : fl) {
            if (src.isFile()) {
                if (!copyLegacyMgtFile(src, new File(dst_dir + "/" + src.getName()))) all_ok = false;
            }
        }
        return all_ok;
    }

    public void setScheduleEnabled(Context c, boolean enabled) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        settingScheduleSyncEnabled=enabled;
        prefs.edit().putBoolean(SCHEDULER_ENABLED_KEY, enabled).commit();
    }

    public static final String FONT_SCALE_FACTOR_SMALL="0";
    public static final float FONT_SCALE_FACTOR_SMALL_VALUE=0.8f;
    public static final String FONT_SCALE_FACTOR_NORMAL="1";
    public static final float FONT_SCALE_FACTOR_NORMAL_VALUE=1.0f;
    public static final String FONT_SCALE_FACTOR_LARGE="2";
    public static final float FONT_SCALE_FACTOR_LARGE_VALUE=1.2f;
    public static final String FONT_SCALE_FACTOR_LARGEST="3";
    public static final float FONT_SCALE_FACTOR_LARGEST_VALUE=1.6f;
    static public String getFontScaleFactor(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String fs=prefs.getString(c.getString(R.string.settings_display_font_scale_factor), FONT_SCALE_FACTOR_NORMAL);
        return fs;
    }

    static public float getFontScaleFactorValue(Context c) {
        String fs=getFontScaleFactor(c);
        float fs_value=getFontScaleFactorValue(c, fs);
        return fs_value;
    }

    static public float getFontScaleFactorValue(Context c, String fs) {
        float fs_value=1.0f;
        if (fs.equals(GlobalParameters.FONT_SCALE_FACTOR_SMALL)) {
            fs_value=FONT_SCALE_FACTOR_SMALL_VALUE;
        } else if (fs.equals(GlobalParameters.FONT_SCALE_FACTOR_NORMAL)) {
            fs_value=FONT_SCALE_FACTOR_NORMAL_VALUE;
        } else if (fs.equals(GlobalParameters.FONT_SCALE_FACTOR_LARGE)) {
            fs_value=FONT_SCALE_FACTOR_LARGE_VALUE;
        } else if (fs.equals(GlobalParameters.FONT_SCALE_FACTOR_LARGEST)) {
            fs_value=FONT_SCALE_FACTOR_LARGEST_VALUE;
        }
        return fs_value;
    }

    static public void setDisplayFontScale(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String fs=prefs.getString(c.getString(R.string.settings_display_font_scale_factor), FONT_SCALE_FACTOR_NORMAL);
        setDisplayFontScale(c, fs);
    }

    static public void setDisplayFontScale(Context c, String fs) {
        float fs_value=getFontScaleFactorValue(c, fs);
        setDisplayFontScale(c, fs_value);
    }

    static public void setDisplayFontScale(Context c, float scale) {
        Configuration configuration=c.getResources().getConfiguration();
        configuration.fontScale = scale;
        DisplayMetrics metrics = c.getResources().getDisplayMetrics();
        WindowManager wm = (WindowManager) c.getSystemService(WINDOW_SERVICE);

        wm.getDefaultDisplay().getMetrics(metrics);
        metrics.scaledDensity = configuration.fontScale * metrics.density;
        c.getResources().updateConfiguration(configuration, metrics);

    }


    //+ phase29 (targetSdk 33, per-app language): the historic blanket
    //  attachBaseContext() locale-wrapping is RETIRED from every
    //  androidx.appcompat component (AppCompatActivity/AppCompatDelegate
    //  applies the per-app locales itself — a second wrapping layer
    //  fights it and would mask OS-settings changes). What remains:
    //  - AppCompat activities (ActivityMain; ActivityPasswordSettings
    //      until its phase32 deletion/absorption into the settings tree)
    //      -> OVERRIDE REMOVED entirely.
    //  - non-AppCompat components on API <33 (SyncService/Shortcut* /
    //    ActivityIntentHandler — framework
    //    classes that AppCompatDelegate cannot locale-overlay; the
    //    ActivityNotification member of this set was deleted at phase30):
    //      -> era-guarded wrap retained ONLY below API 33, where there
    //         is no system per-app-locale mechanism to conflict with.
    //  - ActivitySettings + its framework PreferenceFragment: the
    //      legacy shim was KEPT through phase31 BY DECISION; phase32
    //      reparented the screen to AppCompatActivity + androidx
    //      PreferenceFragmentCompat, so the shim is RETIRED with the
    //      deprecated parent (AppCompatDelegate overlays the new screen
    //      on every tier; on 33+ the system store is authoritative).
    //  - "locale" was stripped from android:configChanges on the four
    //      androidx-era activity declarations (listed per activity in
    //      the phase29 commit) so the system recreates/relocalises
    //      them on locale change instead of swallowing it.
    public Context setNewLocale(Context c, boolean init) {
        if (Build.VERSION.SDK_INT >= 33) return c;
        if (init) loadLanguagePreference(c);
        return updateLanguageResources(c, settingScreenThemeLanguage);
    }

    // wrap language layout in the base context for all activities
    private Context updateLanguageResources(Context context, String language) {
        //if language is set to system default (defined as "0"), do not apply non existing language code "0" and return current context without wrapped language
        if (!language.equals(SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM)) {
            Locale locale = new Locale(language);
            Locale.setDefault(locale);

            Resources res = context.getResources();
            Configuration config = new Configuration(res.getConfiguration());
            if (LANGUAGE_LOCALE_USE_NEW_API) {// use createConfigurationContext() when updateConfiguration() is deprecated
                if (Build.VERSION.SDK_INT >= 24) {//we can ignore and use "config.setLocale(locale)" like Build.VERSION.SDK_INT >= 21 if we target above API 24 (API 24 only bug)
                    setLocaleForApi24(config, locale);
                    context = context.createConfigurationContext(config);
                } else if (Build.VERSION.SDK_INT >= 21) {
                    config.setLocale(locale);
                    context = context.createConfigurationContext(config);
                } else {
                    config.locale = locale;
                    res.updateConfiguration(config, res.getDisplayMetrics());
                }
            } else {// ignore deprecation and always use updateConfiguration()
                if (Build.VERSION.SDK_INT >= 24) {
                    setLocaleForApi24(config, locale);
                } else if (Build.VERSION.SDK_INT >= 21) {
                    config.setLocale(locale);
                } else {
                    config.locale = locale;
                }
                res.updateConfiguration(config, res.getDisplayMetrics());
            }
        }
        return context;
    }

    //workaround a bug issue in Android N, but not needed after N
    @RequiresApi(api = 24)
    private void setLocaleForApi24(Configuration config, Locale target) {
        Set<Locale> set = new LinkedHashSet<>();
        // bring the target locale to the front of the list
        set.add(target);

        LocaleList all = LocaleList.getDefault();
        for (int i = 0; i < all.size(); i++) {
            // append other locales supported by the user
            set.add(all.get(i));
        }

        Locale[] locales = set.toArray(new Locale[0]);
        config.setLocales(new LocaleList(locales));
    }

    //load language list value from listPreferences. New languages can be added with Excel template without any change in code.
    //phase29 (targetSdk 33, per-app language): the ListPreference entryValues array now carries the
    //language codes themselves ("en","fr","ja","ru","zh","it", "0"=system default) instead of the legacy
    //array indices ("1".."6"), so this reads a CODE (or the legacy index through LanguagePreferenceCodec's
    //read-old shim for pre-phase29 prefs and imported files).
    //settingScreenThemeLanguageValue and settingScreenThemeLanguage are updated only here by loadLanguagePreference()
    //loadLanguagePreference() is called on mainActivity start, any mainActivity result, SyncReceiver, and any init to GlobalParameters (onCreate of most activities)
    //onStartSettingScreenThemeLanguageValue: is the currently selected language by user that will be applied on next app launch
    //it is assigned the value of current active language (settingScreenThemeLanguage) at first app start
    //if user changes language or when import config file with new language, settingScreenThemeLanguage is immeadiately assigned the new language
    //when back to MainActivity, if settingScreenThemeLanguage != onStartSettingScreenThemeLanguageValue, prompted to restart
    //onStartSettingScreenThemeLanguageValue is assigned the new selected language even if user doesn't restart app
    //it reflects current user selected language that will be effective on next app start
    public void loadLanguagePreference(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        settingScreenThemeLanguageValue = LanguagePreferenceCodec.toLanguageCode(
                prefs.getString(c.getString(R.string.settings_screen_theme_language), SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM));
        settingScreenThemeLanguage = settingScreenThemeLanguageValue;
        if (onStartSettingScreenThemeLanguageValue.equals(SMBSYNC2_SCREEN_THEME_LANGUAGE_INIT))
            onStartSettingScreenThemeLanguageValue=settingScreenThemeLanguageValue;
    }

    // phase29 (targetSdk 33): PRECEDENCE DECISION (documented in the
    // phase29 commit + AGENTS.md): the OS per-app locale store
    // (LocaleManager on 33+, AppCompatDelegate's autoStoreLocales
    // SharedPreferences-backed store on <33) is the RENDER TRUTH. The
    // legacy settings_screen_theme_language preference remains the
    // SETTINGS SCREEN's persistence (its ListPreference stays wired to
    // it until phase32 retires the framework PreferenceActivity) and
    // the one-shot migration source on first launch: a pre-phase29
    // upgrade seeds the OS store from it ONCE, then the two stores are
    // synced app-pref -> legacy at every load (an OS-settings change
    // is authoritative and propagates back into the settings screen).
    // The reverse propagation (legacy -> OS) happens ONLY in
    // ActivitySettings' change flow (applyLanguagePreference), never
    // opportunistically — a stale legacy value can never resurrect
    // itself over a user's OS-level choice after the first launch.

    // Seed the per-app locale store from the legacy preference on first
    // run of the phase29+ binary (migration), and keep the legacy
    // preference synced FROM the app-pref store thereafter. Idempotent,
    // safe from any process entry (receiver/service spins included: the
    // AppLocalesMetadataHolderService read handles the fresh-process
    // case on <33; on 33+ the system store is authoritative).
    static public void syncAppLocalesFromLegacyPref(Context c) {
        new GlobalParameters().loadLanguagePreference(c);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String legacy_code = settingScreenThemeLanguage;
        boolean api33_plus = Build.VERSION.SDK_INT >= 33;
        androidx.core.os.LocaleListCompat app_locales = getLiveApplicationLocales(c);
        if (app_locales.isEmpty()) {
            if (!SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM.equals(legacy_code)) {
                if (api33_plus && prefs.getBoolean(LANGUAGE_PHASE29_MIGRATION_DONE_KEY, false)) {
                    // The store was CLEARED through the system per-app
                    // language picker after the one-shot migration ran —
                    // an explicit OS-level "use system default" choice.
                    // Honor it as the render truth AND normalize the legacy
                    // pref so the settings screen shows System Default.
                    // (Without this the opportunistic seed below would
                    // resurrect the cleared language at every cold start.)
                    prefs.edit().putString(c.getString(R.string.settings_screen_theme_language),
                            SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM).commit();
                    settingScreenThemeLanguage = SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;
                    settingScreenThemeLanguageValue = SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM;
                } else {
                    // Adopt the legacy choice into the per-app store:
                    // below 33 this is the pre-phase29 attachBaseContext
                    // behaviour at every cold start (the appcompat store
                    // is only ever written by our own selector); on 33+
                    // this is the ONE-SHOT upgrade migration (guarded by
                    // the marker, so a later OS-level clear sticks).
                    applyApplicationLocales(c, legacy_code);
                    if (api33_plus) {
                        prefs.edit().putBoolean(LANGUAGE_PHASE29_MIGRATION_DONE_KEY, true).commit();
                        // On 33+ the system resolved the LAUNCHING
                        // activity's configuration before this process
                        // spun, so THIS first launch still renders the old
                        // locale. Record the adoption so the first
                        // AppCompat activity replays it as soon as its
                        // delegate is live (GlobalParameters.
                        // replayPendingMigrationAdoption — one-shot):
                        pendingMigrationAdoption = legacy_code;
                    }
                }
            }
        } else {
            if (api33_plus && !prefs.getBoolean(LANGUAGE_PHASE29_MIGRATION_DONE_KEY, false)) {
                // The store already carries a locale (set via the system
                // picker before the first phase29+ launch) — the migration
                // is satisfied; never opportunistic-seed over it.
                prefs.edit().putBoolean(LANGUAGE_PHASE29_MIGRATION_DONE_KEY, true).commit();
            }
            // Propagate app-pref -> legacy pref so the settings screen
            // keeps displaying the live choice (checked radio state).
            // A locale we ship no translations for (picked through the
            // OS per-app picker) is deliberately NOT persisted into OUR
            // ListPreference — the screen only knows the 6 codes.
            String os_code = app_locales.get(0).getLanguage();
            if (LanguagePreferenceCodec.isLanguageCodeValue(os_code) && !os_code.equals(legacy_code)) {
                prefs.edit().putString(
                        c.getString(R.string.settings_screen_theme_language), os_code).commit();
            }
        }
    }

    // phase29: one-shot migration marker for the legacy language pref ->
    // system per-app locale store handover (API 33+ only). Plain literal
    // key (never user-visible; the FORCE_USB_UUID_LIST_KEY precedent).
    final static public String LANGUAGE_PHASE29_MIGRATION_DONE_KEY="settings_screen_theme_language_phase29_migration_done";

    // phase29: the adoption recorded by the Application-time migration
    // seed when a 33+ FIRST launch cannot render the newly seeded locale
    // (the launching activity's configuration was resolved before the
    // process spun). Consumed exactly once by the first AppCompat
    // activity (its AppCompatDelegate is live there): a null/empty
    // value means "nothing pending". Cleared on read.
    static private String pendingMigrationAdoption = null;

    // phase29: Row-C first-launch relocalisation. Returns (and clears)
    // the pending adoption, if any. The CALLER decides how to render the
    // new locale: AppCompatDelegate.setApplicationLocales() from a live
    // activity with the store already holding the value does NOT
    // re-resolve that activity's configuration (a same-value write is
    // not a change event), so the faithful replay is a recreate() of the
    // calling activity — the launching activity restarts ONCE with the
    // seeded locale applied (a single flash on a one-time upgrade path,
    // not a repeating loop: the marker + the store being non-empty make
    // the seed never run again).
    static public String consumePendingMigrationAdoption() {
        String pending = pendingMigrationAdoption;
        pendingMigrationAdoption = null;
        return pending;
    }

    // phase29: the AUTHORITATIVE per-app locale list, readable from ANY
    // process entry point (Application.attachBaseContext included).
    // AppCompatDelegate.getApplicationLocales() is DELEGATE-BOUND on
    // 33+ (appcompat 1.7.1 bytecode: getLocaleManagerForApplication
    // iterates sActivityDelegates and returns null before the first
    // activity attaches — verified red on the emulator: at app start it
    // reported the store empty while LocaleManager held [it], which
    // would have made the one-shot migration stomp an OS-set locale).
    // On 33+ the system LocaleManager is read directly from the given
    // context (works during attachBaseContext, where getApplication-
    // Context() is still null — the passed-in base context is used);
    // below 33 fall back to the delegate view (the autoStoreLocales
    // backing store IS what there is; an early read may be blind, but
    // the pre-33 path only needs best-effort — the first activity
    // attach corrects).
    static private androidx.core.os.LocaleListCompat getLiveApplicationLocales(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                android.app.LocaleManager lm = (android.app.LocaleManager)
                        c.getSystemService(android.app.LocaleManager.class);
                if (lm != null) {
                    android.os.LocaleList system_list = lm.getApplicationLocales();
                    if (system_list != null) return androidx.core.os.LocaleListCompat.wrap(system_list);
                }
            } catch (Throwable ignored) {
            }
        }
        return androidx.appcompat.app.AppCompatDelegate.getApplicationLocales();
    }

    // Apply a language CODE ("en".."it") or the "0" system-default
    // sentinel to the per-app locale store. Callers: the first-launch
    // migration and ActivitySettings' in-app change flow. Every
    // app-driven store write marks the handover done, so a LATER
    // OS-level clear ("system default" in the OS picker) is recognised
    // as such at the next cold start and is honoured (the pref is
    // normalised instead of the cleared language resurrecting).
    static public void applyLanguagePreference(Context c, String code) {
        // Normalise BEFORE choosing "clear" vs "set"; a null context still
        // works below 33 (appcompat store) and falls to the appcompat
        // write on 33+ (delegate-bound — correct from an activity).
        String normalized = LanguagePreferenceCodec.toLanguageCode(code);
        applyApplicationLocales(c, normalized);
        if (c != null && Build.VERSION.SDK_INT >= 33) {
            PreferenceManager.getDefaultSharedPreferences(c).edit()
                    .putBoolean(LANGUAGE_PHASE29_MIGRATION_DONE_KEY, true).commit();
        }
    }

    // phase29: display label for a (normalised) language code — resolves
    // through the entryValues array so a reordering of the entries
    // array can never desync the mapping. The label KEEPS its
    // "(code)" suffix (the legacy display format is preserved for the
    // settings screen until phase32; the STORED VALUE is the code).
    static public String languageEntryLabel(Context c, String code) {
        String normalized = LanguagePreferenceCodec.toLanguageCode(code);
        String[] entries = c.getResources().getStringArray(R.array.settings_screen_theme_language_list_entries);
        String[] values = c.getResources().getStringArray(R.array.settings_screen_theme_language_list_values);
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(normalized)) {
                return entries[i];
            }
        }
        return entries[0];
    }

    static private void applyApplicationLocales(Context c, String code) {
        // phase29: on 33+ the SYSTEM LocaleManager is written directly —
        // AppCompatDelegate.setApplicationLocales() is delegate-bound the
        // same way its getter is (blind before the first activity
        // attaches; the Application-time migration seed would silently
        // no-op). appcompat observes the system store and re-syncs its
        // active delegates, so BOTH surfaces move. Below 33 the appcompat
        // autoStoreLocales path is the store and stays in charge.
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                android.app.LocaleManager lm = c != null
                        ? (android.app.LocaleManager) c.getSystemService(android.app.LocaleManager.class)
                        : null;
                if (lm != null) {
                    if (SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM.equals(code)) {
                        lm.setApplicationLocales(android.os.LocaleList.getEmptyLocaleList());
                    } else {
                        lm.setApplicationLocales(android.os.LocaleList.forLanguageTags(code));
                    }
                    return;
                }
            } catch (Throwable ignored) {
            }
            // No resolvable manager from this call site: fall through to
            // the appcompat write (correct wherever a delegate exists —
            // the ActivitySettings change flow is one).
        }
        if (SMBSYNC2_SCREEN_THEME_LANGUAGE_SYSTEM.equals(code)) {
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.getEmptyLocaleList());
        } else {
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                    androidx.core.os.LocaleListCompat.forLanguageTags(code));
        }
    }

    public boolean isScreenThemeIsLight() {
        boolean result=false;
        if (settingScreenTheme.equals(SMBSYNC2_SCREEN_THEME_LIGHT)) result = true;
        return result;
    }

    public String settingsSmbLmCompatibility = "3", settingsSmbUseExtendedSecurity = "true", settingsSmbClientResponseTimeout = "30000";
    public String settingsSmbDisablePlainTextPasswords="false";

    final public void initJcifsOption(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);

        settingsSmbLmCompatibility = prefs.getString(c.getString(R.string.settings_smb_lm_compatibility), "3");
        boolean ues = prefs.getBoolean(c.getString(R.string.settings_smb_use_extended_security), true);
        boolean dpp=prefs.getBoolean(c.getString(R.string.settings_smb_disable_plain_text_passwords),false);
        settingsSmbClientResponseTimeout = prefs.getString(c.getString(R.string.settings_smb_client_response_timeout), "30000");

        if (settingsSmbLmCompatibility.equals("3") || settingsSmbLmCompatibility.equals("4")) {
            if (!ues) {
                ues = true;
//                prefs.edit().putBoolean(c.getString(R.string.settings_smb_use_extended_security), true).commit();
            }
        }

        settingsSmbUseExtendedSecurity = ues ? "true" : "false";
        settingsSmbDisablePlainTextPasswords=dpp ? "true" : "false";

        System.setProperty("jcifs.smb.client.attrExpirationPeriod", "0");
        System.setProperty("jcifs.netbios.retryTimeout", "3000");
//        System.setProperty("jcifs.smb.client.listSize", "1000");
        System.setProperty("jcifs.smb.lmCompatibility", settingsSmbLmCompatibility);
        System.setProperty("jcifs.smb.client.useExtendedSecurity", settingsSmbUseExtendedSecurity);
        System.setProperty("jcifs.smb.client.responseTimeout", settingsSmbClientResponseTimeout);
        System.setProperty("jcifs.smb.client.disablePlainTextPasswords",settingsSmbDisablePlainTextPasswords);

//        System.setProperty("jcifs.smb.client.snd_buf_size","61440");
//        System.setProperty("jcifs.smb.client.tcpNoDelay","true");
//        System.setProperty("jcifs.smb.maxBuffers","100");
    }

    private boolean isDebuggable(Context c) {
        boolean result = false;
        PackageManager manager = c.getPackageManager();
        ApplicationInfo appInfo = null;
        try {
            appInfo = manager.getApplicationInfo(c.getPackageName(), 0);
        } catch (NameNotFoundException e) {
            result = false;
        }
        if ((appInfo.flags & ApplicationInfo.FLAG_DEBUGGABLE) == ApplicationInfo.FLAG_DEBUGGABLE)
            result = true;
//        Log.v("","debuggable="+result);
        return result;
    }

    public WakeLock mDimWakeLock = null;
    public WakeLock forceDimScreenWakelock = null;

    public WakeLock mPartialWakeLock = null;
    public WifiLock mWifiLock = null;

    public void releaseWakeLock(CommonUtilities util) {
        if (forceDimScreenWakelock.isHeld()) {
            forceDimScreenWakelock.release();
            util.addDebugMsg(1, "I", "ForceDim wakelock released");
        }

        if (mDimWakeLock.isHeld()) {
            mDimWakeLock.release();
            util.addDebugMsg(1, "I", "Dim wakelock released");
        }
        if (mPartialWakeLock.isHeld()) {
            mPartialWakeLock.release();
            util.addDebugMsg(1, "I", "Partial wakelock released");
        }
        if (mWifiLock.isHeld()) {
            mWifiLock.release();
            util.addDebugMsg(1, "I", "Wifilock released");
        }
    }

    public void acquireWakeLock(Context c, CommonUtilities util) {
        if (settingWifiLockRequired) {
            if (!mWifiLock.isHeld()) {
                mWifiLock.acquire();
                util.addDebugMsg(1, "I", "Wifilock acquired");
            }
        }

        if (settingScreenOnIfScreenOnAtStartOfSync || (settingPreventSyncStartDelay && isScreenOn(c, util))) {// && !activityIsBackground) {
            if (!mDimWakeLock.isHeld()) {
                mDimWakeLock.acquire();
                util.addDebugMsg(1, "I", "Dim wakelock acquired");
            }
        } else {
            if (!mPartialWakeLock.isHeld()) {
                mPartialWakeLock.acquire();
                util.addDebugMsg(1, "I", "Partial wakelock acquired");
            }
        }
    }

    @SuppressLint("NewApi")
    static public boolean isScreenOn(Context context, CommonUtilities util) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (Build.VERSION.SDK_INT >= 23) {
            util.addDebugMsg(1, "I", "isDeviceIdleMode()=" + pm.isDeviceIdleMode() +
                    ", isPowerSaveMode()=" + pm.isPowerSaveMode() + ", isInteractive()=" + pm.isInteractive());
        } else {
            util.addDebugMsg(1, "I", "isPowerSaveMode()=" + pm.isPowerSaveMode() + ", isInteractive()=" + pm.isInteractive());
        }
        return pm.isInteractive();
    }

    class JcifsNgLogWriter extends LoggerWriter {
        private LogUtil mLu =null;
        public JcifsNgLogWriter(LogUtil lu) {
            mLu =lu;
        }
        @Override
        public void write(String msg) {
            mLu.addDebugMsg(1,"I", msg);
        }
    }

}
