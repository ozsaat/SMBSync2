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
import android.app.Activity;
import android.app.AlarmManager;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.PersistableBundle;
import android.os.RemoteException;
import android.os.StrictMode;
import android.os.storage.StorageVolume;
import android.preference.PreferenceManager;
import android.provider.Settings;
import com.google.android.material.tabs.TabLayout;
import androidx.core.content.FileProvider;
import androidx.viewpager.widget.ViewPager;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.sentaroh.smbsync2.ui.main.HistoryLabels;
import com.sentaroh.smbsync2.ui.main.HistoryRowState;
import com.sentaroh.smbsync2.ui.main.HistoryUiState;
import com.sentaroh.smbsync2.ui.main.HistoryUiStateMapper;
import com.sentaroh.smbsync2.ui.main.HistoryViewModel;
import com.sentaroh.smbsync2.ui.main.MainViewModel;
import com.sentaroh.smbsync2.ui.main.ScheduleLabels;
import com.sentaroh.smbsync2.ui.main.ScheduleRowTextProvider;
import com.sentaroh.smbsync2.ui.main.ScheduleRowState;
import com.sentaroh.smbsync2.ui.main.ScheduleUiState;
import com.sentaroh.smbsync2.ui.main.ScheduleUiStateMapper;
import com.sentaroh.smbsync2.ui.main.ScheduleViewModel;
import com.sentaroh.smbsync2.ui.main.TaskFolderRoots;
import com.sentaroh.smbsync2.ui.main.TaskRowState;
import com.sentaroh.smbsync2.ui.main.TaskRowTextProvider;
import com.sentaroh.smbsync2.ui.main.TasksLabels;
import com.sentaroh.smbsync2.ui.main.TasksUiState;
import com.sentaroh.smbsync2.ui.main.TasksUiStateMapper;
import com.sentaroh.smbsync2.ui.main.TasksViewModel;
import com.sentaroh.android.SMBSync2.compose.HistoryTabHost;
import com.sentaroh.android.SMBSync2.compose.HistoryTabListener;
import com.sentaroh.android.SMBSync2.compose.ScheduleTabHost;
import com.sentaroh.android.SMBSync2.compose.ScheduleTabListener;
import com.sentaroh.android.SMBSync2.compose.TasksTabHost;
import com.sentaroh.android.SMBSync2.compose.TasksTabListener;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.sentaroh.android.SMBSync2.Log.LogFileListDialogFragment;
import com.sentaroh.android.SMBSync2.Log.LogUtil;
import com.sentaroh.android.Utilities.ContextMenu.CustomContextMenu;
import com.sentaroh.android.Utilities.Dialog.CommonDialog;
import com.sentaroh.android.Utilities.Dialog.MessageDialogFragment;
import com.sentaroh.android.Utilities.Dialog.ProgressBarDialogFragment;
import com.sentaroh.android.Utilities.LocalMountPoint;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.NotifyEvent.NotifyEventListener;
import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.android.Utilities.StringUtil;
import com.sentaroh.android.Utilities.SystemInfo;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.android.Utilities.ThreadCtrl;
import com.sentaroh.android.Utilities.Widget.CustomViewPager;
import com.sentaroh.android.Utilities.Widget.CustomViewPagerAdapter;
import com.sentaroh.android.Utilities.Widget.NonWordwrapTextView;
import com.sentaroh.android.Utilities.ZipUtil;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;
import static com.sentaroh.android.SMBSync2.Constants.ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS;
import static com.sentaroh.android.SMBSync2.Constants.ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS;
import static com.sentaroh.android.SMBSync2.Constants.APPLICATION_TAG;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_ARCHIVE_DATE_FROM_FILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_COPY;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_DELETE_DIR;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_MOVE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_RESP_CANCEL;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_RESP_NO;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_RESP_NOALL;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_REQUEST_CONFLICT_FILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_RESP_YES;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_CONFIRM_RESP_YESALL;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_KEY_STORE_ALIAS;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_SERIALIZABLE_FILE_NAME;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_SET_TIMER;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_SET_TIMER_IF_NOT_SET;

import com.sentaroh.smbsync2.sync.FileLastModifiedTime;
@SuppressLint("NewApi")
public class ActivityMain extends AppCompatActivity {

    private boolean isTaskTermination = false; // kill is disabled(enable is kill by onDestroy)

    private Context mContext = null;
    private AppCompatActivity mActivity = null;

    private GlobalParameters mGp = null;
    private MainViewModel mMainViewModel = null;
    private ScheduleViewModel mScheduleTabViewModel = null;
    private ScheduleLabels mScheduleLabels = null;
    private ScheduleTabListener mScheduleTabListener = null;
    private TasksViewModel mTasksTabViewModel = null;
    private TasksLabels mTasksLabels = null;
    private TasksTabListener mTasksTabListener = null;
    private boolean mTasksTabClickLocked = false;
    private boolean mTasksTabSyncLocked = false;
    private HistoryViewModel mHistoryTabViewModel = null;
    private HistoryLabels mHistoryLabels = null;
    private HistoryTabListener mHistoryTabListener = null;
    private boolean mHistoryTabClickLocked = false;
    private SyncTaskUtil mTaskUtil = null;

    private CommonUtilities mUtil = null;
    private CustomContextMenu ccMenu = null;

    private final static int START_STATUS_STARTING = 0;
    private final static int START_STATUS_COMPLETED = 1;
    private final static int START_STATUS_INITIALYZING = 2;
    private int mStartStatus = START_STATUS_STARTING;

    private final static int RESTART_BY_KILLED = 2;
    private final static int RESTART_BY_DESTROYED = 3;
    private int mRestoreType = 0;

    private ServiceConnection mSvcConnection = null;
    private CommonDialog mCommonDlg = null;
    private Handler mUiHandler = new Handler();

    private ActionBar mActionBar = null;

    private String mCurrentTab = null;

    private boolean enableMainUi = true;

    private boolean mSyncTaskListCreateRequired=false;

    // phase30 (item 3): mTabNameMessage retired with the Messages tab.
    private String mTabNameTask="Task", mTabNameSchedule="Schedule", mTabNameHistory="History";

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered.");
        out.putString("currentTab", mCurrentTab);
    }

    @Override
    protected void onRestoreInstanceState(Bundle in) {
        super.onRestoreInstanceState(in);
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered.");
        mCurrentTab = in.getString("currentTab");
        if (mMainViewModel != null) mMainViewModel.selectTab(mCurrentTab);
        if (mGp.activityIsFinished) mRestoreType = RESTART_BY_KILLED;
        else mRestoreType = RESTART_BY_DESTROYED;
    }


    /**
     * Called when the activity is first created.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());

        mActivity = ActivityMain.this;
        mContext = mActivity;
        mGp= GlobalWorkArea.getGlobalParameters(mContext);
        mGp.loadSettingsParms(mContext);
        setTheme(mGp.applicationTheme);
        // phase33a: dynamic color AFTER setTheme — the pre-created MDC
        // callback would fire before this line and be clobbered by the
        // resid-change re-apply (see Smbsync2Application docblock).
        Smbsync2Application.applyDynamicColorIfEnabled(this);
        mGp.themeColorList = CommonUtilities.getThemeColorList(mActivity);
        mMainViewModel = new ViewModelProvider(this).get(MainViewModel.class);
        mGp.ui.messageListChangedCallback = new Runnable() {
            @Override
            public void run() {
                if (mMainViewModel != null) {
                    synchronized (mGp.syncMessageList) {
                        mMainViewModel.publishMessages(mGp.syncMessageList);
                    }
                }
            }
        };
//        getWindow().setNavigationBarColor(mGp.themeColorList.window_background_color_content);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_screen);

        mUtil = new CommonUtilities(mContext, "Main", mGp, getSupportFragmentManager());
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, " + "mStartStatus=" + mStartStatus +", settingScreenThemeLanguage="+mGp.settingScreenThemeLanguage);
        mActionBar = getSupportActionBar();
        mActionBar.setDisplayShowHomeEnabled(false);
        mActionBar.setHomeButtonEnabled(false);
        if (mGp.settingFixDeviceOrientationToPortrait)
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        ccMenu = new CustomContextMenu(getResources(), getSupportFragmentManager());
        mCommonDlg = new CommonDialog(mActivity, getSupportFragmentManager());
        mTaskUtil = new SyncTaskUtil(mUtil, mActivity, mCommonDlg, ccMenu, mGp, getSupportFragmentManager());
        mGp.ui.syncMessageListAdapter = new AdapterSyncMessage(mActivity, R.layout.msg_list_item_view, mGp.syncMessageList, mGp);

        mGp.syncScheduleList = ScheduleUtil.loadScheduleData(mActivity, mGp);

        if (mGp.syncTaskList == null) {
            mSyncTaskListCreateRequired=true;
            mGp.syncTaskList=new ArrayList<SyncTaskItem>();
            mGp.ui.syncTaskAdapter = createSyncTaskAdapter(mGp.syncTaskList);
        } else {
            mSyncTaskListCreateRequired=false;
            mGp.ui.syncTaskAdapter = createSyncTaskAdapter(mGp.syncTaskList);
        }

        if (mGp.syncHistoryList == null) mGp.syncHistoryList = mUtil.loadHistoryList();

        mGp.ui.syncHistoryAdapter = createHistoryAdapter(mGp.syncHistoryList);

        mTabNameTask=getString(R.string.msgs_tab_name_prof);
        mTabNameSchedule=getString(R.string.msgs_tab_name_schedule);
        mTabNameHistory=getString(R.string.msgs_tab_name_history);
        // phase30 (item 3): the Messages TAB is gone (merged into
        // History); its title string still feeds the help texts.
        mCurrentTab = mTabNameTask;
        if (mMainViewModel != null) mMainViewModel.selectTab(mCurrentTab);

        createTabView();
        initAdapterAndView();
        mGp.initJcifsOption(mContext);
        listSettingsOption();

        // phase31-review: setContentView above inflated a fresh (GONE)
        // editor overlay container — if a retained editor restored inside
        // super.onCreate registered before the view existed, show it now
        // (config-change relaunch survival; see reapplySyncTaskEditorHostState).
        reapplySyncTaskEditorHostState();

        ScheduleUtil.sendTimerRequest(mContext, SCHEDULER_INTENT_SET_TIMER_IF_NOT_SET);
        setSyncTaskContextButtonHide();

        Calendar calendar = Calendar.getInstance();
//        calendar.set(2021, 5, 5, 0, 0);

        int weekOfYear = calendar.get(Calendar.WEEK_OF_YEAR);
        mUtil.addDebugMsg(1, "I", "date="+calendar.getTime().toString()+", no="+weekOfYear+", firstDay="+calendar.getFirstDayOfWeek());

        // phase29 (targetSdk 33, per-app language): if the Application-time
        // migration seeded the per-app locale store, the launching activity
        // was resolved BEFORE the seed and still renders the old locale.
        // Its AppCompatDelegate is live now — replay the adoption by
        // recreating ONCE with the seeded locale applied (see
        // GlobalParameters.consumePendingMigrationAdoption). The
        // rendered-locale guard keeps this a no-op when the launch already
        // shows the adopted language (system-locale coincidence, or the
        // pending flag survived from a service/receiver-only spin).
        String pendingAdoption = GlobalParameters.consumePendingMigrationAdoption();
        if (pendingAdoption != null && Build.VERSION.SDK_INT >= 33) {
            String renderedLocale = getResources().getConfiguration().getLocales().get(0).getLanguage();
            if (!renderedLocale.equals(pendingAdoption)) {
                mUtil.addDebugMsg(1, "I", "phase29 migration adoption: recreating with locale " + pendingAdoption);
                recreate();
            }
        }

    }

    @SuppressLint("NewApi")
    @Override
    protected void onStart() {
        super.onStart();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, " + "mStartStatus=" + mStartStatus+", mRestoreType="+ mRestoreType);

    }

    @Override
    protected void onResume() {
        super.onResume();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, " + "mStartStatus=" + mStartStatus+", mRestoreType="+ mRestoreType);

        if (mStartStatus == START_STATUS_COMPLETED) {
            mGp.safMgr.loadSafFile();
            setActivityForeground(true);
            ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
            mGp.ui.progressSpinSyncprof.setText(mGp.ui.progressSpinSyncprofText);
            mGp.ui.progressSpinMsg.setText(mGp.ui.progressSpinMsgText);
        } else {
            if (mStartStatus==START_STATUS_STARTING) {
                mStartStatus=START_STATUS_INITIALYZING;
                final NotifyEvent ntfy_priv_key=new NotifyEvent(mContext);
                ntfy_priv_key.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        KeyStoreUtil.resetSavedKey(mContext);
                        // phase26: the v10 wrapped blob is sealed under
                        // the SAME key pair — after recreation it can
                        // never unwrap again, so reset it too, or every
                        // v10-era save would throw forever. Fresh
                        // material is minted on the next save (the
                        // rotation's stranding check tolerates the
                        // absent v9 blob).
                        KeyStoreUtil.resetSavedKeyV10(mContext);
                        processOnResumeForStart();
                    }

                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                        processOnResumeForStart();
                    }
                });

                Thread th=new Thread() {
                    @Override
                    public void run() {
                        final boolean corrupted=!isValidPrivateKey();
                        mUiHandler.post(new Runnable(){
                            @Override
                            public void run() {
                                if (corrupted) {
                                    mCommonDlg.showCommonDialog(true, "E",mContext.getString(R.string.msgs_smbsync_main_private_key_corrupted_title),
                                            mContext.getString(R.string.msgs_smbsync_main_private_key_corrupted_msg), ntfy_priv_key);
                                } else {
                                    processOnResumeForStart();
                                }
                            }
                        });
                    }
                };
                th.start();
            }
        }
    }

    private boolean isValidPrivateKey() {
        boolean result=false;
        try {
            KeyStoreUtil.getGeneratedPasswordNewVersion(mContext, SMBSYNC2_KEY_STORE_ALIAS);
            result=true;
        } catch (Exception e) {
            e.printStackTrace();
//                mUtil.addDebugMsg(1, "E", e.toString());
            String stm= MiscUtil.getStackTraceString(e);
            mUtil.addDebugMsg(1, "E", stm);
        }
        return result;
    }

    private void processOnResumeForStart() {
        final Dialog pd= CommonDialog.showProgressSpinIndicator(mActivity);
        pd.show();
        Thread th = new Thread() {
            @Override
            public void run() {
                if (mSyncTaskListCreateRequired) {
                    mSyncTaskListCreateRequired=false;
                    mUtil.addDebugMsg(1, "I", "Sync task list creation started.");
                    synchronized (mGp.syncTaskList) {
                        ArrayList<SyncTaskItem> task_list = SyncTaskUtil.createSyncTaskList(mContext, mGp, mUtil, false);
                        for(SyncTaskItem sti:task_list) {
                            mGp.syncTaskList.add(sti);
                            mUtil.addDebugMsg(1, "I", "Sync task list added, name="+sti.getSyncTaskName());
                        }
                    }
                    if (mGp.debuggable) {
                    }
                    mUtil.addDebugMsg(1, "I", "Sync task list creation ended.");
                } else {
                    mUtil.addDebugMsg(1, "I", "Sync task list was already created.");
                }
//                    ExportToSMBSync3.saveConfigListToExportFile(mContext, "/sdcard/smbsync2.xml", mGp.syncTaskList, mGp.syncScheduleList);
                mUiHandler.post(new Runnable(){
                    @Override
                    public void run() {
                        NotifyEvent stg__ntfy = new NotifyEvent(mContext);
                        stg__ntfy.setListener(new NotifyEventListener() {
                            private void openServiceAfterPermissions() {
                                NotifyEvent svc_ntfy = new NotifyEvent(mContext);
                                svc_ntfy.setListener(new NotifyEventListener() {
                                    @Override
                                    public void positiveResponse(Context c, Object[] o) {
                                        mStartStatus= START_STATUS_COMPLETED;
                                        setMainListener();
                                        NotifyEvent app_pswd_ntfy = new NotifyEvent(mContext);
                                        app_pswd_ntfy.setListener(new NotifyEventListener() {
                                            @Override
                                            public void positiveResponse(Context c, Object[] o) {
                                                publishTasksTab();
                                                if (mGp.syncThreadActive) {
                                                    // phase30 (item 3): the Messages TAB
                                                    // merged into History — a running sync
                                                    // now focuses the merged tab.
                                                    mMainTabLayout.setCurrentTabByName(mTabNameHistory);
                                                } else {
                                                    mGp.ui.messageListViewMoveToBottomRequired=true;
                                                }
                                                pd.dismiss();
                                            }
                                            @Override
                                            public void negativeResponse(Context c, Object[] o) {
                                                pd.dismiss();
                                                finish();
                                            }
                                        });
                                        ApplicationPasswordUtil.applicationPasswordAuthentication(mGp, mActivity, getSupportFragmentManager(),
                                                mUtil, false, app_pswd_ntfy, ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_START_APPLICATION);
                                    }
                                    @Override
                                    public void negativeResponse(Context c, Object[] o) {}
                                });
                                openService(svc_ntfy);
                            }

                            @Override
                            public void positiveResponse(Context context, Object[] objects) {
                                // phase29 (targetSdk 33): fold the POST_NOTIFICATIONS
                                // runtime request into the cold-start flow — after
                                // storage, before the service open. Denial continues
                                // the flow (survivable: syncs run silently).
                                // phase29-review: ONCE — the persisted marker stops
                                // the ask repeating at every process start.
                                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(mContext);
                                if (sp.getBoolean(NOTIFICATION_PERMISSION_ASKED_ONCE_KEY, false)) {
                                    openServiceAfterPermissions();
                                    return;
                                }
                                sp.edit().putBoolean(NOTIFICATION_PERMISSION_ASKED_ONCE_KEY, true).commit();
                                NotifyEvent notif__ntfy = new NotifyEvent(mContext);
                                notif__ntfy.setListener(new NotifyEventListener() {
                                    @Override
                                    public void positiveResponse(Context context, Object[] objects) {
                                        openServiceAfterPermissions();
                                    }

                                    @Override
                                    public void negativeResponse(Context context, Object[] objects) {
                                        // A denied POST_NOTIFICATIONS still opens the
                                        // service — denial is survivable BY DESIGN.
                                        openServiceAfterPermissions();
                                    }
                                });
                                maybeRequestNotificationPermission(notif__ntfy);
                            }

                            @Override
                            public void negativeResponse(Context context, Object[] objects) {}
                        });
                        checkRequiredPermissions(stg__ntfy);

                    }
                });
            }
        };
        th.setPriority(Thread.NORM_PRIORITY);
        th.start();
    }

    private void setMainListener() {
        setCallbackListener();
        setActivityForeground(true);
        setUiEnabled();
        if (mRestoreType == RESTART_BY_KILLED) {
            restoreTaskData();
            mUtil.addLogMsg("W", mContext.getString(R.string.msgs_smbsync_main_restart_by_killed));
            mMainTabLayout.setCurrentTabByName(mTabNameHistory);
        } else if (mRestoreType == RESTART_BY_DESTROYED) {
            restoreTaskData();
            mUtil.addLogMsg("W", mContext.getString(R.string.msgs_smbsync_main_restart_by_destroyed));
            mMainTabLayout.setCurrentTabByName(mTabNameHistory);
        } else {
            if (mGp.syncThreadActive) mMainTabLayout.setCurrentTabByName(mTabNameHistory);
        }
        checkStorageStatus();
        // phase30 (items 3+4): the History/Messages bottom strips are
        // gone; the surviving actions live in long-press ActionMode CABs
        // (setMessageConsoleCabListener/setHistoryCabListener).
        setMessageConsoleCabListener();
        setSyncTaskContextButtonNormalMode();

        setHistoryCabListener();

        setScheduleContextButtonNormalMode();

        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
        ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
        setScheduleTabMessage();

        deleteTaskData();
//                    ScheduleUtil.setSchedulerInfo(mGp, mUtil);
        reshowDialogWindow();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, " + "mStartStatus=" + mStartStatus);
    }

    @Override
    protected void onPause() {
        super.onPause();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered " + ",currentView=" + mCurrentTab +
                ", getChangingConfigurations=" + String.format("0x%08x", getChangingConfigurations()));
        if (!isTaskTermination) saveTaskData();
        CommonUtilities.saveMsgList(mGp);//Save last updated message tab list
    }

    @Override
    protected void onStop() {
        super.onStop();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        setActivityForeground(false);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
    }

//    @Override
//    protected void onNewIntent(Intent received_intent) {
//        super.onNewIntent(received_intent);
//        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
//
////        if (received_intent.getAction()!=null && !received_intent.getAction().equals("")) {
////            Intent in=new Intent(received_intent.getAction());
////            in.setClass(this, SyncReceiver.class);
////            if (received_intent.getExtras() != null) in.putExtras(received_intent.getExtras());
////            sendBroadcast(in,null);
////        }
//
//    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, " +
                "isFinishing=" + isFinishing() +
                ", changingConfigurations=" + String.format("0x%08x", getChangingConfigurations()));
        setActivityForeground(false);
        unsetCallbackListener();

        CommonUtilities.saveMsgList(mGp);

        if (isFinishing()) {
            deleteTaskData();
//            mGp.logCatActive=false;
//            mGp.clearParms();
        }
        mGp.appPasswordAuthValidated=false;
        mGp.activityIsFinished = isFinishing();
        mGp.ui.clearActivityReferences();
        closeService();
        LogUtil.flushLog(mContext, mGp);

        System.gc();

    }

    @Override
    public void onConfigurationChanged(final Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (mUtil != null) {
            mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " Entered, ",
                    "New orientation=" + newConfig.orientation +
                            ", New language=", newConfig.locale.getLanguage());
        }
        if (Build.VERSION.SDK_INT<26) mActivity.getResources().updateConfiguration(newConfig, mActivity.getResources().getDisplayMetrics());
        // phase31: while the promoted full-screen editor is open it owns
        // the window; it re-binds its own views (reInitViewWidget) and the
        // deferred reload runs when it closes.
        if (isSyncTaskEditorOpen()) {
            mReloadScreenDeferredByEditor = true;
            return;
        }
        reloadScreen(false);
    }

//    private void applicationPasswordAuthentication(final NotifyEvent p_ntfy) {
//        NotifyEvent start_ntfy = new NotifyEvent(mContext);
//        start_ntfy.setListener(new NotifyEventListener() {
//            @Override
//            public void positiveResponse(Context context, Object[] objects) {
//                p_ntfy.notifyToListener(true, null);
//            }
//            @Override
//            public void negativeResponse(Context context, Object[] objects) {
//                p_ntfy.notifyToListener(false, null);
//            }
//        });
//        ApplicationPasswordUtil.applicationPasswordAuthentication(mGp, mActivity, getSupportFragmentManager(),
//                mUtil, false, start_ntfy, ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_START_APPLICATION);
//    }

    private void setActivityForeground(boolean fore_ground) {
        if (mSvcClient != null) {
            try {
                if (fore_ground) mSvcClient.aidlSetActivityInForeground();
                else mSvcClient.aidlSetActivityInBackground();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }


    private void showSystemInfo() {
        final Dialog dialog = new Dialog(mActivity, mGp.applicationTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.common_dialog);

        final LinearLayout ll_title=(LinearLayout) dialog.findViewById(R.id.common_dialog_title_view);
        ll_title.setBackgroundColor(mGp.themeColorList.title_background_color);
        final TextView tv_title=(TextView)dialog.findViewById(R.id.common_dialog_title);
        tv_title.setTextColor(mGp.themeColorList.title_text_color);
        final TextView tv_msg_old=(TextView)dialog.findViewById(R.id.common_dialog_msg);
        tv_msg_old.setVisibility(TextView.GONE);
        final NonWordwrapTextView tv_msg=(NonWordwrapTextView) dialog.findViewById(R.id.common_dialog_nonwordwrap_text_view);
        tv_msg.setVisibility(TextView.VISIBLE);
        tv_msg.setWordWrapEnabled(mGp.settingSyncMessageUseStandardTextView);
//        if (Build.VERSION.SDK_INT>=23) tv_msg.setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY);
        final Button btn_copy=(Button)dialog.findViewById(R.id.common_dialog_btn_ok);
        final Button btn_close=(Button)dialog.findViewById(R.id.common_dialog_btn_cancel);
        final Button btn_send=(Button)dialog.findViewById(R.id.common_dialog_extra_button);
        btn_send.setText(mContext.getString(R.string.msgs_info_storage_send_btn_title));
        btn_send.setVisibility(Button.VISIBLE);

        tv_title.setText(mContext.getString(R.string.msgs_menu_list_storage_info));
        btn_close.setText(mContext.getString(R.string.msgs_common_dialog_close));
        btn_copy.setText(mContext.getString(R.string.msgs_info_storage_copy_clipboard));

        ArrayList<String>sil= CommonUtilities.listSystemInfo(mContext, mGp);
        String si_text="";
        for(String si_item:sil) si_text+=si_item+"\n";

        tv_msg.setText(si_text);

        CommonDialog.setDlgBoxSizeLimit(dialog,true);

        btn_copy.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                android.content.ClipboardManager cm=(android.content.ClipboardManager) mContext.getSystemService(Context.CLIPBOARD_SERVICE);
                // phase30 credential-surface hardening: system info
                // carries storage paths — sensitive clip on 33+
                ClipData cd=ClipData.newPlainText("SMBSync2 storage info", tv_msg.getOriginalText().toString());
                if (Build.VERSION.SDK_INT >= 33) {
                    cd.getDescription().setExtras(new PersistableBundle());
                    cd.getDescription().getExtras().putBoolean(
                            android.content.ClipDescription.EXTRA_IS_SENSITIVE, true);
                }
                cm.setPrimaryClip(cd);
                CommonUtilities.showToastMessageLong(mActivity, mContext.getString(R.string.msgs_info_storage_copy_completed));
            }
        });

        btn_close.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });

        btn_send.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                NotifyEvent ntfy=new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        String desc=(String)objects[0];
                        Intent intent=new Intent();
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        intent.setAction(Intent.ACTION_SEND);
                        intent.setType("message/rfc822");
//                intent.setType("text/plain");
//                intent.setType("application/zip");

                        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{"gm.developer.fhoshino@gmail.com"});
//                intent.putExtra(Intent.EXTRA_CC, new String[]{"cc@example.com"});
//                intent.putExtra(Intent.EXTRA_BCC, new String[]{"bcc@example.com"});
                        intent.putExtra(Intent.EXTRA_SUBJECT, "SMBSync2 System Info");
                        intent.putExtra(Intent.EXTRA_TEXT, desc+ "\n\n\n"+tv_msg.getOriginalText().toString());
//                intent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(lf));
                        mContext.startActivity(intent);
                    }
                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                    }
                });
                getProblemDescription(ntfy);
            }
        });

        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialogInterface) {
                btn_close.performClick();
            }
        });

        dialog.show();
    }

    private void getProblemDescription(final NotifyEvent p_ntfy) {
        final Dialog dialog = new Dialog(mActivity, mGp.applicationTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.single_item_input_dlg);

        LinearLayout ll_dlg_view = (LinearLayout) dialog.findViewById(R.id.single_item_input_dlg_view);
        CommonUtilities.setDialogBoxOutline(mContext, ll_dlg_view);
//        ll_dlg_view.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);

        final LinearLayout title_view = (LinearLayout) dialog.findViewById(R.id.single_item_input_title_view);
        final TextView tv_title = (TextView) dialog.findViewById(R.id.single_item_input_title);
        title_view.setBackgroundColor(mGp.themeColorList.title_background_color);
        tv_title.setTextColor(mGp.themeColorList.title_text_color);
        tv_title.setText(mContext.getString(R.string.msgs_your_problem_title));

        final TextView tv_msg=(TextView)dialog.findViewById(R.id.single_item_input_msg);
        tv_msg.setVisibility(TextView.GONE);
        final TextView tv_desc=(TextView)dialog.findViewById(R.id.single_item_input_name);
        tv_desc.setText(mContext.getString(R.string.msgs_your_problem_msg));
        final EditText et_msg=(EditText)dialog.findViewById(R.id.single_item_input_dir);
        et_msg.setHint(mContext.getString(R.string.msgs_your_problem_hint));
        et_msg.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        final Button btn_ok=(Button)dialog.findViewById(R.id.single_item_input_ok_btn);
        final Button btn_cancel=(Button)dialog.findViewById(R.id.single_item_input_cancel_btn);

//        btn_cancel.setText(mContext.getString(R.string.msgs_common_dialog_close));

        CommonDialog.setDlgBoxSizeLimit(dialog,true);

        btn_ok.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                NotifyEvent ntfy_desc=new NotifyEvent(mContext);
                ntfy_desc.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        p_ntfy.notifyToListener(true, new Object[]{et_msg.getText().toString()});
                        dialog.dismiss();
                    }

                    @Override
                    public void negativeResponse(Context context, Object[] objects) {
                    }
                });
                if (et_msg.getText().length()==0) {
                    mUtil.showCommonDialog(true, "W", mContext.getString(R.string.msgs_your_problem_no_desc),"",ntfy_desc);
                } else {
                    ntfy_desc.notifyToListener(true, null);
                }
            }
        });

        btn_cancel.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });

        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialogInterface) {
                btn_cancel.performClick();
            }
        });

        dialog.show();
    }

    private void showBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= 23) {
            Intent intent = new Intent();
//            String packageName = mContext.getPackageName();
//            PowerManager pm = (PowerManager) mContext.getSystemService(Context.POWER_SERVICE);
//            if (pm.isIgnoringBatteryOptimizations(packageName)) {
//                intent.setAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
//                startActivity(intent);
//                mUtil.addDebugMsg(1, "I", "Invoke battery optimization settings");
//            } else {
//                intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
//                intent.setData(Uri.parse("package:" + packageName));
//                startActivity(intent);
//                mUtil.addDebugMsg(1, "I", "Request ignore battery optimization");
//            }
            intent.setAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            mUtil.addDebugMsg(1, "I", "Invoke battery optimization settings");
            try {
                startActivity(intent);
            } catch(Exception e) {
                mCommonDlg.showCommonDialog(false, "E", "Invoke Battery optimization error", "error="+e.getMessage(), null);
            }

        }
    }

    class ViewSaveArea {
        public int current_tab_pos = 0;
        public int current_pager_pos = 0;
        public int prof_list_view_pos_x = 0, prof_list_view_pos_y = 0;
        public boolean prof_adapter_show_cb = false;
        public int msg_list_view_pos_x = 0, msg_list_view_pos_y = 0;
        public int sync_list_view_pos_x = 0, sync_list_view_pos_y = 0;
        public boolean sync_adapter_show_cb = false;

        public int prog_bar_view_visibility = ProgressBar.GONE,
                prog_spin_view_visibility = ProgressBar.GONE, confirm_view_visibility = ProgressBar.GONE;

        public String prog_prof = "", prog_msg = "";

        public ArrayList<SyncHistoryItem> sync_hist_list = null;

        public String confirm_msg = "";
        public String progress_bar_msg = "";
        public int progress_bar_progress = 0, progress_bar_max = 0;

        public ButtonViewContent confirm_cancel = new ButtonViewContent();
        public ButtonViewContent confirm_yes = new ButtonViewContent();
        public ButtonViewContent confirm_yes_all = new ButtonViewContent();
        public ButtonViewContent confirm_no = new ButtonViewContent();
        public ButtonViewContent confirm_no_all = new ButtonViewContent();
        public ButtonViewContent prog_bar_cancel = new ButtonViewContent();
        public ButtonViewContent prog_bar_immed = new ButtonViewContent();
        public ButtonViewContent prog_spin_cancel = new ButtonViewContent();
    }

    class ButtonViewContent {
        public String button_text = "";
        public boolean button_visible = true, button_enabled = true, button_clickable = true;
    }

    private void saveButtonStatus(Button btn, ButtonViewContent sv) {
        sv.button_text = btn.getText().toString();
        sv.button_clickable = btn.isClickable();
        sv.button_enabled = btn.isEnabled();
        sv.button_visible = btn.isShown();
    }

    private void restoreButtonStatus(Button btn, ButtonViewContent sv, OnClickListener ocl) {
        btn.setText(sv.button_text);
        btn.setClickable(sv.button_clickable);
        btn.setEnabled(sv.button_enabled);
//		if (sv.button_visible) btn.setVisibility(Button.VISIBLE);
//		else btn.setVisibility(Button.GONE);
        btn.setOnClickListener(ocl);
    }

    private void reloadScreen(boolean force_reload) {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " Entered, orientation="+mActivity.getResources().getConfiguration().orientation);
        ViewSaveArea vsa = null;
        vsa = saveViewContent();
        setContentView(R.layout.main_screen);
        mActionBar = getSupportActionBar();

        ArrayList<SyncTaskItem> pfl = mGp.ui.syncTaskAdapter.getArrayList();

        mGp.ui.syncMessageListView.setAdapter(null);

        ArrayList<SyncMessageItem> mfl=new ArrayList<SyncMessageItem>();
        if (mGp.ui.syncMessageListAdapter !=null) mfl=mGp.ui.syncMessageListAdapter.getMessageList();

        boolean sync_schedule_adapter_select_mode=mGp.ui.syncScheduleAdapter.isSelectMode();

        createTabView();

        mGp.ui.syncTaskAdapter = createSyncTaskAdapter(pfl);
        mGp.ui.syncTaskAdapter.setShowCheckBox(vsa.prof_adapter_show_cb);
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();

        mGp.ui.syncMessageListAdapter = new AdapterSyncMessage(mActivity, R.layout.msg_list_item_view, mfl, mGp);

        mGp.ui.syncHistoryAdapter = createHistoryAdapter(vsa.sync_hist_list);
        mGp.ui.syncHistoryAdapter.setShowCheckBox(vsa.sync_adapter_show_cb);
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();

        mGp.ui.syncScheduleAdapter.setSelectMode(sync_schedule_adapter_select_mode);

        initAdapterAndView();

        restoreViewContent(vsa);

        // phase30 (items 3+4): strips gone; CABs own the surviving
        // actions (see setMainListener twin note).
        setMessageConsoleCabListener();

        setHistoryCabListener();

        setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);

        if (mCurrentTab.equals(mTabNameTask)) {
            if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) exitHistoryCab();
            if (mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonSelectMode();
            else setSyncTaskContextButtonNormalMode();
        } else if (mCurrentTab.equals(mTabNameHistory)) {
            if (mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonSelectMode();
            else setSyncTaskContextButtonNormalMode();
        }

        if (isUiEnabled()) setUiEnabled();
        else setUiDisabled();
        vsa = null;

        // phase31-review: setContentView re-created the editor overlay
        // container — re-assert the host state a retained editor
        // registered before the view existed (config-change relaunch:
        // FragmentManager restores + onAttach fires inside
        // super.onCreate, BEFORE setContentView — the original
        // registration found a null container and could not show it).
        reapplySyncTaskEditorHostState();
    }

    private ViewSaveArea saveViewContent() {
        ViewSaveArea vsa = new ViewSaveArea();
        vsa.current_tab_pos = mMainTabLayout.getSelectedTabPosition();
        vsa.current_pager_pos = mMainViewPager.getCurrentItem();

        vsa.prof_list_view_pos_x = mGp.ui.tasksScrollController.getFirstVisibleIndex();
        vsa.prof_list_view_pos_y = mGp.ui.tasksScrollController.getFirstVisibleScrollOffset();
        vsa.prof_adapter_show_cb = mGp.ui.syncTaskAdapter.isShowCheckBox();
        vsa.msg_list_view_pos_x = mGp.ui.syncMessageListView.getFirstVisiblePosition();
        if (mGp.ui.syncMessageListView.getChildAt(0) != null)
            vsa.msg_list_view_pos_y = mGp.ui.syncMessageListView.getChildAt(0).getTop();
        vsa.sync_list_view_pos_x = mGp.ui.historyScrollController.getFirstVisibleIndex();
        vsa.sync_list_view_pos_y = mGp.ui.historyScrollController.getFirstVisibleScrollOffset();
        vsa.sync_adapter_show_cb = mGp.ui.syncHistoryAdapter.isShowCheckBox();

        vsa.prog_prof = mGp.ui.progressSpinSyncprof.getText().toString();
        vsa.prog_msg = mGp.ui.progressSpinMsg.getText().toString();
        vsa.progress_bar_progress = mGp.ui.progressBarPb.getProgress();
        vsa.progress_bar_max = mGp.ui.progressBarPb.getMax();

        vsa.prog_bar_view_visibility = mGp.ui.progressBarView.getVisibility();
        vsa.confirm_view_visibility = mGp.ui.confirmView.getVisibility();
        vsa.prog_spin_view_visibility = mGp.ui.progressSpinView.getVisibility();

        saveButtonStatus(mGp.ui.confirmCancel, vsa.confirm_cancel);
        saveButtonStatus(mGp.ui.confirmYes, vsa.confirm_yes);
        saveButtonStatus(mGp.ui.confirmYesAll, vsa.confirm_yes_all);
        saveButtonStatus(mGp.ui.confirmNo, vsa.confirm_no);
        saveButtonStatus(mGp.ui.confirmNoAll, vsa.confirm_no_all);
        saveButtonStatus(mGp.ui.progressBarCancel, vsa.prog_bar_cancel);
        saveButtonStatus(mGp.ui.progressSpinCancel, vsa.prog_spin_cancel);
        saveButtonStatus(mGp.ui.progressBarImmed, vsa.prog_bar_immed);

        vsa.confirm_msg = mGp.ui.confirmMsg.getText().toString();

        vsa.progress_bar_msg = mGp.ui.progressBarMsg.getText().toString();

        vsa.sync_hist_list = mGp.ui.syncHistoryAdapter.getSyncHistoryList();

        return vsa;
    }

    private void restoreViewContent(final ViewSaveArea vsa) {
        mWhileRestoreViewProcess=true;
        mMainTabLayout.setCurrentTabByPosition(vsa.current_tab_pos);
        mMainViewPager.setCurrentItem(vsa.current_pager_pos);
        mWhileRestoreViewProcess=false;

        mGp.ui.tasksScrollController.requestScrollTo(vsa.prof_list_view_pos_x, vsa.prof_list_view_pos_y);
        mGp.ui.syncMessageListView.setSelectionFromTop(vsa.msg_list_view_pos_x, vsa.msg_list_view_pos_y);
        mGp.ui.historyScrollController.requestScrollTo(vsa.sync_list_view_pos_x, vsa.sync_list_view_pos_y);

        mGp.ui.confirmMsg.setText(vsa.confirm_msg);

        restoreButtonStatus(mGp.ui.confirmCancel, vsa.confirm_cancel, mGp.ui.confirmCancelListener);
        restoreButtonStatus(mGp.ui.confirmYes, vsa.confirm_yes, mGp.ui.confirmYesListener);
        restoreButtonStatus(mGp.ui.confirmYesAll, vsa.confirm_yes_all, mGp.ui.confirmYesAllListener);
        restoreButtonStatus(mGp.ui.confirmNo, vsa.confirm_no, mGp.ui.confirmNoListener);
        restoreButtonStatus(mGp.ui.confirmNoAll, vsa.confirm_no_all, mGp.ui.confirmNoAllListener);
        restoreButtonStatus(mGp.ui.progressBarCancel, vsa.prog_bar_cancel, mGp.ui.progressBarCancelListener);
        restoreButtonStatus(mGp.ui.progressSpinCancel, vsa.prog_spin_cancel, mGp.ui.progressSpinCancelListener);
        restoreButtonStatus(mGp.ui.progressBarImmed, vsa.prog_bar_immed, mGp.ui.progressBarImmedListener);

        mGp.ui.progressBarMsg.setText(vsa.progress_bar_msg);
        mGp.ui.progressBarPb.setMax(vsa.progress_bar_max);
        mGp.ui.progressBarPb.setProgress(vsa.progress_bar_progress);

        mGp.ui.progressSpinSyncprof.setText(vsa.prog_prof);
        mGp.ui.progressSpinMsg.setText(vsa.prog_msg);
        mGp.ui.scheduleInfoView.setText(mGp.ui.scheduleInfoText);
        mGp.ui.scheduleErrorView.setText(mGp.ui.scheduleErrorText);
        if (mGp.ui.scheduleErrorText.equals("")) mGp.ui.scheduleErrorView.setVisibility(TextView.GONE);
        else mGp.ui.scheduleErrorView.setVisibility(TextView.VISIBLE);

        if (vsa.prog_bar_view_visibility != LinearLayout.GONE) {
            mGp.ui.progressBarView.bringToFront();
//            mGp.ui.progressBarView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
            mGp.ui.progressBarView.setVisibility(LinearLayout.VISIBLE);
        } else mGp.ui.progressBarView.setVisibility(LinearLayout.GONE);

        if (vsa.prog_spin_view_visibility != LinearLayout.GONE) {
            mGp.ui.progressSpinView.bringToFront();
//            mGp.ui.progressSpinView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
            mGp.ui.progressSpinView.setVisibility(LinearLayout.VISIBLE);
        } else mGp.ui.progressSpinView.setVisibility(LinearLayout.GONE);

        if (vsa.confirm_view_visibility != LinearLayout.GONE) {
//            mGp.ui.confirmView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
            mGp.ui.confirmView.setVisibility(LinearLayout.VISIBLE);
            mGp.ui.confirmView.bringToFront();
        } else {
            mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
        }

    }

    private void initAdapterAndView() {
        mGp.ui.syncMessageListView.setAdapter(mGp.ui.syncMessageListAdapter);
        mGp.ui.syncMessageListView.setDrawingCacheEnabled(true);
        mGp.ui.syncMessageListView.setSelection(mGp.ui.syncMessageListAdapter.getCount() - 1);

        publishTasksTab();

        publishHistoryTab();
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
    }

    private AdapterSyncTask createSyncTaskAdapter(ArrayList<SyncTaskItem> task_list) {
        AdapterSyncTask adapter = new AdapterSyncTask(mActivity, task_list);
        adapter.setStateChangedCallback(new Runnable() {
            @Override
            public void run() {
                publishTasksTab();
            }
        });
        return adapter;
    }

    private void publishTasksTab() {
        if (mTasksTabViewModel == null || mTasksLabels == null || mGp.ui.syncTaskAdapter == null) return;
        final TasksLabels labels = mTasksLabels;
        TaskRowTextProvider textProvider =
                new TaskRowTextProvider() {
            @Override
            public String nameError(SyncTaskItem item) {
                return SyncTaskUtil.isValidSyncTaskName(mContext, mGp.syncTaskList, item.getSyncTaskName(), true, true);
            }
        };
        TaskFolderRoots roots = new TaskFolderRoots(
                mGp.safMgr.getSdcardRootPath(),
                mGp.safMgr.getUsbRootPath());
        List<TaskRowState> rows = TasksUiStateMapper.buildRows(
                mGp.syncTaskList,
                mGp.ui.syncTaskAdapter.isShowCheckBox(),
                labels,
                textProvider,
                roots);
        String message = TasksUiStateMapper.buildMessage(rows.size(), labels);
        mTasksTabViewModel.publish(new TasksUiState(rows, message));
    }

    private AdapterSyncHistory createHistoryAdapter(ArrayList<SyncHistoryItem> history_list) {
        AdapterSyncHistory adapter = new AdapterSyncHistory(mActivity, history_list);
        adapter.setStateChangedCallback(new Runnable() {
            @Override
            public void run() {
                publishHistoryTab();
            }
        });
        return adapter;
    }

    private void publishHistoryTab() {
        if (mHistoryTabViewModel == null || mHistoryLabels == null || mGp.ui.syncHistoryAdapter == null) return;
        final HistoryLabels labels = mHistoryLabels;
        List<HistoryRowState> rows = HistoryUiStateMapper.buildRows(
                mGp.ui.syncHistoryAdapter.getSyncHistoryList(),
                mGp.ui.syncHistoryAdapter.isShowCheckBox(),
                labels);
        mHistoryTabViewModel.publish(new HistoryUiState(rows));
    }

    private LinearLayout mSyncTaskView;
    private LinearLayout mScheduleView;
    private LinearLayout mHistoryView;
    // phase30 (item 3): mMessageView merged INTO mHistoryView — the
    // message ListView now lives in main_history.xml; the Messages TAB
    // is gone (tab count 4 → 3).

    private CustomViewPager mMainViewPager;
    private CustomTabLayout mMainTabLayout;
    private boolean mWhileRestoreViewProcess=false;

    private void createTabView() {
        LinearLayout ll_main = (LinearLayout) findViewById(R.id.main_screen_view);
        LayoutInflater vi = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mSyncTaskView = (LinearLayout) vi.inflate(R.layout.main_sync_task, null);
        mScheduleView = (LinearLayout) vi.inflate(R.layout.main_schedule, null);
        mHistoryView = (LinearLayout) vi.inflate(R.layout.main_history, null);

        mGp.ui.syncMessageListView = (ListView) mHistoryView.findViewById(R.id.main_message_list_view);
        mGp.ui.syncMessageListView.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        mHistoryTabViewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        mHistoryLabels = HistoryLabels.fromContext(mContext);
        mHistoryTabListener = createHistoryTabListener();
        FrameLayout history_container = (FrameLayout) mHistoryView.findViewById(R.id.main_history_compose_container);
        history_container.addView(HistoryTabHost.createView(mActivity,
                mGp.settingScreenTheme, mGp.settingUseDynamicColor,
                mGp.themeColorList.text_color_warning, mGp.themeColorList.text_color_error,
                mGp.ui.historyScrollController, mHistoryTabViewModel, mHistoryTabListener));
        publishHistoryTab();

        mTasksTabViewModel = new ViewModelProvider(this).get(TasksViewModel.class);
        mTasksLabels = TasksLabels.fromContext(mContext);
        mTasksTabListener = createTasksTabListener();
        final boolean lightTheme = ThemeUtil.isLightThemeUsed(mContext);
        int runningColor = lightTheme ? Color.argb(255, 0, 192, 192) : Color.argb(255, 0, 128, 128);
        int testModeColor = lightTheme ? Color.argb(64, 255, 32, 255) : Color.argb(64, 255, 0, 128);
        int errorColor = Color.argb(64, 255, 0, 0);
        FrameLayout tasks_container = (FrameLayout) mSyncTaskView.findViewById(R.id.main_sync_task_compose_container);
        tasks_container.addView(TasksTabHost.createView(mActivity,
                mGp.settingScreenTheme, mGp.settingUseDynamicColor,
                mGp.themeColorList.text_color_warning,
                runningColor, testModeColor, errorColor,
                mGp.ui.tasksScrollController, mTasksTabViewModel, mTasksTabListener));
        publishTasksTab();

        mGp.ui.syncScheduleAdapter = new AdapterScheduleList(mActivity, mGp.syncScheduleList);
        mScheduleTabViewModel = new ViewModelProvider(this).get(ScheduleViewModel.class);
        mScheduleLabels = ScheduleLabels.fromContext(mContext);
        mScheduleTabListener = createScheduleTabListener();
        mGp.ui.syncScheduleAdapter.setStateChangedCallback(new Runnable() {
            @Override
            public void run() {
                publishScheduleTab();
            }
        });
        FrameLayout schedule_container = (FrameLayout) mScheduleView.findViewById(R.id.main_schedule_compose_container);
        schedule_container.addView(ScheduleTabHost.createView(mActivity,
                mGp.settingScreenTheme, mGp.settingUseDynamicColor,
                mGp.themeColorList.text_color_warning, mGp.themeColorList.text_color_disabled,
                mScheduleTabViewModel, mScheduleTabListener));
        setScheduleTabMessage();

        mGp.ui.scheduleInfoView = (TextView) findViewById(R.id.main_schedule_view_info);
//        mGp.ui.scheduleInfoView.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.scheduleInfoView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                CommonDialog.showPopupMessageAsUpAnchorView(mActivity, mGp.ui.scheduleInfoView, mGp.ui.scheduleInfoView.getText().toString(), 2,
                        -(int)CommonDialog.toPixel(mContext.getResources(), 50));
                return true;
            }
        });
        mGp.ui.scheduleErrorView = (TextView) findViewById(R.id.main_schedule_view_error);
        mGp.ui.scheduleErrorView.setText(mGp.ui.scheduleErrorText);
        mGp.ui.scheduleErrorView.setTextColor(mGp.themeColorList.text_color_warning);
        if (mGp.ui.scheduleErrorText.equals("")) mGp.ui.scheduleErrorView.setVisibility(TextView.GONE);
        else mGp.ui.scheduleErrorView.setVisibility(TextView.VISIBLE);


        mGp.ui.confirmView = (LinearLayout) findViewById(R.id.main_dialog_confirm_view);
//        mGp.ui.confirmView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
        mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
        mGp.ui.confirmOverrideView=(LinearLayout) findViewById(R.id.main_dialog_confirm_override_view);
        mGp.ui.confirmConflictView=(LinearLayout) findViewById(R.id.main_dialog_confirm_conflict_view);
        mGp.ui.confirmMsg = (TextView) findViewById(R.id.main_dialog_confirm_msg);
//        mGp.ui.confirmMsg.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.confirmCancel = (Button) findViewById(R.id.main_dialog_confirm_sync_cancel);
        setButtonColor(mGp.ui.confirmCancel);
//        if (mGp.themeColorList.theme_is_light)
//            mGp.ui.confirmCancel.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.confirmYes = (Button) findViewById(R.id.copy_delete_confirm_yes);
        setButtonColor(mGp.ui.confirmYes);
//        mGp.ui.confirmYes.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.confirmNo = (Button) findViewById(R.id.copy_delete_confirm_no);
        setButtonColor(mGp.ui.confirmNo);
//        mGp.ui.confirmNo.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.confirmYesAll = (Button) findViewById(R.id.copy_delete_confirm_yesall);
        setButtonColor(mGp.ui.confirmYesAll);
//        mGp.ui.confirmYesAll.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.confirmNoAll = (Button) findViewById(R.id.copy_delete_confirm_noall);
        setButtonColor(mGp.ui.confirmNoAll);
//        mGp.ui.confirmNoAll.setTextColor(mGp.themeColorList.text_color_primary);

        mGp.ui.confirmDialogConflictFilePathA=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_a_path);
        mGp.ui.confirmDialogConflictFileLengthA=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_a_length);
        mGp.ui.confirmDialogConflictFileLastModA=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_a_last_mod);
        mGp.ui.confirmDialogConflictFilePathB=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_b_path);
        mGp.ui.confirmDialogConflictFileLengthB=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_b_length);
        mGp.ui.confirmDialogConflictFileLastModB=(TextView) findViewById(R.id.main_dialog_confirm_conflict_pair_b_last_mod);
        mGp.ui.confirmDialogConflictButtonSelectA=(Button) findViewById(R.id.main_dialog_confirm_conflict_select_pair_a_btn);
        setButtonColor(mGp.ui.confirmDialogConflictButtonSelectA);
        mGp.ui.confirmDialogConflictButtonSelectB=(Button) findViewById(R.id.main_dialog_confirm_conflict_select_pair_b_btn);
        setButtonColor(mGp.ui.confirmDialogConflictButtonSelectB);
        mGp.ui.confirmDialogConflictButtonSyncIgnoreFile=(Button) findViewById(R.id.main_dialog_confirm_conflict_ignore_file_btn);
        setButtonColor(mGp.ui.confirmDialogConflictButtonSyncIgnoreFile);
        mGp.ui.confirmDialogConflictButtonCancelSyncTask=(Button) findViewById(R.id.main_dialog_confirm_conflict_cancel_sync_task_btn);
        setButtonColor(mGp.ui.confirmDialogConflictButtonCancelSyncTask);

        mGp.ui.progressBarView = (LinearLayout) findViewById(R.id.main_dialog_progress_bar_view);
//        mGp.ui.progressBarView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
        mGp.ui.progressBarView.setVisibility(LinearLayout.GONE);
        mGp.ui.progressBarMsg = (TextView) findViewById(R.id.main_dialog_progress_bar_msg);
//        mGp.ui.progressBarMsg.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.progressBarPb = (ProgressBar) findViewById(R.id.main_dialog_progress_bar_progress);

        mGp.ui.progressBarCancel = (Button) findViewById(R.id.main_dialog_progress_bar_btn_cancel);
        setButtonColor(mGp.ui.progressBarCancel);
//        if (mGp.themeColorList.theme_is_light)
//            mGp.ui.progressBarCancel.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.progressBarImmed = (Button) findViewById(R.id.main_dialog_progress_bar_btn_immediate);
        setButtonColor(mGp.ui.progressBarImmed);
//        if (mGp.themeColorList.theme_is_light)
//            mGp.ui.progressBarImmed.setTextColor(mGp.themeColorList.text_color_primary);


        mGp.ui.progressSpinView = (LinearLayout) findViewById(R.id.main_dialog_progress_spin_view);
//        mGp.ui.progressSpinView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
        mGp.ui.progressSpinView.setVisibility(LinearLayout.GONE);
        mGp.ui.progressSpinSyncprof = (TextView) findViewById(R.id.main_dialog_progress_spin_syncprof);
//        mGp.ui.progressSpinSyncprof.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.progressSpinMsg = (TextView) findViewById(R.id.main_dialog_progress_spin_syncmsg);
//        mGp.ui.progressSpinMsg.setTextColor(mGp.themeColorList.text_color_primary);
        mGp.ui.progressSpinCancel = (Button) findViewById(R.id.main_dialog_progress_spin_btn_cancel);
        setButtonColor(mGp.ui.progressSpinCancel);
//        if (mGp.themeColorList.theme_is_light)
//            mGp.ui.progressSpinCancel.setTextColor(mGp.themeColorList.text_color_primary);

        createContextView();

        mMainTabLayout = (CustomTabLayout) findViewById(R.id.main_tab_layout);
        mMainTabLayout.addTab(mTabNameTask);
        mMainTabLayout.addTab(mTabNameSchedule);
        mMainTabLayout.addTab(mTabNameHistory);
        mMainTabLayout.setTabMode(TabLayout.MODE_SCROLLABLE);
        mMainTabLayout.adjustTabWidth();

        // phase30 (item 3): 4 tabs → 3 — Messages merged into History.
        View[] tab_view=new View[]{mSyncTaskView, mScheduleView, mHistoryView};
        CustomViewPagerAdapter adapter = new CustomViewPagerAdapter(mActivity, tab_view);
        mMainViewPager = (CustomViewPager) findViewById(R.id.main_screen_pager);
        mMainViewPager.setAdapter(adapter);
        mMainViewPager.setOffscreenPageLimit(tab_view.length);
        mMainViewPager.setOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                mUtil.addDebugMsg(2,"I","onPageSelected entered, pos="+position);
                mMainTabLayout.setCurrentTabByPosition(position);
                if (isUiEnabled()) setUiEnabled();
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                mUtil.addDebugMsg(2,"I","onPageScrollStateChanged entered, state="+state);
            }

            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                mUtil.addDebugMsg(2,"I","onPageScrolled entered, pos="+position);
            }
        });

        mMainTabLayout.setCurrentTabByName(mTabNameTask);
        mMainViewPager.setCurrentItem(0);

        mMainTabLayout.setOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                String tabId=(String)tab.getTag();
                mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered. tab=" + tabId + ",v=" + mCurrentTab);

                mActionBar.setIcon(R.drawable.smbsync);
                mActionBar.setHomeButtonEnabled(false);
                mActionBar.setTitle(R.string.app_name);

                mMainViewPager.setCurrentItem(mMainTabLayout.getSelectedTabPosition());

                if (!mWhileRestoreViewProcess) {
                    if (mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                        mGp.ui.syncTaskAdapter.setShowCheckBox(false);
                        mGp.ui.syncTaskAdapter.setAllItemChecked(false);
                        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                        setSyncTaskContextButtonNormalMode();
                    }

                    if (mGp.ui.syncScheduleAdapter.isSelectMode()) {
                        mGp.ui.syncScheduleAdapter.setSelectMode(false);
                        mGp.ui.syncScheduleAdapter.unselectAll();
                        mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                        setScheduleContextButtonNormalMode();
                    }

                    if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) {
                        mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
                        mGp.ui.syncHistoryAdapter.setAllItemChecked(false);
                        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                        exitHistoryCab();
                    } else {
                        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                    }
                }

                mCurrentTab = tabId;
                if (mMainViewModel != null) mMainViewModel.selectTab(tabId);
                refreshOptionMenu();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

    }

    private void setButtonColor(Button btn) {
//		if (Build.VERSION.SDK_INT<11) {
//			btn.setBackgroundColor(Color.DKGRAY);
//		}
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName(), " entered");
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_top, menu);

        new Handler().post(new Runnable() {
            @Override
            public void run() {
                //display toast info message for top action sync button
                View v_top_sync_btn = findViewById(R.id.menu_top_sync);
                if (v_top_sync_btn != null) {
                    v_top_sync_btn.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            if (v.getId()== R.id.menu_top_sync) {
                                if (mGp.ui.syncTaskAdapter.isShowCheckBox())  {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_main_sync_selected_profiles_toast), 2);
                                } else {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_main_sync_auto_profiles_toast), 2);
                                }
                                return true;// notify long touch event is consumed
                            }
                            return false;
                        }
                    });
                }

                //display toast info message for top action schedule service button
                View v_top_schedule_btn = findViewById(R.id.menu_top_scheduler);
                if (v_top_schedule_btn != null) {
                    v_top_schedule_btn.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            if (v.getId()== R.id.menu_top_scheduler) {
                                if (mGp.settingScheduleSyncEnabled)  {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_schedule_list_edit_scheduler_service_toggle_disable), 2);
                                } else {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_schedule_list_edit_scheduler_service_toggle_enable), 2);
                                }
                                return true;// notify long touch event is consumed
                            }
                            return false;
                        }
                    });
                }

                //start schedules top button
                //display toast info message for top action execute button
                View v_top_execute_btn = findViewById(R.id.menu_top_exec_schedule);
                if (v_top_execute_btn != null) {
                    v_top_execute_btn.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            if (v.getId()== R.id.menu_top_exec_schedule) {
                                if (mGp.ui.syncScheduleAdapter.isSelectMode())  {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_schedule_list_edit_execute_selected_schedule), 2);
                                } else {
                                    CommonDialog.showPopupMessageAsDownAnchorView(mActivity, v, mContext.getString(R.string.msgs_schedule_list_edit_execute_all_enabled_schedule), 2);
                                }
                                return true;// notify long touch event is consumed
                            }
                            return false;
                        }
                    });
                }
            }
        });
        return super.onCreateOptionsMenu(menu);

        //return true;//super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName(), " entered, isUiEnabled()="+isUiEnabled());
        boolean pm_bo = false;
//        if (Build.VERSION.SDK_INT >= 23) {
//            menu.findItem(R.id.menu_top_show_battery_optimization).setVisible(true);
//            String packageName = mContext.getPackageName();
//            PowerManager pm = (PowerManager) mContext.getSystemService(Context.POWER_SERVICE);
//            pm_bo = pm.isIgnoringBatteryOptimizations(packageName);
//            String bo_title = "";
//            if (pm_bo)
//                bo_title = mContext.getString(R.string.msgs_menu_battery_optimization_disabled);
//            else bo_title = mContext.getString(R.string.msgs_menu_battery_optimization_enabled);
//            menu.findItem(R.id.menu_top_show_battery_optimization).setTitle(bo_title);
//        } else {
//            menu.findItem(R.id.menu_top_show_battery_optimization).setVisible(false);
//        }
//        LogCatUtil.prepareOptionMenu(mGp, mUtil, menu);

//        if (Build.VERSION.SDK_INT >= 27) {
//            if (Build.VERSION.SDK_INT>=29) {
//                if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED &&
//                        checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED) {
//                    menu.findItem(R.id.menu_top_request_grant_coarse_location).setVisible(false);
//                } else {
//                    menu.findItem(R.id.menu_top_request_grant_coarse_location).setVisible(true);
//                }
//            } else {
//                if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) {
//                    menu.findItem(R.id.menu_top_request_grant_coarse_location).setVisible(false);
//                } else {
//                    menu.findItem(R.id.menu_top_request_grant_coarse_location).setVisible(true);
//                }
//            }
//        } else {
//            menu.findItem(R.id.menu_top_request_grant_coarse_location).setVisible(false);
//        }

        // phase33c: schedule-toggle keeps a distinct disabled affordance
        // (ms_event_busy) — the legacy pair (enabled/disabled schedule
        // glyphs) is preserved through the Material Symbols swap.
        if (mGp.settingScheduleSyncEnabled) menu.findItem(R.id.menu_top_scheduler).setIcon(R.drawable.ms_schedule);
        else menu.findItem(R.id.menu_top_scheduler).setIcon(R.drawable.ms_event_busy);

        // phase30 (item 4): the strips' Add actions live in the
        // overflow, shown only on their own tab and only while the UI
        // is enabled (the strip era hid Add whenever !isUiEnabled()).
        boolean ui_enabled = isUiEnabled();
        menu.findItem(R.id.menu_top_add_sync_task).setVisible(ui_enabled && mCurrentTab.equals(mTabNameTask));
        menu.findItem(R.id.menu_top_add_schedule).setVisible(ui_enabled && mCurrentTab.equals(mTabNameSchedule));

        if (ui_enabled) {

            //only show top sync button if there is at least one auto and valid sync task
            //in sync task select mode: always show the top sync button if there is at least one valid sync task
            //if we select non valid sync tasks, on start, a proper message is shown to help user understand the way button works
            if (mCurrentTab.equals(mTabNameTask) && mGp.syncTaskList!=null && mGp.syncTaskList.size()>0) {
                menu.findItem(R.id.menu_top_sync).setVisible(false);
                for(SyncTaskItem sti:mGp.syncTaskList) {
                    if ((sti.isSyncTaskAuto() && !sti.isSyncTestMode()) ||
                            mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                        if (!sti.isSyncTaskError()) {//check for invalid sync task with error in master/target name, etc...
                            menu.findItem(R.id.menu_top_sync).setVisible(true);
                            break;
                        }
                    }
                }
            } else {
                menu.findItem(R.id.menu_top_sync).setVisible(false);
            }

            //only show top start schedule button if there is at least one enabled and valid schedule
            //in schedule select mode: always show the start schedule button if there is at least one valid schedule
            //if we select non valid schedules, on start, a proper message is shown to help user understand the way button works
            if (mCurrentTab.equals(mTabNameSchedule) && mGp.syncScheduleList!=null && mGp.syncScheduleList.size()>0) {
                menu.findItem(R.id.menu_top_scheduler).setVisible(true);
                menu.findItem(R.id.menu_top_exec_schedule).setVisible(false);
                for(ScheduleItem si:mGp.syncScheduleList) {
                    if (si.scheduleEnabled || mGp.ui.syncScheduleAdapter.isSelectMode()) {
                        if (ScheduleUtil.isValidScheduleItem(mContext, mGp, mGp.syncScheduleList, si, true, false).equals("")) {//check for invalid schedule (name, sync list)
                            menu.findItem(R.id.menu_top_exec_schedule).setVisible(true);
                            break;
                        }
                    }
                }
            } else {
                menu.findItem(R.id.menu_top_scheduler).setVisible(false);
                menu.findItem(R.id.menu_top_exec_schedule).setVisible(false);
            }
/*
            //issue: toast message state not updated on start
            MenuItem top_sync_btn = menu.findItem(R.id.menu_top_sync);
            View v = top_sync_btn.getActionView();
            //View v = findViewById(R.id.menu_top_sync);
            if (v != null) {
                v.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        if (SyncTaskUtil.getSyncTaskSelectedItemCount(mGp.ui.syncTaskAdapter) > 0)  {
                            CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_selected_profiles_toast));
                        } else {
                            CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_auto_profiles_toast));
                        }
                        return true;// notify long touch event is consumed
                    }
                });
            }
*/
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_settings), true);
            if (!mGp.externalStorageIsMounted) {
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_browse_log), false);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_export), false);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_import), false);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_log_management), false);
            } else {
                if (!mGp.settingLogOption)
                    menu.findItem(R.id.menu_top_browse_log).setVisible(false);
                else menu.findItem(R.id.menu_top_browse_log).setVisible(true);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_export), true);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_import), true);
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_log_management), true);
            }
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_about), true);
        } else {
            menu.findItem(R.id.menu_top_sync).setVisible(false);
            if (!mGp.settingLogOption) menu.findItem(R.id.menu_top_browse_log).setVisible(false);
            else menu.findItem(R.id.menu_top_browse_log).setVisible(true);
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_browse_log), true);
            if (!mGp.externalStorageIsMounted) {
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_browse_log), false);
            }
            if (!mGp.settingLogOption) {
                setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_browse_log), false);
            }

            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_export), false);
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_import), false);
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_settings), false);
            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_log_management), false);

            setMenuItemEnabled(menu, menu.findItem(R.id.menu_top_about), false);
            menu.findItem(R.id.menu_top_scheduler).setVisible(false);
            menu.findItem(R.id.menu_top_exec_schedule).setVisible(false);
        }

        return super.onPrepareOptionsMenu(menu);
    }

    private void setMenuItemEnabled(Menu menu, MenuItem menu_item, boolean enabled) {
        CommonDialog.setMenuItemEnabled(mActivity, menu, menu_item, enabled);
    }


    private boolean mScheduleEditorAvailable = true;

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                processHomeButtonPress();
                return true;
            case R.id.menu_top_sync:
                if (isUiEnabled()) {
                    if (mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                        if (SyncTaskUtil.getSyncTaskSelectedItemCount(mGp.ui.syncTaskAdapter) > 0) {
                            syncSelectedSyncTask();
                        } else {
                            //no sync task is selected
                            mUtil.showCommonDialog(false, "W", mContext.getString(R.string.msgs_main_sync_select_prof_no_active_profile), "", null);
                            return true;//do not reset to normal view to let user select a task
                        }
                    } else {
                        syncAutoSyncTask();
                    }
                    SyncTaskUtil.setAllSyncTaskToUnchecked(true, mGp.ui.syncTaskAdapter);
                    setSyncTaskContextButtonNormalMode();
                }
                return true;
            case R.id.menu_top_exec_schedule:
                if (isUiEnabled()) {
                    if (mGp.ui.syncScheduleAdapter.isSelectMode()) {
                        if (mGp.ui.syncScheduleAdapter.getSelectedItemCount() > 0) {
                            executeSelectedSchedule();
                        } else {
                            //no schedule is selected
                            mUtil.showCommonDialog(false, "W", mContext.getString(R.string.msgs_schedule_sync_selected_schedule_not_found), "", null);
                            return true;//do not reset to normal view to let user select a schedule
                        }
                    } else {
                        executeAllEnabledSchedule();
                    }
                    SyncTaskUtil.setAllSyncTaskToUnchecked(true, mGp.ui.syncTaskAdapter);
                    setScheduleContextButtonNormalMode();
                }
                return true;
            case R.id.menu_top_add_sync_task:
                // phase30 (item 4): the strip-era Add button re-homed here
                if (isUiEnabled()) taskActionAdd();
                return true;
            case R.id.menu_top_add_schedule:
                // phase30 (item 4): the strip-era Add button re-homed here
                if (isUiEnabled()) scheduleActionAdd();
                return true;
            case R.id.menu_top_browse_log:
                invokeLogFileBrowser();
                setContextButtonNormalMode();
                return true;
            case R.id.menu_top_export:
                NotifyEvent ntfy=new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context context, Object[] objects) {
                        mTaskUtil.exportSyncTaskListDlg();
                        setContextButtonNormalMode();
                    }
                    @Override
                    public void negativeResponse(Context context, Object[] objects) {}
                });
                ApplicationPasswordUtil.applicationPasswordAuthentication(mGp, mActivity, getSupportFragmentManager(),
                        mUtil, false, ntfy, ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_EXPORT_TASK_LIST);
                return true;
            case R.id.menu_top_import:
                importSyncTaskAndParms();
                setContextButtonNormalMode();
                return true;
            case R.id.menu_top_log_management:
                invokeLogManagement();
                setContextButtonNormalMode();
                return true;
            case R.id.menu_top_scheduler:
                toggleScheduleEnabled();
                return true;
            case R.id.menu_top_about:
                aboutSMBSync();
                setContextButtonNormalMode();
                return true;
            case R.id.menu_top_settings:
                invokeSettingsActivity();
                setContextButtonNormalMode();
                return true;
            // phase30 (item 1): battery-optimization/system-info/USB-UUID/
            // housekeep/select-storage moved to the About dialog;
            // add-shortcut deleted (dead path). See aboutSMBSync().
//            case R.id.menu_top_request_grant_coarse_location:
//                mGp.setSettingGrantCoarseLocationRequired(mContext, true);
//                checkLocationPermission(false);
//                return true;
//            case R.id.menu_top_start_logcat:
//                LogCatUtil.startLogCat(mGp, mGp.getLogDirName(),"logcat.txt");
//                return true;
//            case R.id.menu_top_stop_logcat:
//                LogCatUtil.stopLogCat(mGp, mUtil);
//                return true;
//            case R.id.menu_top_send_logcat:
//                LogCatUtil.sendLogCat(mActivity, mGp, mUtil, mGp.getLogDirName(), "logcat.txt");
//                return true;
        }
        if (isUiEnabled()) {
        }
        return false;
    }

    private void toggleScheduleEnabled() {
        NotifyEvent ntfy=new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                // phase29 (targetSdk 33): the schedule-enable path folds the
                // POST_NOTIFICATIONS request — the missed-schedule recovery
                // notification is the schedule feature's audible surface.
                // Whatever the outcome the enable proceeds (survivable).
                if (!mGp.settingScheduleSyncEnabled) {
                    NotifyEvent notif__ntfy = new NotifyEvent(mContext);
                    notif__ntfy.setListener(new NotifyEventListener() {
                        @Override
                        public void positiveResponse(Context c, Object[] o) {
                            proceedEnableScheduler();
                        }
                        @Override
                        public void negativeResponse(Context c, Object[] o) {
                            mUtil.addLogMsg("I",
                                    mContext.getString(R.string.msgs_main_notification_permission_declined_silent_mode));
                            proceedEnableScheduler();
                        }
                    });
                    maybeRequestNotificationPermission(notif__ntfy);
                } else {
                    proceedEnableScheduler();
                }
            }
            @Override
            public void negativeResponse(Context context, Object[] objects) {}
        });
        String msg="";
        if (mGp.settingScheduleSyncEnabled) msg=mContext.getString(R.string.msgs_schedule_list_edit_confirm_scheduler_to_disabled);
        else msg=mContext.getString(R.string.msgs_schedule_list_edit_confirm_scheduler_to_enabled);
        mCommonDlg.showCommonDialog(true,"W",msg,"",ntfy);
    }

    // phase29: the former toggleScheduleEnabled confirm-body — runs after
    // the POST_NOTIFICATIONS leg resolved either way.
    private void proceedEnableScheduler() {
        if (!mGp.settingScheduleSyncEnabled && Build.VERSION.SDK_INT >= 31 && !canScheduleExactAlarmsSafe()) {
            // phase28 (targetSdk 31): enabling the scheduler needs
            // "Alarms & reminders" special app access — show the
            // in-app rationale, then deep-link to the system screen
            // (ACTION_REQUEST_SCHEDULE_EXACT_ALARM). The grant has no
            // callback: onActivityResult re-checks and, once
            // granted, completes the enable here. Denial keeps the
            // scheduler armed inexact (setAndAllowWhileIdle fallback
            // in SyncReceiver.setTimer) — schedules still fire, just
            // not to-the-minute.
            showRequestExactAlarmPermission();
            return;
        }
        mGp.setScheduleEnabled(mContext, !mGp.settingScheduleSyncEnabled);
        invalidateOptionsMenu();
        setScheduleTabMessage();
        ScheduleUtil.sendTimerRequest(mContext, SCHEDULER_INTENT_SET_TIMER);
        ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
    }

    // phase28: result code for the Alarms-and-reminders settings deep-link —
    // the system grants no callback for SCHEDULE_EXACT_ALARM, so the flow
    // re-checks canScheduleExactAlarms() in onActivityResult.
    private final int REQUEST_SCHEDULE_EXACT_ALARM_SETTINGS = 3;

    private boolean canScheduleExactAlarmsSafe() {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        } catch(Exception e) {
            return false;
        }
    }

    private void showRequestExactAlarmPermission() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:"+getPackageName()));
                    startActivityForResult(intent, REQUEST_SCHEDULE_EXACT_ALARM_SETTINGS);
                } catch (ActivityNotFoundException e) {
                    // ROMs without the per-app screen — fall back to the
                    // app-details screen (same recovery shape as the
                    // phase27 All-Files-Access flow).
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:"+getPackageName()));
                        startActivityForResult(intent, REQUEST_SCHEDULE_EXACT_ALARM_SETTINGS);
                    } catch (ActivityNotFoundException e2) {
                        mUtil.addLogMsg("W", mContext.getString(R.string.msgs_schedule_exact_alarm_settings_not_available));
                    }
                }
            }
            @Override
            public void negativeResponse(Context c, Object[] o) {
                // User declined the deep-link — enable anyway: the scheduler
                // runs on the inexact fallback (setAndAllowWhileIdle), with
                // schedules delivered up to ~1h late, and SyncReceiver's
                // expedited/notification fallbacks covering the FGS-start
                // refusal on that leg.
                mUtil.addLogMsg("I", mContext.getString(R.string.msgs_schedule_exact_alarm_declined_inexact_mode));
                enableSchedulerAfterExactAlarmCheck();
            }
        });
        mUtil.showCommonDialog(false, "W",
                mContext.getString(R.string.msgs_schedule_exact_alarm_title),
                mContext.getString(R.string.msgs_schedule_exact_alarm_request_msg), ntfy);
    }

    private void enableSchedulerAfterExactAlarmCheck() {
        mGp.setScheduleEnabled(mContext, true);
        invalidateOptionsMenu();
        setScheduleTabMessage();
        ScheduleUtil.sendTimerRequest(mContext, SCHEDULER_INTENT_SET_TIMER);
        ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
    }

    // phase29 (targetSdk 33): POST_NOTIFICATIONS runtime-request helpers.
    // Denied permission is survivable BY DESIGN: every notify() call
    // becomes a silent no-op at the platform level (NotificationManager
    // drops posts for a denied app on 33+; notify() does not throw),
    // syncs + schedules run exactly as before — the sync service posts
    // its ongoing-notification only for the UI drawer anyway, and
    // showNoticeMsg/showMissedScheduleNotification are advisory. The
    // request is folded into (a) the cold-start permission flow —
    // phase29-review: ONCE, via a persisted marker; an unmarked ask
    // would repeat at EVERY process start (mStartStatus is per-process)
    // — and (b) the schedule-enable path, which keeps re-asking on
    // every explicit schedule enable (an intentional act, the right
    // moment to remind). Second chances: OS per-app settings, or the
    // next schedule enable.
    private final int REQUEST_PERMISSIONS_POST_NOTIFICATIONS = 4;

    // phase29: cold-start ask-once marker (plain literal key, the
    // FORCE_USB_UUID_LIST_KEY precedent — never user-visible).
    static final String NOTIFICATION_PERMISSION_ASKED_ONCE_KEY =
            "post_notifications_runtime_request_shown_once";

    private boolean isNotificationPermissionGranted() {
        // targetApi<33 constant read guarded per era rules: the constant
        // is resolved against compileSdk 34 but the PERMISSION_DENIED
        // fallthrough below 33 keeps the pre-33 behaviour (granted).
        if (Build.VERSION.SDK_INT < 33) return true;
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void showRequestNotificationPermission(final NotifyEvent p_after) {
        // In-app rationale first (the app-level "why"), then the system
        // dialog. Whatever the outcome, the caller flow CONTINUES:
        // denial must never block a sync/schedule (survivability).
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            private void continueAfterRequest() {
                if (p_after != null) p_after.notifyToListener(isNotificationPermissionGranted(), null);
                else if (!isNotificationPermissionGranted()) {
                    mUtil.addLogMsg("I",
                            mContext.getString(R.string.msgs_main_notification_permission_declined_silent_mode));
                }
            }

            @Override
            public void positiveResponse(Context c, Object[] o) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_PERMISSIONS_POST_NOTIFICATIONS);
                mNtfyPostNotificationsPermission = p_after;
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                // User dismissed the rationale — do not spring the system
                // dialog; continue silently (second chance comes from the
                // OS per-app settings or the next schedule-enable).
                continueAfterRequest();
            }
        });
        mUtil.showCommonDialog(false, "W",
                mContext.getString(R.string.msgs_main_notification_permission_title),
                mContext.getString(R.string.msgs_main_notification_permission_request_msg), ntfy);
    }

    private NotifyEvent mNtfyPostNotificationsPermission = null;

    private void maybeRequestNotificationPermission(final NotifyEvent p_after) {
        if (Build.VERSION.SDK_INT >= 33 && !isNotificationPermissionGranted()) {
            showRequestNotificationPermission(p_after);
        } else {
            if (p_after != null) p_after.notifyToListener(true, null);
        }
    }

    // phase30 (item 1): addShortcut() deleted — every statement in the
    // body had been commented out since the API-26 ShortcutManager
    // rewrite; the menu item was unconditionally setVisible(false).

    private void houseKeepThreadOpenDialog() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        setUiDisabled();
        mGp.ui.progressSpinView.setVisibility(LinearLayout.VISIBLE);
//        mGp.ui.progressSpinView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
        mGp.ui.progressSpinView.bringToFront();
        mGp.ui.progressSpinSyncprof.setVisibility(TextView.GONE);
        mGp.ui.progressSpinMsg.setText(getString(R.string.msgs_progress_spin_dlg_housekeep_running));
        mGp.ui.progressSpinCancel.setText(getString(R.string.msgs_progress_spin_dlg_housekeep_cancel));
        mGp.ui.progressSpinCancel.setEnabled(true);
        // CANCELボタンの指定
        mGp.ui.progressSpinCancelListener = new OnClickListener() {
            public void onClick(View v) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        mTcHousekeep.setDisabled();
//                        mGp.ui.progressSpinCancel.setText(getString(R.string.msgs_progress_dlg_canceling));
                        mGp.ui.progressSpinCancel.setEnabled(false);
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                mUtil.showCommonDialog(true, "W",
                        getString(R.string.msgs_progress_spin_dlg_housekeep_cancel_confirm),
                        "", ntfy);
            }
        };
        mGp.ui.progressSpinCancel.setOnClickListener(mGp.ui.progressSpinCancelListener);

        LogUtil.flushLog(mContext, mGp);
    }

    private void houseKeepThreadCloseDialog() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " ended");
        LogUtil.flushLog(mContext, mGp);

        mGp.ui.progressBarCancelListener = null;
        mGp.ui.progressBarImmedListener = null;
        mGp.ui.progressSpinCancelListener = null;
        mGp.ui.progressBarCancel.setOnClickListener(null);
        mGp.ui.progressSpinCancel.setOnClickListener(null);
        mGp.ui.progressBarImmed.setOnClickListener(null);

        mGp.ui.progressSpinView.setVisibility(LinearLayout.GONE);

        setUiEnabled();
    }

    private int mResultLogDeleteCount = 0;

    private void houseKeepResultLog() {
        final ArrayList<String> del_list = new ArrayList<String>();
        mResultLogDeleteCount = 0;
        // phase27-review: the maintenance sweep must follow the EFFECTIVE
        // management directory (settings_mgt_dir), which moved to
        // app-scoped storage by default at phase27 — the hardcoded legacy
        // path swept a dir the app no longer writes, leaving newly-written
        // result logs permanently unswept (and the user prompted to delete
        // legacy leftovers that no longer correspond to any history row).
        File rlf = new File(mGp.settingMgtFileDir + "/result_log");
        File[] fl = rlf.listFiles();
//		Log.v("","list="+fl);
        if (fl != null && fl.length > 0) {
            String del_msg = "", sep = "";
            for (final File ll : fl) {
                boolean found = false;
                if (mGp.syncHistoryList.size() > 0) {
                    for (SyncHistoryItem shi : mGp.syncHistoryList) {
//						Log.v("","check list="+shi.sync_result_file_path);
//						Log.v("","check file="+ll.getPath());
                        if (shi.sync_result_file_path.equals(ll.getPath())) {
                            found = true;
                            break;
                        }
                    }
                }
                if (!found) {
                    del_list.add(ll.getPath());
                    del_msg += sep + ll.getPath();
                }
            }
            if (del_list.size() > 0) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        for (String del_fp : del_list) {
                            if (!deleteResultLogFile(del_fp)) {
                                break;
                            }
//							Log.v("","del="+ll.getPath());
                        }
                        mUtil.addLogMsg("I",
                                String.format(mContext.getString(R.string.msgs_maintenance_result_log_list_del_count), mResultLogDeleteCount));
                        synchronized (mTcHousekeep) {
                            mTcHousekeep.notify();
                        }
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        mUtil.addLogMsg("I",
                                String.format(mContext.getString(R.string.msgs_maintenance_result_log_list_del_count), mResultLogDeleteCount));
                        synchronized (mTcHousekeep) {
                            mTcHousekeep.notify();
                        }
                    }
                });
                mUtil.showCommonDialog(true, "W",
                        mContext.getString(R.string.msgs_maintenance_result_log_list_del_title), del_msg, ntfy);
                synchronized (mTcHousekeep) {
                    try {
                        mTcHousekeep.wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private boolean deleteResultLogFile(String fp) {
        boolean result = false;
        File lf = new File(fp);
        if (lf.isDirectory()) {
            File[] fl = lf.listFiles();
            for (File item : fl) {
                if (item.isDirectory()) {
                    if (!deleteResultLogFile(item.getPath())) {
                        mUtil.addLogMsg("I", "Delete failed, path=" + item.getPath());
                        return false;
                    }
                } else {
                    result = item.delete();
                    if (result) {
                        mResultLogDeleteCount++;
                        String msg = String.format(mContext.getString(R.string.msgs_maintenance_result_log_list_del_file), item.getPath());
                        mUtil.addLogMsg("I", msg);
                    } else {
                        mUtil.addLogMsg("I", "Delete file failed, path=" + item.getPath());
                    }
                }
            }
            result = lf.delete();
            if (result) {
                mResultLogDeleteCount++;
                String msg = String.format(mContext.getString(R.string.msgs_maintenance_result_log_list_del_file), lf.getPath());
                mUtil.addLogMsg("I", msg);
            } else {
                mUtil.addLogMsg("I", "Delete directory failed, path=" + lf.getPath());
            }
        } else {
            result = lf.delete();
            if (result) {
                mResultLogDeleteCount++;
                String msg = String.format(mContext.getString(R.string.msgs_maintenance_result_log_list_del_file), lf.getPath());
                mUtil.addLogMsg("I", msg);
            } else {
                mUtil.addLogMsg("I", "Delete file failed, path=" + lf.getPath());
            }
        }
        return result;
    }

    private void houseKeepLocalFileLastModList() {
        ArrayList<FileLastModifiedTimeEntry> mCurrLastModifiedList = new ArrayList<FileLastModifiedTimeEntry>();
        ArrayList<FileLastModifiedTimeEntry> mNewLastModifiedList = new ArrayList<FileLastModifiedTimeEntry>();
        ArrayList<FileLastModifiedTimeEntry> del_list = new ArrayList<FileLastModifiedTimeEntry>();
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                String en = (String) o[0];
                mUtil.addLogMsg("W", "Duplicate local file last modified entry was ignored, name=" + en);
            }
        });
        FileLastModifiedTime.loadLastModifiedList(mGp.settingMgtFileDir, mCurrLastModifiedList, mNewLastModifiedList, ntfy);
        if (mCurrLastModifiedList.size() > 0) {
            for (FileLastModifiedTimeEntry li : mCurrLastModifiedList) {
                if (!mTcHousekeep.isEnabled()) break;
                if (li.getFilePath().startsWith(mGp.internalRootDirectory)) {
                    File lf = new File(li.getFilePath());
                    if (!lf.exists()) {
                        del_list.add(li);
                        mUtil.addDebugMsg(1, "I", "Entery was deleted, fp=" + li.getFilePath());
                    }
                }
            }
            for (FileLastModifiedTimeEntry li : del_list) {
                if (!mTcHousekeep.isEnabled()) break;
                mCurrLastModifiedList.remove(li);
            }
        }
        if (mTcHousekeep.isEnabled()) {
            mUtil.addLogMsg("I",
                    String.format(mContext.getString(R.string.msgs_maintenance_last_mod_list_del_count), del_list.size()));
            if (del_list.size() > 0)
                FileLastModifiedTime.saveLastModifiedList(mGp.settingMgtFileDir, mCurrLastModifiedList, mNewLastModifiedList);
        }
    }

    private ThreadCtrl mTcHousekeep = null;

    private void houseKeepManagementFile() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                mTcHousekeep = new ThreadCtrl();
                Thread th2 = new Thread() {
                    @Override
                    public void run() {
                        mUtil.addLogMsg("I", mContext.getString(R.string.msgs_maintenance_last_mod_list_start_msg));
                        if (!mGp.syncThreadActive) {
                            mGp.syncThreadEnabled = false;
                            mUiHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    houseKeepThreadOpenDialog();
                                }
                            });

                            houseKeepResultLog();

                            houseKeepLocalFileLastModList();

                            String msg_txt = "";
                            if (mTcHousekeep.isEnabled()) {
                                msg_txt = mContext.getString(R.string.msgs_maintenance_last_mod_list_end_msg);
                            } else
                                msg_txt = mContext.getString(R.string.msgs_maintenance_last_mod_list_cancel_msg);
                            mUtil.addLogMsg("I", msg_txt);
                            mUtil.showCommonDialog(false, "W", msg_txt, "", null);
                            mGp.ui.uiHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    houseKeepThreadCloseDialog();
                                    mGp.syncThreadEnabled = true;
                                }
                            });

                        } else {
                            mUtil.addLogMsg("I", mContext.getString(R.string.msgs_maintenance_last_mod_list_can_not_start_msg));
                            mUtil.showCommonDialog(false, "W",
                                    mContext.getString(R.string.msgs_maintenance_last_mod_list_can_not_start_msg), "", null);
                        }
                    }
                };
                th2.setPriority(Thread.MAX_PRIORITY);
                th2.start();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        if (!mGp.syncThreadActive) {
            mUtil.showCommonDialog(true, "W",
                    mContext.getString(R.string.msgs_maintenance_last_mod_list_confirm_start_msg), "", ntfy);
        } else {
            mUtil.addLogMsg("I", mContext.getString(R.string.msgs_maintenance_last_mod_list_can_not_start_msg));
            mUtil.showCommonDialog(false, "W",
                    mContext.getString(R.string.msgs_maintenance_last_mod_list_can_not_start_msg), "", null);
        }
    }

    private void setContextButtonNormalMode() {
        mActionBar.setIcon(R.drawable.smbsync);
        mActionBar.setHomeButtonEnabled(false);
        mActionBar.setTitle(R.string.app_name);

        mGp.ui.syncTaskAdapter.setShowCheckBox(false);
        mGp.ui.syncTaskAdapter.setAllItemChecked(false);
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
        setSyncTaskContextButtonNormalMode();

        mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
        mGp.ui.syncHistoryAdapter.setAllItemChecked(false);
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
        exitHistoryCab();
    }

    private void processHomeButtonPress() {
        if (mCurrentTab.equals(mTabNameTask)) {
            if (mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                mGp.ui.syncTaskAdapter.setShowCheckBox(false);
                mGp.ui.syncTaskAdapter.notifyDataSetChanged();

                setSyncTaskContextButtonNormalMode();
            }
        } else if (mCurrentTab.equals(mTabNameHistory)) {
            if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) {
                mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
                mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                setHistoryItemUnselectAll();

                exitHistoryCab();
            }
        }
    }

    private void invokeLogManagement() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                mGp.setSettingOptionLogEnabled(mContext, (boolean) o[0]);
                reloadSettingParms();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        LogUtil.flushLog(mContext, mGp);
        LogFileListDialogFragment lfm =
                LogFileListDialogFragment.newInstance(mGp.settingScreenTheme, false, getString(R.string.msgs_log_management_title),
                        getString(R.string.msgs_log_management_send_log_file_warning),
                        getString(R.string.msgs_log_management_enable_log_file_warning),
                        "SMBSync2 log file");
        lfm.showDialog(getSupportFragmentManager(), lfm, mGp, ntfy);
    }

    private void importSyncTaskAndParms() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                publishTasksTab();
                reloadSettingParms();
                ScheduleUtil.sendTimerRequest(mContext, SCHEDULER_INTENT_SET_TIMER);
                ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
                setSyncTaskContextButtonNormalMode();
                mGp.ui.syncTaskAdapter.setShowCheckBox(false);

                ArrayList<ScheduleItem>sl=ScheduleUtil.loadScheduleData(mActivity, mGp);
                mGp.syncScheduleList.clear();
                mGp.syncScheduleList.addAll(sl);

                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                setScheduleTabMessage();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        mTaskUtil.importSyncTaskListDlg(ntfy);
    }

    public boolean onKeyDown(int keyCode, KeyEvent event) {
        mUtil.addDebugMsg(2, "i", "main onKeyDown enterd, kc=" + keyCode);
        switch (keyCode) {
            case KeyEvent.KEYCODE_BACK:
                // phase31: while the promoted full-screen editor is open it
                // owns the back key (nosave-confirm flow, dialog-era parity
                // — the old Dialog window intercepted KEYCODE_BACK itself).
                if (isSyncTaskEditorOpen()) {
                    mSyncTaskEditor.onBackPressedByHost();
                    return true;
                }
                if (isUiEnabled()) {
                    terminateApplication();
                } else {
                    Intent in = new Intent();
                    in.setAction(Intent.ACTION_MAIN);
                    in.addCategory(Intent.CATEGORY_HOME);
                    startActivity(in);
                }
                return true;
            // break;
            default:
                return super.onKeyDown(keyCode, event);
            // break;
        }
    }

    private void checkStorageStatus() {
        if (mGp.externalStorageAccessIsPermitted) {
            if (!mGp.externalStorageIsMounted) {
                mUtil.addLogMsg("W", getString(R.string.msgs_smbsync_main_no_external_storage));
                mUtil.showCommonDialog(false, "W",
                        getString(R.string.msgs_smbsync_main_no_external_storage), "", null);
            }
        }
    }

    private void aboutSMBSync() {
        final Dialog dialog = new Dialog(mActivity, mGp.applicationTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        // phase30 (item 6): single scrollable page — the nested
        // CustomTabLayout + CustomViewPager (three one-WebView pages,
        // swiping disabled) collapsed into ONE WebView concatenating the
        // three help documents with in-document section headings. (A
        // first cut stacked three wrap_content WebViews inside an outer
        // ScrollView — on-device walkthrough showed the inner WebViews
        // trapped the gestures, leaving lower rows unreachable; one
        // scroll owner — the WebView, like the original pager pages —
        // is the fix.)
        dialog.setContentView(R.layout.about_dialog);

        final LinearLayout title_view = (LinearLayout) dialog.findViewById(R.id.about_dialog_title_view);
        final TextView title = (TextView) dialog.findViewById(R.id.about_dialog_title);
        title_view.setBackgroundColor(mGp.themeColorList.title_background_color);
        title.setTextColor(mGp.themeColorList.title_text_color);
        title.setText(getString(R.string.msgs_dlg_title_about) + " (Ver " + SystemInfo.getApplVersionName(mContext) + ")");

        int zf=(int)((float)100* GlobalParameters.getFontScaleFactorValue(mActivity));

        final WebView doc_view = (WebView) dialog.findViewById(R.id.about_dialog_doc_view);
        doc_view.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        setWebViewListener(doc_view, zf);

        // phase30 (item 6): the About tab titles become <h2> section
        // headings between the concatenated documents.
        loadHelpFileCombined(doc_view, new String[]{
                getString(R.string.msgs_about_dlg_func_btn), getString(R.string.msgs_dlg_title_about_func_desc),
                getString(R.string.msgs_about_dlg_privacy_btn), getString(R.string.msgs_dlg_title_about_privacy_desc),
                getString(R.string.msgs_about_dlg_change_btn), getString(R.string.msgs_dlg_title_about_change_desc),
                getString(R.string.msgs_about_dlg_oss_btn), getString(R.string.msgs_dlg_title_about_oss_desc),
        });

        CommonDialog.setDlgBoxSizeLimit(dialog, true);

        // phase30 (item 1): the overflow-menu refugees, relocated from
        // menu_top into this dialog. Everything they need lives on
        // ActivityMain (themed dialogs, mGp adapters, service state),
        // which is exactly why they left the menu but stay here rather
        // than transplanting into the framework PreferenceActivity
        // (that host is phase32's rework). Select-storage keeps its
        // debug-only visibility (hidden on 30+ since phase27).
        Button btn_battery_opt = (Button) dialog.findViewById(R.id.about_dialog_btn_battery_optimization);        btn_battery_opt.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                showBatteryOptimization();
            }
        });
        Button btn_sysinfo = (Button) dialog.findViewById(R.id.about_dialog_btn_system_info);
        btn_sysinfo.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                showSystemInfo();
            }
        });
        Button btn_db_maint = (Button) dialog.findViewById(R.id.about_dialog_btn_db_maintenance);
        btn_db_maint.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                houseKeepManagementFile();
            }
        });
        Button btn_usb_uuid = (Button) dialog.findViewById(R.id.about_dialog_btn_usb_uuid_list);
        if (mGp.settingEnableUsbUuidList && Build.VERSION.SDK_INT >= 26) {
            btn_usb_uuid.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    EditUsbUuidList eu = new EditUsbUuidList(mActivity, mUtil);
                }
            });
        } else {
            btn_usb_uuid.setVisibility(Button.GONE);
        }
        Button btn_select_storage = (Button) dialog.findViewById(R.id.about_dialog_btn_select_storage);
        if (mGp.debuggable && Build.VERSION.SDK_INT < 30) {
            btn_select_storage.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    reselectSdcard("", "");
                }
            });
        } else {
            btn_select_storage.setVisibility(Button.GONE);
        }

        // phase35 Compose floor: debug-only demo entry. The button is the
        // phase's gate decision (mGp.debuggable — the same runtime
        // debuggable() gate select-storage uses; release users never see
        // the row). Hosting delegates to the Kotlin host seam
        // (ComposeFloorDemoHost.show — @Composable setContent from Java is
        // not ergonomic), proving toolchain + bridging on-device before
        // phase38's real screens. The demo component itself is
        // com.sentaroh.android.SMBSync2.compose.Smbsync2ComposeTheme.kt
        // (screen: composeFloorDemoScreen).
        Button btn_compose_demo = (Button) dialog.findViewById(R.id.about_dialog_btn_compose_demo);
        if (mGp.debuggable) {
            btn_compose_demo.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    showComposeFloorDemo();
                }
            });
        } else {
            btn_compose_demo.setVisibility(Button.GONE);
        }

        // phase30 (item 6): no in-dialog Close button anymore — the
        // dialog fills the screen, back/outside-touch dismisses.
        dialog.setOnCancelListener(new Dialog.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface arg0) {
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    // phase35: the Compose-floor demo host — a themed full-screen Dialog
    // whose ONLY content is a ComposeView running the demo screen inside
    // the phase35 theme bridge. Delegates to the Kotlin host helper
    // (ComposeFloorDemoHost — @Composable setContent from Java is not
    // ergonomic; the codebase has Kotlin since phase13). Theme inputs come
    // from the loaded GlobalParameters (same source the XML setTheme flow
    // reads), so all 4 theme states exercise the identical mapping
    // decisions. Debug-only caller (aboutSMBSync's mGp.debuggable-gated
    // row); phase38 decides the component's fate.
    private void showComposeFloorDemo() {
        com.sentaroh.android.SMBSync2.compose.ComposeFloorDemoHost.show(
                mActivity, mGp.applicationTheme,
                mGp.settingScreenTheme, mGp.settingUseDynamicColor);
    }

    // phase30 (item 6): one WebView, several documents. Args come in
    // (section_title, asset_path) pairs; each document is wrapped in an
    // <h2> heading carrying the old tab title. Single loadData call so
    // the WebView owns ALL scrolling (see the about_dialog.xml note).
    private void loadHelpFileCombined(final WebView web_view, final String[] titled_docs) {
        final Handler hndl=new Handler();
        Thread th1=new Thread(){
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i + 1 < titled_docs.length; i += 2) {
                    String section_title = titled_docs[i];
                    String html_doc = CommonUtilities.convertMakdownToHtml(mContext, titled_docs[i + 1]);
                    if (sb.length() > 0) sb.append("<hr/>");
                    sb.append("<h2>").append(section_title).append("</h2>").append(html_doc);
                }
                final String b64=Base64.encodeToString(sb.toString().getBytes(), Base64.DEFAULT);
                hndl.post(new Runnable(){
                    @Override
                    public void run() {
                        web_view.loadData(b64, null, "base64");
                    }
                });
            }
        };
        th1.start();
    }

    private void setWebViewListener(WebView wv, int zf) {
        wv.getSettings().setTextZoom(zf);
        wv.getSettings().setBuiltInZoomControls(true);
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading (WebView view, String url) {
                return false;
            }
        });
        wv.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event){
                if(event.getAction() == KeyEvent.ACTION_DOWN){
                    WebView webView = (WebView) v;
                    switch(keyCode){
                        case KeyEvent.KEYCODE_BACK:
                            if(webView.canGoBack()){
                                webView.goBack();
                                return true;
                            }
                            break;
                    }
                }
                return false;
            }
        });

    }

    private void terminateApplication() {
        if (mMainTabLayout.getSelectedTabName().equals(mTabNameTask)) {//
            if (mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                mGp.ui.syncTaskAdapter.setShowCheckBox(false);
                mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                setSyncTaskContextButtonNormalMode();
                return;
            }
        } else if (mMainTabLayout.getSelectedTabName().equals(mTabNameSchedule)) {
            if (mGp.ui.syncScheduleAdapter.isSelectMode()) {
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                setScheduleContextButtonNormalMode();
                return;
            }
        } else if (mMainTabLayout.getSelectedTabName().equals(mTabNameHistory)) {
            if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) {
                mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
                mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                setHistoryItemUnselectAll();
                exitHistoryCab();
                return;
            }
        }
//		mUtil.addLogMsg("I",mContext.getString(R.string.msgs_smbsync_main_end));
        isTaskTermination = true; // exit cleanly
        finish();
    }

    private void reloadSettingParms() {

        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");

        String p_dir = mGp.settingMgtFileDir;
        String p_theme = mGp.settingScreenTheme;
        boolean p_dyn = mGp.settingUseDynamicColor;
        boolean p_log_option = mGp.settingLogOption;

        mGp.loadSettingsParms(mContext);
        mGp.setLogParms(mContext, mGp);
        if ((p_log_option && !mGp.settingLogOption) || (!p_log_option && mGp.settingLogOption))
            mUtil.resetLogReceiver();

        if (!mGp.settingMgtFileDir.equals(p_dir) && mGp.settingLogOption) {// option was changed
            LogUtil.closeLog(mContext, mGp);
        }

        mGp.refreshMediaDir(mContext);

        if (!p_theme.equals(mGp.settingScreenTheme) || p_dyn != mGp.settingUseDynamicColor || checkThemeLanguageChanged()) {
            NotifyEvent ntfy=new NotifyEvent(mContext);
            ntfy.setListener(new NotifyEventListener() {
                @Override
                public void positiveResponse(Context context, Object[] objects) {
                    mUtil.flushLog();
                    mGp.activityRestartRequired=true;
                    mGp.settingExitClean=false;
                    finish();
//                    mUiHandler.postDelayed(new Runnable(){
//                        @Override
//                        public void run() {
//                            Intent intent = new Intent(mContext, ActivityMain.class);
//                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
//                            startActivity(intent);
//                        }
//                    }, 500);
                }
                @Override
                public void negativeResponse(Context context, Object[] objects) {}
            });
            mUtil.showCommonDialog(true, "W",
                    mUtil.getStringWithLocale(mActivity, mGp.settingScreenThemeLanguage, R.string.msgs_smbsync_ui_settings_language_changed_restart), "",
                    mUtil.getStringWithLocale(mActivity, mGp.settingScreenThemeLanguage, R.string.msgs_smbsync_ui_settings_language_changed_restart_immediate),
                    mUtil.getStringWithLocale(mActivity, mGp.settingScreenThemeLanguage, R.string.msgs_smbsync_ui_settings_language_changed_restart_later),
                    ntfy);
        }

        mGp.setDisplayFontScale(mActivity);
        reloadScreen(false);

        if (mGp.settingFixDeviceOrientationToPortrait)
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        else setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        checkJcifsOptionChanged();
    }

    private void listSettingsOption() {
        mUtil.addDebugMsg(1, "I", "Option: " +
                "debugLevel=" + mGp.settingDebugLevel +
                ", settingErrorOption=" + mGp.settingErrorOption +

                ", settingWifiLockRequired=" + mGp.settingWifiLockRequired +
                ", settingNoCompressFileType=" + mGp.settingNoCompressFileType +
                ", settingNotificationMessageWhenSyncEnded="+mGp.settingNotificationMessageWhenSyncEnded +
                ", settingVibrateWhenSyncEnded=" + mGp.settingVibrateWhenSyncEnded +
                ", settingRingtoneWhenSyncEnded=" + mGp.settingRingtoneWhenSyncEnded +
                ", settingNotificationVolume="+mGp.settingNotificationVolume +
                ", settingPreventSyncStartDelay="+mGp.settingPreventSyncStartDelay +
                ", Force Screen on at start of the sync="+mGp.settingScreenOnIfScreenOnAtStartOfSync +
                ", settingGrantCoarseLocationRequired="+mGp.settingGrantLocationRequired +

                ", settingSupressAppSpecifiDirWarning=" + mGp.settingSupressAppSpecifiDirWarning +
                ", settingFixDeviceOrientationToPortrait=" + mGp.settingFixDeviceOrientationToPortrait +
                ", settingForceDeviceTabletViewInLandscape=" + mGp.settingForceDeviceTabletViewInLandscape +
                ", settingScreenThemeLanguage=" + mGp.settingScreenThemeLanguage + " (value=" + mGp.settingScreenThemeLanguageValue + ")" +
                ", settingExportedProfileEncryptRequired=" + mGp.settingExportedProfileEncryptRequired +
                ", settingScreenTheme=" + mGp.applicationTheme+//.settingScreenTheme +
                ", settingUseDynamicColor=" + mGp.settingUseDynamicColor +

                ", settingLogOption=" + mGp.settingLogOption +
                ", settingMgtFileDir=" + mGp.settingMgtFileDir +
                ", settingLogMsgFilename=" + mGp.settingLogMsgFilename +
                ", settiingLogGeneration=" + mGp.settingLogMaxFileCount +

                ", settingExitClean=" + mGp.settingExitClean +
                "");
    }

    private void invokeLogFileBrowser() {
        mUtil.addDebugMsg(1, "I", "Invoke log file browser.");
        LogUtil.flushLog(mContext, mGp);
        if (mGp.settingLogOption) {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setFlags(FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                if (Build.VERSION.SDK_INT>=24) {
                    Uri uri= FileProvider.getUriForFile(mContext, BuildConfig.APPLICATION_ID + ".provider", new File(LogUtil.getLogFilePath(mGp)));
                    intent.setDataAndType(uri, "text/plain");
                } else {
                    intent.setDataAndType(Uri.parse("file://"+LogUtil.getLogFilePath(mGp)), "text/plain");
                }
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                mUtil.showCommonDialog(false, "E",
                        mContext.getString(R.string.msgs_log_file_browse_app_can_not_found), e.getMessage(), null);
            }
        }
    }

    private void invokeSettingsActivity() {
        mUtil.addDebugMsg(1, "I", "Invoke Settings.");
        Intent intent = null;
        intent = new Intent(mContext, ActivitySettings.class);
        startActivityForResult(intent, 0);
    }

    private boolean mIsStorageSelectorActivityNotFound = false;

    public void invokeSdcardSelector(final NotifyEvent p_ntfy) {
        mSafSelectActivityNotify = p_ntfy;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                startSdcardSelectorActivity();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        // phase27: the API-24..28 storage-volume shortcut bypassed the
        // explainer dialog; at 29 the explainer is ALWAYS shown because
        // the SAF picker itself (OpenDocumentTree) changed appearance in
        // Q, and at 30+ this is the only path (24-28 keeps direct launch).
        if (Build.VERSION.SDK_INT>=24 && Build.VERSION.SDK_INT<=28) {
            ntfy.notifyToListener(true, null);
        } else {
            mTaskUtil.showSelectSdcardMsg(ntfy);
        }

    }

    public void invokeUsbSelector(final NotifyEvent p_ntfy) {
        mSafSelectActivityNotify = p_ntfy;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                startUsbSelectorActivity();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        // phase27: same era-guard as invokeSdcardSelector — direct
        // storage-volume launch only on API 24-28.
        if (Build.VERSION.SDK_INT>=24 && Build.VERSION.SDK_INT<=28) {
            ntfy.notifyToListener(true, null);
        } else {
            mTaskUtil.showSelectUsbMsg(ntfy);
        }
    }

    private final int REQUEST_PERMISSIONS_WRITE_EXTERNAL_STORAGE = 1;

    // phase27: result code for the All-Files-Access settings deep-link —
    // the system grants no callback for MANAGE_EXTERNAL_STORAGE, so the
    // flow re-checks isExternalStorageManager() in onActivityResult.
    private final int REQUEST_ALL_FILES_ACCESS_SETTINGS = 2;

    private NotifyEvent mNtfyExternalStoragePermission=null;
    private void checkRequiredPermissions(final NotifyEvent p_ntfy) {
        if (Build.VERSION.SDK_INT >= 30) {
            // targetSdk 30 (phase27): MANAGE_EXTERNAL_STORAGE is not a
            // runtime permission — the app deep-links the user into the
            // system All-Files-Access screen and re-checks on return.
            if (Environment.isExternalStorageManager()) {
                mGp.initStorageStatus(mContext);
                // phase27-review: same post-grant migration re-drive as
                // onActivityResult — covers a grant that happened
                // outside this activity's deep-link flow. reload...()
                // picks up the possibly-newly-migrated mgt dir.
                if (GlobalParameters.migrateLegacyManagementDirectory(mContext)
                        == GlobalParameters.MGT_DIR_MIGRATION_REPOINTED) {
                    // Order as in onActivityResult: settingMgtFileDir
                    // first, then the in-place list refill from the NEW
                    // dir.
                    reloadSettingParms();
                    reloadMigratedListsInPlace();
                } else {
                    reloadSettingParms();
                }
                p_ntfy.notifyToListener(true, null);
            } else {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        mNtfyExternalStoragePermission=p_ntfy;
                        try {
                            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:"+getPackageName()));
                            startActivityForResult(intent, REQUEST_ALL_FILES_ACCESS_SETTINGS);
                        } catch (ActivityNotFoundException e) {
                            // Some ROMs lack the per-app screen — fall
                            // back to the all-apps list.
                            try {
                                Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                                startActivityForResult(intent, REQUEST_ALL_FILES_ACCESS_SETTINGS);
                            } catch (ActivityNotFoundException e2) {
                                mUtil.addLogMsg("W", mContext.getString(R.string.msgs_main_permission_all_files_access_not_available));
                                p_ntfy.notifyToListener(false, null);
                            }
                        }
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        NotifyEvent ntfy_term = new NotifyEvent(mContext);
                        ntfy_term.setListener(new NotifyEventListener() {
                            @Override
                            public void positiveResponse(Context c, Object[] o) {
                                isTaskTermination = true;
                                finish();
                            }

                            @Override
                            public void negativeResponse(Context c, Object[] o) {}
                        });
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_permission_external_storage_title),
                                mContext.getString(R.string.msgs_main_permission_external_storage_denied_msg), ntfy_term);
                    }
                });
                mUtil.showCommonDialog(false, "W",
                        mContext.getString(R.string.msgs_main_permission_all_files_access_title),
                        mContext.getString(R.string.msgs_main_permission_all_files_access_request_msg), ntfy);
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            mUtil.addDebugMsg(1, "I", "Prermission WriteExternalStorage=" + checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) +
                    ", WakeLock=" + checkSelfPermission(Manifest.permission.WAKE_LOCK));
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        mNtfyExternalStoragePermission=p_ntfy;
                        requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_PERMISSIONS_WRITE_EXTERNAL_STORAGE);
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        NotifyEvent ntfy_term = new NotifyEvent(mContext);
                        ntfy_term.setListener(new NotifyEventListener() {
                            @Override
                            public void positiveResponse(Context c, Object[] o) {
                                isTaskTermination = true;
                                finish();
                            }

                            @Override
                            public void negativeResponse(Context c, Object[] o) {}
                        });
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_permission_external_storage_title),
                                mContext.getString(R.string.msgs_main_permission_external_storage_denied_msg), ntfy_term);
                    }
                });
                mUtil.showCommonDialog(false, "W",
                        mContext.getString(R.string.msgs_main_permission_external_storage_title),
                        mContext.getString(R.string.msgs_main_permission_external_storage_request_msg), ntfy);
            } else {
                p_ntfy.notifyToListener(true, null);
            }
        } else {
            p_ntfy.notifyToListener(true, null);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        mUtil.addDebugMsg(1, "I", "onRequestPermissionsResult="+requestCode);
        if (REQUEST_PERMISSIONS_WRITE_EXTERNAL_STORAGE == requestCode) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                mGp.initStorageStatus(mContext);
                mUiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (mNtfyExternalStoragePermission!=null) mNtfyExternalStoragePermission.notifyToListener(true, null);
                    }
                }, 500);
            } else {
                NotifyEvent ntfy_term = new NotifyEvent(mContext);
                ntfy_term.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        isTaskTermination = true;
                        finish();
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {}
                });
                mUtil.showCommonDialog(false, "W",
                        mContext.getString(R.string.msgs_main_permission_external_storage_title),
                        mContext.getString(R.string.msgs_main_permission_external_storage_denied_msg), ntfy_term);
            }
        } else if (REQUEST_PERMISSIONS_POST_NOTIFICATIONS == requestCode) {
            // phase29 (targetSdk 33): whatever the outcome, notify the
            // waiting flow and CONTINUE — denial is survivable (syncs
            // run, silently; the OS drops the posts, nothing throws).
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (!granted) {
                mUtil.addLogMsg("I",
                        mContext.getString(R.string.msgs_main_notification_permission_declined_silent_mode));
            }
            NotifyEvent ntfy = mNtfyPostNotificationsPermission;
            mNtfyPostNotificationsPermission = null;
            if (ntfy != null) ntfy.notifyToListener(granted, null);
        }
    }

    private void showLocationPermissionMessage(final String title_text, final String msg_text, String image_fn, final NotifyEvent p_ntfy) {
        final Dialog dialog=new Dialog(mActivity, mGp.applicationTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setContentView(R.layout.dialog_with_image_view_dlg);

        TextView dlg_title=(TextView)dialog.findViewById(R.id.dialog_with_image_view_dlg_title);
        TextView dlg_msg=(TextView)dialog.findViewById(R.id.dialog_with_image_view_dlg_msg);
        ImageView dlg_image=(ImageView)dialog.findViewById(R.id.dialog_with_image_view_dlg_image);

        Button dlg_ok=(Button)dialog.findViewById(R.id.dialog_with_image_view_dlg_btn_ok);
        Button dlg_cancel=(Button)dialog.findViewById(R.id.dialog_with_image_view_dlg_btn_cancel);

        dlg_title.setText(title_text);
        dlg_msg.setText(msg_text);

        try {
            InputStream is = mContext.getResources().getAssets().open(image_fn);
            Bitmap bm = BitmapFactory.decodeStream(is);
            dlg_image.setImageBitmap(bm);
        } catch (IOException e) {
            e.printStackTrace();
        }

//        dlg_ok.setText(mContext.getString(R.string.msgs_storage_permission_all_file_access_button_text));

        dlg_ok.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                p_ntfy.notifyToListener(true, null);
                dialog.dismiss();
            }
        });

        dlg_cancel.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View view) {
                p_ntfy.notifyToListener(false, null);
                dialog.dismiss();;
            }
        });

        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialogInterface) {
                dlg_cancel.performClick();
            }
        });

        dialog.show();
    }


    private NotifyEvent mSafSelectActivityNotify = null;

    // phase27-review: the management-dir migration can complete MID-SESSION
    // (post-grant re-drive below). Everything the app caches in memory was
    // loaded from the OLD (legacy) dir — pre-grant that dir is invisible,
    // so syncMessageList/syncHistoryList hold near-empty lists. When the
    // migration repoints the persisted dir in THIS call, refill both lists
    // IN PLACE (the adapters hold direct references to the ArrayList
    // objects — swapping the references would leave the adapters showing
    // the stale lists) from the newly-migrated dir. Without this, the
    // first onPause/onDestroy/sync-end save (saveMsgList/saveHistoryList
    // write straight to settingMgtFileDir) silently clobbers the
    // just-migrated .messages/history.txt with the stale pre-grant lists.
    // Tradeoff (accepted): the handful of transient session rows added
    // before the grant ("Application started") are dropped from the tab —
    // strictly better than clobbering years of pre-upgrade history, and
    // they were never persistable pre-grant anyway (saves to the then-
    // invisible legacy dir EACCES-fail). Ordering: onActivityResult runs
    // before the next onPause, so the refill always beats the first
    // post-repoint save.
    private void reloadMigratedListsInPlace() {
        ArrayList<SyncMessageItem> msg_list = CommonUtilities.loadMsgList(mGp);
        synchronized (mGp.syncMessageList) {
            mGp.syncMessageList.clear();
            mGp.syncMessageList.addAll(msg_list);
        }
        if (mGp.ui.syncMessageListAdapter != null) mGp.ui.syncMessageListAdapter.notifyDataSetChanged();
        if (mGp.ui.messageListChangedCallback != null) mGp.ui.messageListChangedCallback.run();

        ArrayList<SyncHistoryItem> hist_list = mUtil.loadHistoryList();
        mGp.syncHistoryList.clear();
        mGp.syncHistoryList.addAll(hist_list);
        if (mGp.ui.syncHistoryAdapter != null) mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ALL_FILES_ACCESS_SETTINGS) {
            // phase27: returning from the All-Files-Access settings screen
            // — re-check the grant (no system callback exists).
            mUtil.addDebugMsg(1, "I", "Return from All Files Access settings.");
            if (Environment.isExternalStorageManager()) {
                mGp.initStorageStatus(mContext);
                // phase27-review: the management-dir migration may have
                // deferred itself pre-grant (legacy dir invisible) — the
                // first readable moment is HERE, immediately after the
                // user grants, without waiting for a process restart.
                // Idempotent: seals its done-marker once copied. The
                // subsequent reloadSettingParms picks up the (possibly
                // newly-migrated) persisted settings_mgt_dir.
                if (GlobalParameters.migrateLegacyManagementDirectory(mContext)
                        == GlobalParameters.MGT_DIR_MIGRATION_REPOINTED) {
                    // Order matters: reloadSettingParms() refreshes
                    // mGp.settingMgtFileDir to the repointed dir FIRST;
                    // the list refill then reads the migrated files from
                    // the NEW directory (the adapters hold direct
                    // references, so the refill is in place, and the
                    // adapter notify happens on the post-reloadScreen
                    // instances).
                    reloadSettingParms();
                    reloadMigratedListsInPlace();
                } else {
                    reloadSettingParms();
                }
                if (mNtfyExternalStoragePermission!=null) mNtfyExternalStoragePermission.notifyToListener(true, null);
            } else {
                NotifyEvent ntfy_term = new NotifyEvent(mContext);
                ntfy_term.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        isTaskTermination = true;
                        finish();
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {}
                });
                mUtil.showCommonDialog(false, "W",
                        mContext.getString(R.string.msgs_main_permission_external_storage_title),
                        mContext.getString(R.string.msgs_main_permission_external_storage_denied_msg), ntfy_term);
            }
        } else if (requestCode == REQUEST_SCHEDULE_EXACT_ALARM_SETTINGS) {
            // phase28 (targetSdk 31): returning from the Alarms-and-reminders
            // system screen — no grant callback exists, so re-check and
            // complete the pending scheduler enable. Denial is survivable
            // (inexact setAndAllowWhileIdle mode); the state message says so.
            mUtil.addDebugMsg(1, "I", "Return from Alarms and reminders settings.");
            if (!mGp.settingScheduleSyncEnabled) {
                if (canScheduleExactAlarmsSafe()) {
                    mUtil.addLogMsg("I", mContext.getString(R.string.msgs_schedule_exact_alarm_granted));
                } else {
                    mUtil.addLogMsg("W", mContext.getString(R.string.msgs_schedule_exact_alarm_denied_inexact_mode));
                }
                enableSchedulerAfterExactAlarmCheck();
            }
        } else if (requestCode == 0) {
            mUtil.addDebugMsg(1, "I", "Return from Settings.");
            reloadSettingParms();
            if (mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonSelectMode();
            else setSyncTaskContextButtonNormalMode();
        } else if (requestCode == (ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS + 1)) {
            mUtil.addDebugMsg(1, "I", "Return from Storage Picker. id=" + requestCode);
        } else if (requestCode == ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS) {
            mUtil.addDebugMsg(1, "I", "Return from Storage Picker. id=" + requestCode + ", result=" + resultCode);
            if (resultCode == Activity.RESULT_OK) {
                if (data==null || data.getDataString()==null) {
                    mUtil.showCommonDialog(false, "W", "SDCARD Grant write permission failed because null intent data was returned.", "", null);
                    mUtil.addLogMsg("E", "SDCARD Grant write permission failed because null intent data was returned.", "");
                    return;
                }
                mUtil.addDebugMsg(1, "I", "Intent=" + data.getData().toString());
//                if (SafManager.getUuidFromUri(data.getData().toString()).equals("0000-0000")) {
//                    reselectSdcard(mContext.getString(R.string.msgs_main_external_sdcard_select_uuid_invalid_msg));
//                } else
                if (!mGp.safMgr.isUsbUuid(SafManager.getUuidFromUri(data.getData().toString()))) {
                    if (!mGp.safMgr.isRootTreeUri(data.getData())) {
                        mUtil.addDebugMsg(1, "I", "Selected UUID="+ SafManager.getUuidFromUri(data.getData().toString()));
                        String em=mGp.safMgr.getLastErrorMessage();
                        if (em.length()>0) mUtil.addDebugMsg(1, "I", "SafMessage="+em);
                        reselectSdcard(mContext.getString(R.string.msgs_main_external_sdcard_select_retry_select_msg), data.getData().getPath());
                    } else {
                        mUtil.addDebugMsg(1, "I", "Selected UUID="+ SafManager.getUuidFromUri(data.getData().toString()));
                        String em=mGp.safMgr.getLastErrorMessage();
                        if (em.length()>0) mUtil.addDebugMsg(1, "I", "SafMessage="+em);
                        if (mGp.safMgr.isRootTreeUri(data.getData())) {
                            boolean rc=mGp.safMgr.addSdcardUuid(data.getData());
                            if (!rc) {
                                String saf_msg=mGp.safMgr.getLastErrorMessage();
                                mUtil.showCommonDialog(false, "W", "SDCARD UUID registration failed, please reselect SDCARD", saf_msg, null);
                                mUtil.addLogMsg("E", "SDCARD UUID registration failed, please reselect SDCARD\n", saf_msg);
                            }
                            mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                            if (mSafSelectActivityNotify != null)
                                mSafSelectActivityNotify.notifyToListener(true, new Object[]{data.getData()});
                        } else {
                            reselectSdcard(mContext.getString(R.string.msgs_main_external_sdcard_select_retry_select_msg), data.getData().getPath());
                        }
                    }
                } else {
                    reselectSdcard(mContext.getString(R.string.msgs_main_external_sdcard_select_retry_select_usb_selected_msg), data.getData().getPath());
                }
            } else {
                if (mGp.safMgr.getSdcardRootSafFile() == null && !mIsStorageSelectorActivityNotFound) {
                    SyncTaskItem pli = SyncTaskUtil.getExternalSdcardUsedSyncTask(mGp);
                    if (pli != null) {
                        String msg = String.format(mContext.getString(R.string.msgs_main_external_sdcard_select_required_cancel_msg),
                                pli.getSyncTaskName());
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                                msg,
                                null);
                    }
                }
            }
        } else if (requestCode == ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS) {
            mUtil.addDebugMsg(1, "I", "Return from Storage Picker. id=" + requestCode + ", result=" + resultCode);
            if (resultCode == Activity.RESULT_OK) {
                if (data==null || data.getDataString()==null) {
                    mUtil.showCommonDialog(false, "W", "USB Media Grant write permission failed because null intent data was returned.", "", null);
                    mUtil.addLogMsg("E", "USB Media Grant write permission failed because null intent data was returned.", "");
                    return;
                }
                mUtil.addDebugMsg(1, "I", "Intent=" + data.getData().toString());
                if (mGp.safMgr.isUsbUuid(SafManager.getUuidFromUri(data.getData().toString()))) {
                    if (!mGp.safMgr.isRootTreeUri(data.getData())) {
                        mUtil.addDebugMsg(1, "I", "Selected UUID="+ SafManager.getUuidFromUri(data.getData().toString()));
                        String em=mGp.safMgr.getLastErrorMessage();
                        if (em.length()>0) mUtil.addDebugMsg(1, "I", "SafMessage="+em);
                        reselectUsb(mContext.getString(R.string.msgs_main_external_usb_select_retry_select_msg), data.getData().getPath());
                    } else {
                        mUtil.addDebugMsg(1, "I", "Selected UUID="+ SafManager.getUuidFromUri(data.getData().toString()));
                        String em=mGp.safMgr.getLastErrorMessage();
                        if (em.length()>0) mUtil.addDebugMsg(1, "I", "SafMessage="+em);
                        if (mGp.safMgr.isRootTreeUri(data.getData())) {
                            String uuid=mGp.safMgr.getUuidFromUri(data.getData().toString());
                            File tf=new File("/storage/"+uuid);
                            if (!tf.exists()) {
                                String e_msg=String.format(mContext.getString(R.string.msgs_main_external_usb_select_path_not_available_msg), uuid);
                                mUtil.showCommonDialog(false, "W", e_msg, "", null);
                                mUtil.addLogMsg("E", e_msg);
                            } else {
                                boolean rc=mGp.safMgr.addUsbUuid(data.getData());
                                if (!rc) {
                                    String saf_msg=mGp.safMgr.getLastErrorMessage();
                                    mUtil.showCommonDialog(false, "W", "USB Media UUID registration failed, please reselect USB Media", saf_msg, null);
                                    mUtil.addLogMsg("E", "USB Media UUID registration failed, please reselect USB Media\n", saf_msg);
                                }
                                mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                                if (mSafSelectActivityNotify != null) mSafSelectActivityNotify.notifyToListener(true, new Object[]{data.getData()});
                            }
                        } else {
                            reselectUsb(mContext.getString(R.string.msgs_main_external_usb_select_retry_select_msg), data.getData().getPath());
                        }
                    }
                } else {
                    reselectUsb(mContext.getString(R.string.msgs_main_external_usb_select_retry_select_sdcard_selected_msg), data.getData().getPath());
                }
            } else {
                if (mGp.safMgr.getSdcardRootSafFile() == null && !mIsStorageSelectorActivityNotFound) {
                    SyncTaskItem pli = SyncTaskUtil.getExternalSdcardUsedSyncTask(mGp);
                    if (pli != null) {
                        String msg = String.format(mContext.getString(R.string.msgs_main_external_sdcard_select_required_cancel_msg),
                                pli.getSyncTaskName());
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                                msg,
                                null);
                    }
                }
            }
        }
    }

    private void startSdcardSelectorActivity() {
        try {
            mIsStorageSelectorActivityNotFound = false;
            if (Build.VERSION.SDK_INT>=24 && Build.VERSION.SDK_INT<=28) {
                StorageVolume sv=SyncTaskEditor.getSdcardStorageVolume(mContext, mUtil);
                if (sv==null) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    startActivityForResult(intent, ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS);
                } else {
                    if (sv.getUuid()!=null) {
                        File lf=new File("/storage/"+sv.getUuid());
                        if (lf.exists()) {
                            Intent intent = sv.createAccessIntent(null);
                            try {
                                startActivityForResult(intent, ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS);
                            } catch(ActivityNotFoundException e) {
                                Intent intent_x = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                                startActivityForResult(intent_x, ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS);
                            }
                        } else {
                            String emsg=String.format(
                                    mContext.getString(R.string.msgs_main_external_sdcard_select_required_mountpoint_does_not_exists),
                                    lf.getPath());
                            mUtil.addLogMsg("E", emsg);
                            mUtil.showCommonDialog(false, "E",
                                    mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                                    emsg,
                                    null);
                        }
                    }
                }
            } else {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(intent, ACTIVITY_REQUEST_CODE_SDCARD_STORAGE_ACCESS);
            }
        } catch (Exception e) {
            mIsStorageSelectorActivityNotFound = true;
            final StringWriter sw = new StringWriter();
            final PrintWriter pw = new PrintWriter(sw);
            e.printStackTrace(pw);
            pw.flush();
            pw.close();
            String emsg=mContext.getString(R.string.msgs_main_external_sdcard_select_activity_not_found_msg)+"\n"+e.getMessage();
            mUtil.addLogMsg("E", emsg+"\n"+sw.toString());
            mUtil.showCommonDialog(false, "E",
                    mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                    emsg,
                    null);
        }
    }

    private void startUsbSelectorActivity() {
        try {
            mIsStorageSelectorActivityNotFound = false;
            if (Build.VERSION.SDK_INT>=24 && Build.VERSION.SDK_INT<=28) {
                StorageVolume sv=SyncTaskEditor.getStorageVolume(mContext, mUtil, "USB");
                if (sv==null) {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    startActivityForResult(intent, ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS);
                } else {
                    try {
//                        String npe=null;
//                        npe.length();
                        Intent intent = sv.createAccessIntent(null);
                        startActivityForResult(intent, ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS);
                    } catch(Exception e) {//Retry for startActivity error
//                        e.printStackTrace();
                        mUtil.addDebugMsg(1,"W", "startActivity failed with createAccessIntent, retry legacy method initiated.");
                        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                        startActivityForResult(intent, ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS);
                    }
                }
            } else {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(intent, ACTIVITY_REQUEST_CODE_USB_STORAGE_ACCESS);
            }
        } catch (Exception e) {
            mIsStorageSelectorActivityNotFound = true;
            final StringWriter sw = new StringWriter();
            final PrintWriter pw = new PrintWriter(sw);
            e.printStackTrace(pw);
            pw.flush();
            pw.close();
            String emsg=mContext.getString(R.string.msgs_main_external_usb_select_activity_not_found_msg)+"\n"+e.getMessage();
            mUtil.addLogMsg("E", emsg+"\n"+sw.toString());
            mUtil.showCommonDialog(false, "E",
                    mContext.getString(R.string.msgs_main_external_usb_select_required_title),
                    emsg,
                    null);
        }
    }

    private void reselectSdcard(String msg, String intent_data) {
        NotifyEvent ntfy_retry = new NotifyEvent(mContext);
        ntfy_retry.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        startSdcardSelectorActivity();
                    }
                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        if (!mGp.safMgr.isSdcardMounted()) {
                            SyncTaskItem pli = SyncTaskUtil.getExternalSdcardUsedSyncTask(mGp);
                            if (pli != null) {
                                String msg = String.format(mContext.getString(R.string.msgs_main_external_sdcard_select_required_cancel_msg),
                                        pli.getSyncTaskName());
                                mUtil.showCommonDialog(false, "W",
                                        mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                                        msg,
                                        null);
                            }
                        }
                    }
                });
                if (Build.VERSION.SDK_INT>=24) ntfy.notifyToListener(true, null);
                else mTaskUtil.showSelectSdcardMsg(ntfy);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                if (!mGp.safMgr.isSdcardMounted()) {
                    SyncTaskItem pli = SyncTaskUtil.getExternalSdcardUsedSyncTask(mGp);
                    if (pli != null) {
                        String msg = String.format(mContext.getString(R.string.msgs_main_external_sdcard_select_required_cancel_msg),
                                pli.getSyncTaskName());
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_external_sdcard_select_required_title),
                                msg,
                                null);
                    }
                }
            }
        });
        if (msg.equals("")) ntfy_retry.notifyToListener(true, null);
        else mUtil.showCommonDialog(true, "W", msg, intent_data, ntfy_retry);

    }

    private void reselectUsb(String msg, String intent_data) {
        NotifyEvent ntfy_retry = new NotifyEvent(mContext);
        ntfy_retry.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        startUsbSelectorActivity();
                    }
                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        if (!mGp.safMgr.isUsbMounted()) {
                            SyncTaskItem pli = SyncTaskUtil.getUsbMediaUsedSyncTask(mGp);
                            if (pli != null) {
                                String msg = String.format(mContext.getString(R.string.msgs_main_external_usb_select_required_cancel_msg),
                                        pli.getSyncTaskName());
                                mUtil.showCommonDialog(false, "W",
                                        mContext.getString(R.string.msgs_main_external_usb_select_required_title),
                                        msg,
                                        null);
                            }
                        }
                    }
                });
                mTaskUtil.showSelectUsbMsg(ntfy);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                if (!mGp.safMgr.isUsbMounted()) {
                    SyncTaskItem pli = SyncTaskUtil.getExternalSdcardUsedSyncTask(mGp);
                    if (pli != null) {
                        String msg = String.format(mContext.getString(R.string.msgs_main_external_usb_select_required_cancel_msg),
                                pli.getSyncTaskName());
                        mUtil.showCommonDialog(false, "W",
                                mContext.getString(R.string.msgs_main_external_usb_select_required_title),
                                msg,
                                null);
                    }
                }
            }
        });
        if (msg.equals("")) ntfy_retry.notifyToListener(true, null);
        else mUtil.showCommonDialog(true, "W", msg, intent_data, ntfy_retry);

    }

    private HistoryTabListener createHistoryTabListener() {
        return new HistoryTabListener() {
            @Override
            public void onRowClick(int position) {
                if (position < 0 || position >= mGp.ui.syncHistoryAdapter.getCount()) return;
                if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) {
                    SyncHistoryItem item = mGp.ui.syncHistoryAdapter.getItem(position);
                    item.isChecked = !item.isChecked;
                    refreshHistoryCabTitle();
                    mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                } else {
                    if (mHistoryTabClickLocked) return;
                    mHistoryTabClickLocked = true;
                    SyncHistoryItem item = mGp.ui.syncHistoryAdapter.getItem(position);
                    if (item.sync_result_file_path != null && !item.sync_result_file_path.equals("")) {
                        File lf = new File(item.sync_result_file_path);
                        if (lf.exists()) {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            if (Build.VERSION.SDK_INT >= 24) {
                                Uri uri = FileProvider.getUriForFile(mContext, BuildConfig.APPLICATION_ID + ".provider", new File(item.sync_result_file_path));
                                intent.setDataAndType(uri, "text/plain");
                                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            } else {
                                intent.setDataAndType(Uri.parse("file://" + item.sync_result_file_path), "text/plain");
                            }
                            try {
                                mActivity.startActivity(intent);
                            } catch (ActivityNotFoundException e) {
                                mUtil.showCommonDialog(false, "E",
                                        mContext.getString(R.string.msgs_main_sync_history_result_activity_not_found_for_log_display), "", null);
                            }
                        }
                    }
                    mUiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            mHistoryTabClickLocked = false;
                        }
                    }, 1000);
                    mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onRowLongClick(int pos) {
                if (mHistoryTabClickLocked) return;
                if (mGp.ui.syncHistoryAdapter.isEmptyAdapter()) return;
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncHistoryAdapter.getCount()) return;

                if (!mGp.ui.syncHistoryAdapter.getItem(pos).isChecked) {
                    if (mGp.ui.syncHistoryAdapter.isAnyItemSelected()) {
                        int down_sel_pos = -1, up_sel_pos = -1;
                        int tot_cnt = mGp.ui.syncHistoryAdapter.getCount();
                        if (pos + 1 <= tot_cnt) {
                            for (int i = pos + 1; i < tot_cnt; i++) {
                                if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked) {
                                    up_sel_pos = i;
                                    break;
                                }
                            }
                        }
                        if (pos > 0) {
                            for (int i = pos; i >= 0; i--) {
                                if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked) {
                                    down_sel_pos = i;
                                    break;
                                }
                            }
                        }
                        if (up_sel_pos != -1 && down_sel_pos == -1) {
                            for (int i = pos; i < up_sel_pos; i++)
                                mGp.ui.syncHistoryAdapter.getItem(i).isChecked = true;
                        } else if (up_sel_pos != -1 && down_sel_pos != -1) {
                            for (int i = down_sel_pos + 1; i < up_sel_pos; i++)
                                mGp.ui.syncHistoryAdapter.getItem(i).isChecked = true;
                        } else if (up_sel_pos == -1 && down_sel_pos != -1) {
                            for (int i = down_sel_pos + 1; i <= pos; i++)
                                mGp.ui.syncHistoryAdapter.getItem(i).isChecked = true;
                        }
                        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                    } else {
                        mGp.ui.syncHistoryAdapter.setShowCheckBox(true);
                        mGp.ui.syncHistoryAdapter.getItem(pos).isChecked = true;
                        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                    }
                    startHistoryCab();
                }
            }

            @Override
            public void onToggleChecked(int pos, boolean checked) {
                if (mHistoryTabClickLocked) return;
                if (pos < 0 || pos >= mGp.ui.syncHistoryAdapter.getCount()) return;
                SyncHistoryItem item = mGp.ui.syncHistoryAdapter.getItem(pos);
                if (item.sync_prof.equals("")) return;
                if (item.isChecked != checked) {
                    item.isChecked = checked;
                    mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                }
                if (mGp.ui.syncHistoryAdapter.isShowCheckBox()) refreshHistoryCabTitle();
            }
        };
    }

    private void sendHistoryFile() {
        final String zip_file_name = mGp.getLogDirName() + "log.zip";

        int no_of_files = 0;
        for (int i = 0; i < mGp.ui.syncHistoryAdapter.getCount(); i++) {
//            Log.v("","name="+mGp.ui.syncHistoryAdapter.getItem(i).sync_result_file_path);
            if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked && !mGp.ui.syncHistoryAdapter.getItem(i).sync_result_file_path.equals("")) {
                no_of_files++;
            }
        }

        if (no_of_files == 0) {
            MessageDialogFragment mdf = MessageDialogFragment.newInstance(false, "E",
                    mContext.getString(R.string.msgs_main_sync_history_result_log_not_found),
                    "");
            mdf.showDialog(getSupportFragmentManager(), mdf, null);
            return;
        }


//		Log.v("","file="+no_of_files);
        final String[] file_name = new String[no_of_files];
        int files_pos = 0;
        for (int i = 0; i < mGp.ui.syncHistoryAdapter.getCount(); i++) {
            if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked && !mGp.ui.syncHistoryAdapter.getItem(i).sync_result_file_path.equals("")) {
                file_name[files_pos] = mGp.ui.syncHistoryAdapter.getItem(i).sync_result_file_path;
                files_pos++;
            }
        }

        final ThreadCtrl tc = new ThreadCtrl();
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                tc.setDisabled();
            }
        });

        final ProgressBarDialogFragment pbdf = ProgressBarDialogFragment.newInstance(
                mContext.getString(R.string.msgs_log_file_list_dlg_send_zip_file_creating),
                "",
                mContext.getString(R.string.msgs_common_dialog_cancel),
                mContext.getString(R.string.msgs_common_dialog_cancel));
        pbdf.showDialog(getSupportFragmentManager(), pbdf, ntfy, true);
        Thread th = new Thread() {
            @Override
            public void run() {
                File lf = new File(zip_file_name);
                lf.delete();
                String[] lmp = LocalMountPoint.convertFilePathToMountpointFormat(mContext, file_name[0]);
                ZipUtil.createZipFile(mContext, tc, pbdf, zip_file_name, lmp[0], file_name);
                if (tc.isEnabled()) {
                    Intent intent = new Intent();
                    intent.setFlags(FLAG_ACTIVITY_NEW_TASK);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    intent.setAction(Intent.ACTION_SEND);
//				    intent.setType("message/rfc822");
//				    intent.setType("text/plain");
                    intent.setType("application/zip");

//                    intent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(lf));
                    if (Build.VERSION.SDK_INT>=24) {
                        Uri uri= FileProvider.getUriForFile(mContext, BuildConfig.APPLICATION_ID + ".provider", lf);
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                    } else {
                        intent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(lf));
                    }
                    mContext.startActivity(intent);

                } else {
                    lf.delete();
                    MessageDialogFragment mdf = MessageDialogFragment.newInstance(false, "W",
                            mContext.getString(R.string.msgs_log_file_list_dlg_send_zip_file_cancelled),
                            "");
                    mdf.showDialog(getSupportFragmentManager(), mdf, null);
                }
                pbdf.dismiss();
            }

            ;
        };
        th.start();
    }

    private void setScheduleTabMessage() {
        publishScheduleTab();
    }

    private void publishScheduleTab() {
        if (mScheduleTabViewModel == null || mScheduleLabels == null || mGp.ui.syncScheduleAdapter == null) return;
        final ScheduleLabels labels = mScheduleLabels;
        ScheduleRowTextProvider textProvider =
                new ScheduleRowTextProvider() {
            @Override
            public String nextInfo(ScheduleItem item) {
                return ScheduleUtil.buildSchedulerNextInfo(mContext, item);
            }

            @Override
            public String error(ScheduleItem item) {
                return ScheduleUtil.isValidScheduleItem(mContext, mGp, mGp.syncScheduleList, item, true, true);
            }
        };
        List<ScheduleRowState> rows = ScheduleUiStateMapper.buildRows(
                mGp.syncScheduleList,
                mGp.settingScheduleSyncEnabled,
                mGp.ui.syncScheduleAdapter.isSelectMode(),
                labels,
                textProvider);
        String message =
                ScheduleUiStateMapper.buildMessage(
                        mGp.ui.syncScheduleAdapter.getCount(),
                        mGp.settingScheduleSyncEnabled,
                        labels);
        mScheduleTabViewModel.publish(new ScheduleUiState(rows, message, mGp.settingScheduleSyncEnabled));
    }

    private ScheduleTabListener createScheduleTabListener() {
        return new ScheduleTabListener() {
            @Override
            public void onRowClick(int i) {
                if (!isUiEnabled()) return;
                if (i < 0 || i >= mGp.ui.syncScheduleAdapter.getCount()) return;
                if (mGp.ui.syncScheduleAdapter.isSelectMode()) {
                    ScheduleItem item = mGp.ui.syncScheduleAdapter.getItem(i);
                    item.isChecked = !item.isChecked;
                    mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                    setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                } else {
                    NotifyEvent ntfy = new NotifyEvent(mContext);
                    ntfy.setListener(new NotifyEventListener() {
                        @Override
                        public void positiveResponse(Context context, Object[] objects) {
                            saveScheduleList();
                            mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                        }

                        @Override
                        public void negativeResponse(Context context, Object[] objects) {
                        }
                    });
                    new ScheduleItemEditor(mUtil, mActivity, mContext, mCommonDlg, ccMenu, mGp,
                            true, mGp.syncScheduleList, mGp.syncScheduleList.get(i), ntfy);
                }
            }

            @Override
            public void onRowLongClick(int i) {
                if (!isUiEnabled()) return;
                if (i < 0 || i >= mGp.ui.syncScheduleAdapter.getCount()) return;
                mGp.ui.syncScheduleAdapter.setSelectMode(true);
                ScheduleItem item = mGp.ui.syncScheduleAdapter.getItem(i);
                item.isChecked = !item.isChecked;
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                startScheduleCab();
            }

            @Override
            public void onToggleEnabled(int pos, boolean checked) {
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncScheduleAdapter.getCount()) return;
                ScheduleItem item = mGp.ui.syncScheduleAdapter.getItem(pos);
                if (item.scheduleEnabled == checked) return;
                item.scheduleEnabled = checked;
                if (item.scheduleEnabled) item.scheduleLastExecTime = System.currentTimeMillis();
                saveScheduleList();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                refreshOptionMenu();
            }

            @Override
            public void onToggleChecked(int pos, boolean checked) {
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncScheduleAdapter.getCount()) return;
                ScheduleItem item = mGp.ui.syncScheduleAdapter.getItem(pos);
                if (item.isChecked != checked) {
                    item.isChecked = checked;
                    mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                }
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
            }

            @Override
            public void onSyncClick(int pos) {
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncScheduleAdapter.getCount()) return;
                ScheduleItem sched_item = mGp.ui.syncScheduleAdapter.getItem(pos);
                String e_msg = checkExecuteScheduleConditions(sched_item);
                if (e_msg.equals("")) {
                    try {
                        mSvcClient.aidlStartSchedule(new String[]{sched_item.scheduleName});
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                } else {
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title), e_msg, null);
                }
            }
        };
    }

    //action when bottom buttons are pressed in schedule view when a schedule task is selected
    // ---- phase30 (item 4): Schedule strip -> contextual action mode ------
    // Same conversion as the Tasks tab: the context_view_schedule.xml
    // strip is gone. Long-press toggles selection and opens the CAB
    // (Activate/Inactivate/Copy/Rename/Delete/SelectAll/UnselectAll);
    // Add-schedule moved to the options overflow.
    private androidx.appcompat.view.ActionMode mScheduleActionMode = null;

    private void exitScheduleCab() {
        if (mScheduleActionMode != null) {
            androidx.appcompat.view.ActionMode am = mScheduleActionMode;
            mScheduleActionMode = null;
            am.finish();
        }
    }

    private void startScheduleCab() {
        if (mScheduleActionMode != null) {
            setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
            return;
        }
        mScheduleActionMode = startSupportActionMode(
                new androidx.appcompat.view.ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                mode.getMenuInflater().inflate(R.menu.cab_schedule, menu);
                return true;
            }

            @Override
            public boolean onPrepareActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                return false;
            }

            @Override
            public boolean onActionItemClicked(androidx.appcompat.view.ActionMode mode, MenuItem item) {
                int iid = item.getItemId();
                // mutating actions gated on isUiEnabled(), mirroring the
                // Tasks CAB (phase30-review security finding: the strip
                // era hid the whole container while a sync ran)
                if (iid == R.id.cab_sched_activate) {
                    if (isUiEnabled()) scheduleActionActivate();
                    return true;
                } else if (iid == R.id.cab_sched_inactivate) {
                    if (isUiEnabled()) scheduleActionInactivate();
                    return true;
                } else if (iid == R.id.cab_sched_copy) {
                    if (isUiEnabled()) scheduleActionCopy();
                    return true;
                } else if (iid == R.id.cab_sched_rename) {
                    if (isUiEnabled()) scheduleActionRename();
                    return true;
                } else if (iid == R.id.cab_sched_delete) {
                    if (isUiEnabled()) scheduleActionDelete();
                    return true;
                } else if (iid == R.id.cab_sched_select_all) {
                    scheduleActionSelectAll();
                    return true;
                } else if (iid == R.id.cab_sched_unselect_all) {
                    scheduleActionUnselectAll();
                    return true;
                }
                return false;
            }

            @Override
            public void onDestroyActionMode(androidx.appcompat.view.ActionMode mode) {
                mScheduleActionMode = null;
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.unselectAll();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                setActionBarNormalMode();
                refreshOptionMenu();
            }
        });
        setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
    }

    private void scheduleActionSelectAll() {
        mGp.ui.syncScheduleAdapter.setSelectMode(true);
        mGp.ui.syncScheduleAdapter.selectAll();
        setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
    }

    private void scheduleActionUnselectAll() {
        mGp.ui.syncScheduleAdapter.unselectAll();
        setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
    }

    private void scheduleActionActivate() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                for (int i = mGp.ui.syncScheduleAdapter.getCount() - 1; i >= 0; i--) {
                    if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked && !mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled) {
                        mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled = true;
                        mGp.ui.syncScheduleAdapter.getItem(i).isChanged = true;
                        mGp.ui.syncScheduleAdapter.getItem(i).scheduleLastExecTime = System.currentTimeMillis();
                    }
                }
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.unselectAll();
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                saveScheduleList();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                refreshOptionMenu();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        String del_list = "";
        for (int i = 0; i<mGp.ui.syncScheduleAdapter.getCount(); i++) {
            if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked && !mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled) {
                del_list += "- "+mGp.ui.syncScheduleAdapter.getItem(i).scheduleName + "\n";
            }
        }
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_schedule_confirm_title_enable),
                mContext.getString(R.string.msgs_schedule_confirm_msg_enable) + "\n" + del_list, ntfy);
    }

    private void scheduleActionInactivate() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                for (int i = mGp.ui.syncScheduleAdapter.getCount() - 1; i >= 0; i--) {
                    if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked && mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled) {
                        mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled = false;
                        mGp.ui.syncScheduleAdapter.getItem(i).isChanged = true;
                    }
                }
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.unselectAll();
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                saveScheduleList();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                refreshOptionMenu();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        String del_list = "";
        for (int i = 0; i<mGp.ui.syncScheduleAdapter.getCount(); i++) {
            if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked && mGp.ui.syncScheduleAdapter.getItem(i).scheduleEnabled) {
                del_list += "- "+mGp.ui.syncScheduleAdapter.getItem(i).scheduleName + "\n";
            }
        }
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_schedule_confirm_title_disable),
                mContext.getString(R.string.msgs_schedule_confirm_msg_disable) + "\n" + del_list, ntfy);
    }

    private void scheduleActionDelete() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                for (int i = mGp.ui.syncScheduleAdapter.getCount() - 1; i >= 0; i--) {
                    if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked) {
                        mGp.ui.syncScheduleAdapter.remove(mGp.ui.syncScheduleAdapter.getItem(i));
                    }
                }
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.sort();
                mGp.ui.syncScheduleAdapter.unselectAll();
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                saveScheduleList();
                refreshOptionMenu();
                setScheduleTabMessage();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        String del_list = "";
        for (int i = 0; i < mGp.ui.syncScheduleAdapter.getCount(); i++) {
            if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked) {
                del_list += "- "+mGp.ui.syncScheduleAdapter.getItem(i).scheduleName + "\n";
            }
        }
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_schedule_confirm_title_delete),
                mContext.getString(R.string.msgs_schedule_confirm_msg_delete) + "\n" + del_list, ntfy);
    }

    private void scheduleActionRename() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.sort();
                mGp.ui.syncScheduleAdapter.unselectAll();
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                saveScheduleList();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                refreshOptionMenu();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        ScheduleItem si = null;
        for (int i = mGp.ui.syncScheduleAdapter.getCount() - 1; i >= 0; i--) {
            if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked) {
                si = mGp.ui.syncScheduleAdapter.getItem(i);
                break;
            }
        }
        if (si==null || si.scheduleName==null) {
            mUtil.addLogMsg("E","renameSchedule error, schedule item can not be found.");
            mUtil.showCommonDialog(false, "E", "renameSchedule error, schedule item can not be found.", "", null);
        } else {
            renameSchedule(si, ntfy);
        }
    }

    private void scheduleActionCopy() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                ScheduleItem si = (ScheduleItem) objects[0];
                mGp.ui.syncScheduleAdapter.setSelectMode(false);
                mGp.ui.syncScheduleAdapter.add(si);
                mGp.ui.syncScheduleAdapter.unselectAll();
                mGp.ui.syncScheduleAdapter.sort();
                saveScheduleList();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                refreshOptionMenu();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        ScheduleItem si = null;
        for (int i = mGp.ui.syncScheduleAdapter.getCount() - 1; i >= 0; i--) {
            if (mGp.ui.syncScheduleAdapter.getItem(i).isChecked) {
                si = mGp.ui.syncScheduleAdapter.getItem(i);
                ScheduleItem new_si = si.clone();
                ScheduleItemEditor sm = new ScheduleItemEditor(mUtil, mActivity, mContext, mCommonDlg, ccMenu, mGp,
                        false, mGp.syncScheduleList, new_si, ntfy);
                break;
            }
        }
    }

    // The strip-era Add button click handler, re-homed as the overflow
    // "Add schedule" action (single entry point for adding schedules).
    private void scheduleActionAdd() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context context, Object[] objects) {
                ScheduleItem si = (ScheduleItem) objects[0];
                mGp.ui.syncScheduleAdapter.add(si);
                mGp.ui.syncScheduleAdapter.sort();
                mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
                saveScheduleList();
                refreshOptionMenu();
                setScheduleTabMessage();
            }

            @Override
            public void negativeResponse(Context context, Object[] objects) {
            }
        });
        ScheduleItemEditor sm = new ScheduleItemEditor(mUtil, mActivity, mContext, mCommonDlg, ccMenu, mGp,
                false, mGp.syncScheduleList, new ScheduleItem(), ntfy);
    }

    private void renameSchedule(final ScheduleItem si, final NotifyEvent p_ntfy) {

        // カスタムダイアログの生成
        final Dialog dialog = new Dialog(mActivity, mGp.applicationTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.setContentView(R.layout.single_item_input_dlg);

        LinearLayout ll_dlg_view = (LinearLayout) dialog.findViewById(R.id.single_item_input_dlg_view);
        CommonUtilities.setDialogBoxOutline(mContext, ll_dlg_view);

//        Drawable db = ResourcesCompat.getDrawable(mContext.getResources(), R.drawable.dialog_box_outline, null);
//        ll_dlg_view.setBackground(db);
//        ll_dlg_view.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);

        final LinearLayout title_view = (LinearLayout) dialog.findViewById(R.id.single_item_input_title_view);
        final TextView title = (TextView) dialog.findViewById(R.id.single_item_input_title);
        title_view.setBackgroundColor(mGp.themeColorList.title_background_color);
        title.setTextColor(mGp.themeColorList.title_text_color);

        final TextView dlg_msg = (TextView) dialog.findViewById(R.id.single_item_input_msg);
        final TextView dlg_cmp = (TextView) dialog.findViewById(R.id.single_item_input_name);
        final Button btn_ok = (Button) dialog.findViewById(R.id.single_item_input_ok_btn);
        final Button btn_cancel = (Button) dialog.findViewById(R.id.single_item_input_cancel_btn);
        final EditText etInput = (EditText) dialog.findViewById(R.id.single_item_input_dir);

        title.setText(mContext.getString(R.string.msgs_schedule_rename_schedule));

        dlg_cmp.setVisibility(TextView.VISIBLE);
        dlg_cmp.setText(mContext.getString(R.string.msgs_schedule_confirm_msg_rename_warning));
        CommonDialog.setDlgBoxSizeCompactWithInput(dialog);
        etInput.setText(si.scheduleName);

        //do not check for whole schedule item validity, but only for schedule name
        //this is to allow renaming a schedule that has an invalid name AND an invalid sync task list
        //else the schedule can no more be edited: EditSchedule cannot change name
        String e_msg=ScheduleUtil.isValidScheduleName(mContext, mGp, mGp.syncScheduleList, si.scheduleName, false, false);
        dlg_msg.setText(e_msg);
        if (!e_msg.equals("")) dlg_msg.setVisibility(TextView.VISIBLE);

        btn_ok.setEnabled(false);
        etInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable arg0) {
                String error_msg = ScheduleUtil.isValidScheduleName(mContext, mGp, mGp.syncScheduleList, arg0.toString(), false, false);
                if (!error_msg.equals("")) {
                    dlg_msg.setVisibility(TextView.VISIBLE);
                    dlg_msg.setText(error_msg);
                    dlg_msg.setTextColor(mGp.themeColorList.text_color_error);
                    CommonDialog.setViewEnabled(mActivity, btn_ok, false);
                    return;
                } else {
                    btn_ok.setEnabled(true);
                    dlg_msg.setVisibility(TextView.GONE);
                    dlg_msg.setText("");
                }
            }

            @Override
            public void beforeTextChanged(CharSequence arg0, int arg1, int arg2, int arg3) {
            }

            @Override
            public void onTextChanged(CharSequence arg0, int arg1, int arg2, int arg3) {
            }
        });

        //OK button
        btn_ok.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
                String new_name = etInput.getText().toString();

                si.scheduleName = new_name;
                si.isChanged = true;

                p_ntfy.notifyToListener(true, null);
            }
        });
        // CANCELボタンの指定
        btn_cancel.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        // Cancelリスナーの指定
        dialog.setOnCancelListener(new Dialog.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface arg0) {
                btn_cancel.performClick();
            }
        });
        dialog.show();

    }

    private void executeSelectedSchedule() {
        ArrayList<String>sched_list=new ArrayList<String>();
        String e_msg="";
        for(ScheduleItem si:mGp.syncScheduleList) {
            if (si.isChecked) {
                e_msg=ScheduleUtil.isValidScheduleItem(mContext, mGp, mGp.syncScheduleList, si, true, false);
                if (e_msg.equals("")) {
                    e_msg=checkExecuteScheduleConditions(si);
                    if (e_msg.equals("")) {
                        sched_list.add(si.scheduleName);
                    } else {
                        mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                                mContext.getString(R.string.msgs_schedule_sync_selected_schedule_invalid_schedule_conditions_error, si.scheduleName, e_msg), null);
                        break;
                    }
                } else {
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                            mContext.getString(R.string.msgs_schedule_sync_selected_schedule_invalid_schedule_error, si.scheduleName), null);
                    break;
                }
            }
        }
        if (e_msg.equals("")) {
            if (sched_list.size() > 0) {
                String[]start_array=sched_list.toArray(new String[sched_list.size()]);
                try {
                    mSvcClient.aidlStartSchedule(start_array);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            } else {
                mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                        mContext.getString(R.string.msgs_schedule_sync_selected_schedule_not_found), null);
            }
        }
    }

    private void executeAllEnabledSchedule() {
        ArrayList<String>sched_list=new ArrayList<String>();
        String e_msg="";
        for(ScheduleItem si:mGp.syncScheduleList) {
            if (si.scheduleEnabled) {
                e_msg=ScheduleUtil.isValidScheduleItem(mContext, mGp, mGp.syncScheduleList, si, true, false);
                if (e_msg.equals("")) {
                    e_msg=checkExecuteScheduleConditions(si);
                    if (e_msg.equals("")) {
                        sched_list.add(si.scheduleName);
                    } else {
                        mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                                mContext.getString(R.string.msgs_schedule_sync_enabled_schedule_invalid_schedule_conditions_error, si.scheduleName, e_msg), null);
                        break;
                    }
                } else {
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                            mContext.getString(R.string.msgs_schedule_sync_enabled_schedule_invalid_schedule_error, si.scheduleName), null);
                    break;
                }
            }
        }
        if (e_msg.equals("")) {
            if (sched_list.size()>0) {
                String[]start_array=sched_list.toArray(new String[sched_list.size()]);
                try {
                    mSvcClient.aidlStartSchedule(start_array);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            } else {
                mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_schedule_sync_task_dialog_title),
                        mContext.getString(R.string.msgs_schedule_sync_enabled_schedule_not_found), null);
            }
        }
    }

    private String checkExecuteScheduleConditions(ScheduleItem sched_item) {
        String e_msg="";
        if (sched_item.syncOverrideOptionCharge.equals(ScheduleItem.OVERRIDE_SYNC_OPTION_ENABLED)) {
            if (!CommonUtilities.isCharging(mContext, mUtil)) {
                e_msg=mContext.getString(R.string.msgs_mirror_sync_cancelled_battery_option_not_satisfied);
            }
        }

        return e_msg;
    }


    private void saveScheduleList() {
        mGp.ui.syncScheduleAdapter.sort();
        ScheduleUtil.saveScheduleData(mActivity, mGp, mGp.syncScheduleList);
        ScheduleUtil.sendTimerRequest(mContext, SCHEDULER_INTENT_SET_TIMER);
        ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
        SyncTaskUtil.autosaveSyncTaskList(mGp, mActivity, mUtil, mCommonDlg, mGp.syncTaskList);
    }

    private void setScheduleContextButtonNormalMode() {
        exitScheduleCab();
        mGp.ui.syncScheduleAdapter.setSelectMode(false);
        mGp.ui.syncScheduleAdapter.unselectAll();
        mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
        setScheduleContextButtonMode(mGp.ui.syncScheduleAdapter);
    }

    // phase30 (item 4): strip gone — the select-mode refresher drives
    // CAB title + menu-item visibility instead of strip visibility.
    // Rules mirror the strip-era ones: Copy/Rename single-selection
    // only; Activate shown when a disabled item is selected, Inactivate
    // when an enabled one is.
    private void setScheduleContextButtonMode(AdapterScheduleList adapter) {
        boolean selected = false;
        int sel_cnt = 0;
        int tot_cnt = adapter.getCount();
        boolean enabled = false, disabled = false;
        for (int i = 0; i < tot_cnt; i++) {
            if (adapter.getItem(i).isChecked) {
                selected = true;
                sel_cnt++;
                if (adapter.getItem(i).scheduleEnabled) enabled = true;
                else disabled = true;
            }
        }

        if (mMainViewModel != null) {
            mMainViewModel.updateScheduleCabSelection(mScheduleActionMode != null, sel_cnt, tot_cnt);
        }

        if (mScheduleActionMode != null) {
            if (tot_cnt == 0) {
                // deleting the last item leaves nothing to act on —
                // leave the CAB instead of stranding a 0/0 bar
                exitScheduleCab();
                return;
            }
            mScheduleActionMode.setTitle(sel_cnt + "/" + tot_cnt);
            Menu cab_menu = mScheduleActionMode.getMenu();
            MenuItem mi;
            mi = cab_menu.findItem(R.id.cab_sched_activate);
            if (mi != null) mi.setVisible(disabled && selected);
            mi = cab_menu.findItem(R.id.cab_sched_inactivate);
            if (mi != null) mi.setVisible(enabled && selected);
            mi = cab_menu.findItem(R.id.cab_sched_copy);
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_sched_rename);
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_sched_delete);
            if (mi != null) mi.setVisible(selected);
            mi = cab_menu.findItem(R.id.cab_sched_select_all);
            if (mi != null) mi.setVisible(sel_cnt != tot_cnt);
            mi = cab_menu.findItem(R.id.cab_sched_unselect_all);
            if (mi != null) mi.setVisible(selected);
        } else {
            setActionBarNormalMode();
        }

        refreshOptionMenu();
    }

    private boolean canListViewScrollDown(ListView lv) {
        if (lv == null) return false;
        if (lv.getChildAt(lv.getChildCount() - 1) == null) return false;

        boolean result=true;
        if (lv.getLastVisiblePosition() == lv.getAdapter().getCount()-1 &&
                lv.getChildAt(lv.getChildCount() - 1).getBottom() <= lv.getHeight()) {
            result=false;
        }

        return result;
    }

    private boolean canListViewScrollUp(ListView lv) {
        if (lv == null) return false;
        if (lv.getChildAt(0) == null) return false;

        boolean result=true;
        if (lv.getFirstVisiblePosition() == 0 && lv.getChildAt(0).getTop() >= 0) {
            result=false;
        }

        return result;
    }

    // ---- phase30 (item 4): History contextual ActionMode ------------------
    // Replaces the long-press-check-select + bottom context-button strip:
    // long-press starts the standard CAB (checkboxes + action-bar menus:
    // share / copy / delete / select all / unselect all). The 8 scroll/
    // page/move strip buttons are GONE — native ListView scrolling
    // covers them.
    private androidx.appcompat.view.ActionMode mHistoryActionMode = null;

    private void setHistoryCabListener() {
        // No-op mount: the ListView stays CHOICE_MODE_NONE; the CAB is
        // driven by startHistoryCab() from the long-press listener and
        // selection flows through the adapter checkboxes exactly like
        // the strip era (AbsListView.MultiChoiceModeListener binds to
        // the framework android.view.ActionMode and requires
        // CHOICE_MODE_MULTIPLE_MODAL — the androidx-compatible manual
        // path avoids both).
    }

    private void startHistoryCab() {
        if (mHistoryActionMode != null) {
            refreshHistoryCabTitle();
            return;
        }
        // entering CAB through the legacy long-press range-select path:
        // checkboxes already mark the selection; this callback carries
        // the SAME menu/handlers the MultiChoiceModeListener would (the
        // ListView is CHOICE_MODE_NONE, so startSupportActionMode is
        // the driver, and onItemCheckedStateChanged runs through the
        // item-click path instead).
        mHistoryActionMode = startSupportActionMode(new androidx.appcompat.view.ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                mGp.ui.syncHistoryAdapter.setShowCheckBox(true);
                mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                mode.getMenuInflater().inflate(R.menu.cab_history, menu);
                setTitleOnActionMode(mode, getString(R.string.msgs_tab_name_history));
                return true;
            }

            @Override
            public boolean onPrepareActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                return true;
            }

            @Override
            public boolean onActionItemClicked(androidx.appcompat.view.ActionMode mode, MenuItem item) {
                switch (item.getItemId()) {
                    case R.id.cab_history_share:
                        if (isUiEnabled()) sendHistoryFile();
                        mode.finish();
                        return true;
                    case R.id.cab_history_copy:
                        if (isUiEnabled()) copyHistorySelectionToClipboard();
                        mode.finish();
                        return true;
                    case R.id.cab_history_delete:
                        // NO eager mode.finish() here: onDestroyActionMode
                        // clears all checkboxes, but the confirm dialog
                        // resolves asynchronously and the positive
                        // handler re-reads isChecked — finishing first
                        // made delete a silent no-op (phase30-review
                        // blocking finding, device-reproduced). The
                        // positive handler exits the CAB itself.
                        if (isUiEnabled()) confirmDeleteHistory();
                        return true;
                    case R.id.cab_history_select_all:
                        setHistoryItemSelectAll();
                        return true;
                    case R.id.cab_history_unselect_all:
                        setHistoryItemUnselectAll();
                        return true;
                }
                return false;
            }

            @Override
            public void onDestroyActionMode(androidx.appcompat.view.ActionMode mode) {
                mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
                mGp.ui.syncHistoryAdapter.setAllItemChecked(false);
                mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                setActionBarNormalMode();
                mHistoryActionMode = null;
            }
        });
        refreshHistoryCabTitle();
    }

    // exit used by the tab-switch/home/back paths when the strip-era
    // setShowCheckBox(false) resets run
    private void exitHistoryCab() {
        if (mHistoryActionMode != null) mHistoryActionMode.finish();
        setActionBarNormalMode();
    }

    private void refreshHistoryCabTitle() {
        if (mMainViewModel != null) {
            mMainViewModel.updateHistoryCabSelection(mHistoryActionMode != null,
                    mGp.ui.syncHistoryAdapter != null ? mGp.ui.syncHistoryAdapter.getItemSelectedCount() : 0,
                    mGp.ui.syncHistoryAdapter != null ? mGp.ui.syncHistoryAdapter.getCount() : 0);
        }
        if (mHistoryActionMode != null) {
            setTitleOnActionMode(mHistoryActionMode, mGp.ui.syncHistoryAdapter.getItemSelectedCount() + "/" + mGp.ui.syncHistoryAdapter.getCount());
        } else {
            setActionBarSelectMode(mGp.ui.syncHistoryAdapter.getItemSelectedCount(), mGp.ui.syncHistoryAdapter.getCount());
        }
    }

    private void setTitleOnActionMode(androidx.appcompat.view.ActionMode mode, String title) {
        mode.setTitle(title);
    }

    // the strip-era copy handler body (verbatim semantics; called from
    // the CAB menu)
    private void copyHistorySelectionToClipboard() {
        StringBuilder out = new StringBuilder(256);
        for (int i = 0; i < mGp.ui.syncHistoryAdapter.getCount(); i++) {
            if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked) {
                SyncHistoryItem hli = mGp.ui.syncHistoryAdapter.getItem(i);
                out.append(hli.sync_date).append(" ");
                out.append(hli.sync_time).append(" ");
                out.append(hli.sync_prof).append("\n");
                if (hli.sync_status == SyncHistoryItem.SYNC_STATUS_SUCCESS) {
                    out.append(mContext.getString(R.string.msgs_main_sync_history_status_success)).append("\n");
                } else if (hli.sync_status == SyncHistoryItem.SYNC_STATUS_ERROR) {
                    out.append(mContext.getString(R.string.msgs_main_sync_history_status_error)).append("\n");
                } else if (hli.sync_status == SyncHistoryItem.SYNC_STATUS_CANCEL) {
                    out.append(mContext.getString(R.string.msgs_main_sync_history_status_cancel)).append("\n");
                }
                out.append(mContext.getString(R.string.msgs_main_sync_history_count_copied))
                        .append(Integer.toString(hli.sync_result_no_of_copied)).append(" ");
                out.append(mContext.getString(R.string.msgs_main_sync_history_count_deleted))
                        .append(Integer.toString(hli.sync_result_no_of_deleted)).append(" ");
                out.append(mContext.getString(R.string.msgs_main_sync_history_count_ignored))
                        .append(Integer.toString(hli.sync_result_no_of_ignored)).append(" ");
                out.append("\n").append(hli.sync_error_text);
            }
        }
        // phase30 credential-surface hardening: history rows can carry
        // paths/IPs — mark the clip sensitive on 33+ so it is not
        // persisted/shown in the clipboard preview UI
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (out.length() > 0) {
            if (Build.VERSION.SDK_INT >= 33) {
                ClipData cd = ClipData.newPlainText("SMBSync2 history", out.toString());
                cd.getDescription().setExtras(new PersistableBundle());
                cd.getDescription().getExtras().putBoolean(
                        android.content.ClipDescription.EXTRA_IS_SENSITIVE, true);
                cm.setPrimaryClip(cd);
            } else {
                cm.setText(out);
            }
        }
        CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_history_copy_completed));
        mGp.ui.syncHistoryAdapter.setAllItemChecked(false);
        mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
    }

    private void setHistoryItemUnselectAll() {
        mGp.ui.syncHistoryAdapter.setAllItemChecked(false);
//        for (int i=0;i<mGp.ui.syncHistoryAdapter.getCount();i++) mGp.ui.syncHistoryAdapter.getItem(i).isChecked=false;
//        mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
        refreshHistoryCabTitle();
    }

    private void setHistoryItemSelectAll() {
        mGp.ui.syncHistoryAdapter.setAllItemChecked(true);
//        for (int i=0;i<mGp.ui.syncHistoryAdapter.getCount();i++) mGp.ui.syncHistoryAdapter.getItem(i).isChecked=true;
        mGp.ui.syncHistoryAdapter.setShowCheckBox(true);
        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
        refreshHistoryCabTitle();
    }

    @SuppressWarnings("unused")
    private void setHistoryItemChecked(int pos, boolean p) {
        mGp.ui.syncHistoryAdapter.getItem(pos).isChecked = p;
    }

    private void confirmDeleteHistory() {
        String conf_list = "";
        boolean del_all_history = false;
        int del_cnt = 0;
        String sep = "";
        for (int i = 0; i < mGp.ui.syncHistoryAdapter.getCount(); i++) {
            if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked) {
                del_cnt++;
                conf_list += sep + mGp.ui.syncHistoryAdapter.getItem(i).sync_date + " " +
                        mGp.ui.syncHistoryAdapter.getItem(i).sync_time + " " +
                        mGp.ui.syncHistoryAdapter.getItem(i).sync_prof + " ";
                sep = "\n";
            }
        }
        if (del_cnt == mGp.ui.syncHistoryAdapter.getCount()) del_all_history = true;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                for (int i = mGp.ui.syncHistoryAdapter.getCount() - 1; i >= 0; i--) {
                    if (mGp.ui.syncHistoryAdapter.getItem(i).isChecked) {
                        String result_fp = mGp.ui.syncHistoryAdapter.getItem(i).sync_result_file_path;
                        if (!result_fp.equals("")) {
                            File lf = new File(result_fp);
                            if (lf.exists()) {
                                lf.delete();
                                mUtil.addDebugMsg(1, "I", "Sync history log file deleted, fp=" + result_fp);
                            }
                        }
                        mUtil.addDebugMsg(1, "I", "Sync history item deleted, item=" + mGp.ui.syncHistoryAdapter.getItem(i).sync_prof);
                        mGp.ui.syncHistoryAdapter.remove(mGp.ui.syncHistoryAdapter.getItem(i));
                    }
                }
                mUtil.saveHistoryList(mGp.syncHistoryList);
//                mGp.ui.syncHistoryAdapter.setSyncHistoryList(mUtil.loadHistoryList());
                mGp.ui.syncHistoryAdapter.setShowCheckBox(false);
                mGp.ui.syncHistoryAdapter.notifyDataSetChanged();
                exitHistoryCab();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });

        if (del_all_history) {
//			subtitle=getString(R.string.msgs_main_sync_history_del_conf_subtitle);
            mUtil.showCommonDialog(true, "W", getString(R.string.msgs_main_sync_history_del_conf_all_history),
                    "", ntfy);
        } else {
//			subtitle=getString(R.string.msgs_main_sync_history_del_conf_subtitle);
            mUtil.showCommonDialog(true, "W", getString(R.string.msgs_main_sync_history_del_conf_selected_history),
                    conf_list, ntfy);
        }
    }

    private TasksTabListener createTasksTabListener() {
        return new TasksTabListener() {
            @Override
            public void onRowClick(int position) {
                if (!isUiEnabled()) return;
                if (position < 0 || position >= mGp.ui.syncTaskAdapter.getCount()) return;
                if (mTasksTabClickLocked) return;
                SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(position);
                if (!mGp.ui.syncTaskAdapter.isShowCheckBox()) {
                    mTasksTabClickLocked = true;
                    editSyncTask(item.getSyncTaskName(), item.isSyncTaskAuto(), position);
                    mUiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            mTasksTabClickLocked = false;
                        }
                    }, 1000);
                } else {
                    item.setChecked(!item.isChecked());
                    setSyncTaskContextButtonSelectMode();
                }
                mGp.ui.syncTaskAdapter.notifyDataSetChanged();
            }

            @Override
            public void onRowLongClick(int pos) {
                if (mGp.ui.syncTaskAdapter.isEmptyAdapter()) return;
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncTaskAdapter.getCount()) return;

                if (!mGp.ui.syncTaskAdapter.getItem(pos).isChecked()) {
                    if (SyncTaskUtil.isSyncTaskSelected(mGp.ui.syncTaskAdapter)) {
                        int down_sel_pos = -1, up_sel_pos = -1;
                        int tot_cnt = mGp.ui.syncTaskAdapter.getCount();
                        if (pos + 1 <= tot_cnt) {
                            for (int i = pos + 1; i < tot_cnt; i++) {
                                if (mGp.ui.syncTaskAdapter.getItem(i).isChecked()) {
                                    up_sel_pos = i;
                                    break;
                                }
                            }
                        }
                        if (pos > 0) {
                            for (int i = pos; i >= 0; i--) {
                                if (mGp.ui.syncTaskAdapter.getItem(i).isChecked()) {
                                    down_sel_pos = i;
                                    break;
                                }
                            }
                        }
                        if (up_sel_pos != -1 && down_sel_pos == -1) {
                            for (int i = pos; i < up_sel_pos; i++)
                                mGp.ui.syncTaskAdapter.getItem(i).setChecked(true);
                        } else if (up_sel_pos != -1 && down_sel_pos != -1) {
                            for (int i = down_sel_pos + 1; i < up_sel_pos; i++)
                                mGp.ui.syncTaskAdapter.getItem(i).setChecked(true);
                        } else if (up_sel_pos == -1 && down_sel_pos != -1) {
                            for (int i = down_sel_pos + 1; i <= pos; i++)
                                mGp.ui.syncTaskAdapter.getItem(i).setChecked(true);
                        }
                        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                    } else {
                        mGp.ui.syncTaskAdapter.setShowCheckBox(true);
                        mGp.ui.syncTaskAdapter.getItem(pos).setChecked(true);
                        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                    }
                    setSyncTaskContextButtonSelectMode();
                    startSyncTaskCab();
                }
            }

            @Override
            public void onToggleChecked(int pos, boolean checked) {
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncTaskAdapter.getCount()) return;
                SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(pos);
                if (item.isChecked() != checked) {
                    item.setChecked(checked);
                    mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                }
                setSyncTaskContextButtonSelectMode();
            }

            @Override
            public void onSyncClick(int pos) {
                if (!isUiEnabled()) return;
                if (pos < 0 || pos >= mGp.ui.syncTaskAdapter.getCount()) return;
                if (mTasksTabSyncLocked) return;
                SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(pos);
                if (!item.isSyncTaskError()) {
                    mTasksTabSyncLocked = true;
                    syncSpecificSyncTask(item);
                    mUiHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            mTasksTabSyncLocked = false;
                        }
                    }, 1000);
                }
            }
        };
    }

    // phase30 (items 3+4): the History + Messages context-strip button
    // fields are GONE — long-press ActionMode CABs (cab_history.xml /
    // cab_message.xml) carry the surviving actions.

    private void createContextView() {
    }

    // ---- phase30 (item 4): Tasks strip -> contextual action mode ----------
    // The 10-button context strip (context_view_sync_task.xml) is gone.
    // Long-press a task row (or overflow "Add sync task") to enter the
    // CAB; the surviving actions are Activate/Inactivate/Copy/Rename/
    // Delete/MoveUp/MoveDown/SelectAll/UnselectAll — the exact
    // strip-era click handlers, re-homed as menu callbacks. Add-task
    // moved to the options overflow (single entry point for the tab).
    // Selection state is still adapter checkbox-driven (the ListView
    // stays CHOICE_MODE_NONE); range-fill-on-long-press (fill between
    // last anchor and pressed row) is preserved.
    private androidx.appcompat.view.ActionMode mSyncTaskActionMode = null;

    private void exitSyncTaskCab() {
        if (mSyncTaskActionMode != null) {
            androidx.appcompat.view.ActionMode am = mSyncTaskActionMode;
            mSyncTaskActionMode = null;
            am.finish();
        }
    }

    private void startSyncTaskCab() {
        if (mSyncTaskActionMode != null) {
            setSyncTaskContextButtonSelectMode();
            return;
        }
        mSyncTaskActionMode = startSupportActionMode(
                new androidx.appcompat.view.ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                mode.getMenuInflater().inflate(R.menu.cab_sync_task, menu);
                return true;
            }

            @Override
            public boolean onPrepareActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                return false;
            }

            @Override
            public boolean onActionItemClicked(androidx.appcompat.view.ActionMode mode, MenuItem item) {
                int iid = item.getItemId();
                if (iid == R.id.cab_task_activate) {
                    if (isUiEnabled()) taskActionActivate();
                    return true;
                } else if (iid == R.id.cab_task_inactivate) {
                    if (isUiEnabled()) taskActionInactivate();
                    return true;
                } else if (iid == R.id.cab_task_copy) {
                    if (isUiEnabled()) taskActionCopy();
                    return true;
                } else if (iid == R.id.cab_task_rename) {
                    if (isUiEnabled()) taskActionRename();
                    return true;
                } else if (iid == R.id.cab_task_delete) {
                    if (isUiEnabled()) taskActionDelete();
                    return true;
                } else if (iid == R.id.cab_task_move_up) {
                    if (isUiEnabled()) taskActionMove(SYNC_TASK_MOVE_UP);
                    return true;
                } else if (iid == R.id.cab_task_move_down) {
                    if (isUiEnabled()) taskActionMove(SYNC_TASK_MOVE_DOWN);
                    return true;
                } else if (iid == R.id.cab_task_select_all) {
                    taskActionSelectAll();
                    return true;
                } else if (iid == R.id.cab_task_unselect_all) {
                    taskActionUnselectAll();
                    return true;
                }
                return false;
            }

            @Override
            public void onDestroyActionMode(androidx.appcompat.view.ActionMode mode) {
                mSyncTaskActionMode = null;
                mGp.ui.syncTaskAdapter.setAllItemChecked(false);
                mGp.ui.syncTaskAdapter.setShowCheckBox(false);
                mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                setActionBarNormalMode();
                refreshOptionMenu();
            }
        });
        setSyncTaskContextButtonSelectMode();
    }

    private void taskActionSelectAll() {
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            mGp.ui.syncTaskAdapter.getItem(i).setChecked(true);
        }
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
        mGp.ui.syncTaskAdapter.setShowCheckBox(true);
        setSyncTaskContextButtonSelectMode();
    }

    private void taskActionUnselectAll() {
        SyncTaskUtil.setAllSyncTaskToUnchecked(false, mGp.ui.syncTaskAdapter);
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
        setSyncTaskContextButtonSelectMode();
    }

    private void taskActionActivate() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        confirmActivate(mGp.ui.syncTaskAdapter, ntfy);
    }

    private void taskActionInactivate() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        confirmInactivate(mGp.ui.syncTaskAdapter, ntfy);
    }

    private void taskActionCopy() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(i);
            if (item.isChecked()) {
                mTaskUtil.copySyncTask(item, ntfy);
                break;
            }
        }
    }

    private void taskActionRename() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(i);
            if (item.isChecked()) {
                mTaskUtil.renameSyncTask(item, ntfy);
                break;
            }
        }
    }

    private void taskActionDelete() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        mTaskUtil.deleteSyncTask(ntfy);
    }

    private static final int SYNC_TASK_MOVE_UP = 0, SYNC_TASK_MOVE_DOWN = 1;

    // Re-homes the strip-era up/down arrow handlers (single-selection
    // semantics preserved). The strip-era trailing visibility tweaks
    // (hide arrow at list bounds) are DROPPED — the menu items stay
    // visible and no-op at bounds (guards below); visibility rule is
    // sel_cnt==1, set in setSyncTaskContextButtonSelectMode.
    private void taskActionMove(int direction) {
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(i);
            if (item.isChecked()) {
                int c_pos = item.getSyncTaskPosition();
                if (direction == SYNC_TASK_MOVE_UP && c_pos > 0) {
                    for (int j = 0; j < mGp.ui.syncTaskAdapter.getCount(); j++) {
                        if (mGp.ui.syncTaskAdapter.getItem(j).getSyncTaskPosition() == (c_pos - 1)) {
                            mGp.ui.syncTaskAdapter.getItem(j).setSyncTaskPosition(c_pos);
                        }
                    }
                    item.setSyncTaskPosition(c_pos - 1);
                    mGp.ui.syncTaskAdapter.sort();
                    SyncTaskUtil.saveSyncTaskListToFile(mGp, mContext, mUtil, false, "", "", mGp.syncTaskList, false);
                    mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                    int set_pos = c_pos < 3 ? c_pos:c_pos-3;//show the 2 items before (moved item is set at c_pos-1)
                    mGp.ui.tasksScrollController.smoothScrollTo(set_pos);
                } else if (direction == SYNC_TASK_MOVE_DOWN && c_pos < (mGp.ui.syncTaskAdapter.getCount() - 1)) {
                    for (int j = 0; j < mGp.ui.syncTaskAdapter.getCount(); j++) {
                        if (mGp.ui.syncTaskAdapter.getItem(j).getSyncTaskPosition() == (c_pos + 1)) {
                            mGp.ui.syncTaskAdapter.getItem(j).setSyncTaskPosition(c_pos);
                        }
                    }
                    item.setSyncTaskPosition(c_pos + 1);
                    mGp.ui.syncTaskAdapter.sort();
                    SyncTaskUtil.saveSyncTaskListToFile(mGp, mContext, mUtil, false, "", "", mGp.syncTaskList, false);
                    mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                    int last_pos = mGp.ui.syncTaskAdapter.getCount() - 1;
                    int set_pos = c_pos > (last_pos - 3) ? c_pos:c_pos+3;//show next 2 items (moved item is set at c_pos+1)
                    mGp.ui.tasksScrollController.smoothScrollTo(set_pos);
                }
                break;
            }
        }
        setSyncTaskContextButtonSelectMode();
    }

    // The shared NotifyEventListener that the strip-era handlers built
    // once in setSyncTaskContextButtonListener: on any task-list
    // mutation the selection mode is refreshed, the scheduler info and
    // the autosave run, and the empty-message visibility is updated.
    private NotifyEventListener taskListChangedListener() {
        return new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                if (mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonSelectMode();
                else setSyncTaskContextButtonNormalMode();
                ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);
                SyncTaskUtil.autosaveSyncTaskList(mGp, mActivity, mUtil, mCommonDlg, mGp.syncTaskList);
                publishTasksTab();
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        };
    }

    // The strip-era Add button click handler, re-homed as the overflow
    // "Add sync task" action (single entry point for adding tasks).
    private void taskActionAdd() {
        if (!isUiEnabled()) return;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(taskListChangedListener());
        SyncTaskItem pfli = new SyncTaskItem();
        pfli.setSyncTaskAuto(true);
        pfli.setMasterLocalMountPoint(mGp.internalRootDirectory);
        pfli.setTargetLocalMountPoint(mGp.internalRootDirectory);
        pfli.setSyncOptionUseExtendedDirectoryFilter1(true);
        SyncTaskEditor pmsp = SyncTaskEditor.newInstance();
        pmsp.showDialog(getSupportFragmentManager(), pmsp, "ADD", pfli,
                mTaskUtil, mUtil, mCommonDlg, mGp, ntfy);
    }

    private void confirmActivate(AdapterSyncTask pa, final NotifyEvent p_ntfy) {
        boolean is_task_error_tmp = false;
        String msg = "";
        String sep = "";
        for (int i = 0; i < pa.getCount(); i++) {
            if (pa.getItem(i).isChecked() && pa.getItem(i).isSyncTaskError()) {
                is_task_error_tmp = true;
                msg = "- "+pa.getItem(i).getSyncTaskName();
                break;
            } else if (pa.getItem(i).isChecked() && !pa.getItem(i).isSyncTaskAuto()) {
                msg += sep + "- "+pa.getItem(i).getSyncTaskName();
                sep = "\n";
            }
        }

        final boolean is_task_error = is_task_error_tmp;
        final String e_msg = msg;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                if (is_task_error) {
                    mUtil.addLogMsg("E", mContext.getString(R.string.msgs_prof_cont_to_activate_inactivate_profile_error));
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_prof_cont_to_activate_inactivate_profile_error, e_msg), "", null);
                } else {
                    mTaskUtil.setSyncTaskToAuto(mGp);
                    SyncTaskUtil.setAllSyncTaskToUnchecked(true, mGp.ui.syncTaskAdapter);
                    mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                    refreshOptionMenu();
                    p_ntfy.notifyToListener(true, null);
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_prof_cont_to_activate_profile),
                msg, ntfy);
    }

    private void confirmInactivate(AdapterSyncTask pa, final NotifyEvent p_ntfy) {
        boolean is_task_error_tmp = false;
        String msg = "";
        String sep = "";
        for (int i = 0; i < pa.getCount(); i++) {
            if (pa.getItem(i).isChecked() && pa.getItem(i).isSyncTaskError()) {
                is_task_error_tmp = true;
                msg = "- "+pa.getItem(i).getSyncTaskName();
                break;
            } else if (pa.getItem(i).isChecked() && pa.getItem(i).isSyncTaskAuto()) {
                msg += sep + "- "+pa.getItem(i).getSyncTaskName();
                sep = "\n";
            }
        }

        final boolean is_task_error = is_task_error_tmp;
        final String e_msg = msg;
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                if (is_task_error) {
                    mUtil.addLogMsg("E", mContext.getString(R.string.msgs_prof_cont_to_activate_inactivate_profile_error));
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_prof_cont_to_activate_inactivate_profile_error, e_msg), "", null);
                } else {
                    mTaskUtil.setSyncTaskToManual();
                    SyncTaskUtil.setAllSyncTaskToUnchecked(true, mGp.ui.syncTaskAdapter);
                    mGp.ui.syncScheduleAdapter.notifyDataSetChanged();
                    refreshOptionMenu();
                    p_ntfy.notifyToListener(true, null);
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_prof_cont_to_inactivate_profile),
                msg, ntfy);
    }

    //set bottom action buttons visibility (Auto, Manual, delete, move... buttons when a task is selected in main view)
    // phase30 (item 4): the Tasks strip is gone; this is now the CAB
    // title/refresher (call sites kept their names through the
    // conversion). Menu-item enablement mirrors the strip-era rules:
    // Set-Auto/Set-Manual hidden for test-mode selections;
    // Copy/Rename need exactly one selection.
    private void setSyncTaskContextButtonSelectMode() {
        int sel_cnt = SyncTaskUtil.getSyncTaskSelectedItemCount(mGp.ui.syncTaskAdapter);
        int tot_cnt = mGp.ui.syncTaskAdapter.getCount();

        boolean any_selected = SyncTaskUtil.isSyncTaskSelected(mGp.ui.syncTaskAdapter);

        boolean act_prof_selected = false, inact_prof_selected = false;
        boolean test_mode_selected = false;
        if (any_selected) {
            for (int i = 0; i < tot_cnt; i++) {
                if (mGp.ui.syncTaskAdapter.getItem(i).isChecked()) {
                    if (mGp.ui.syncTaskAdapter.getItem(i).isSyncTestMode()) {
                        //A Test Sync Task is selected: hide set to Auto/Manual menu items
                        act_prof_selected = false;
                        inact_prof_selected = false;
                        test_mode_selected = true;
                        break;
                    }
                    if (mGp.ui.syncTaskAdapter.getItem(i).isSyncTaskAuto()) act_prof_selected = true;
                    else inact_prof_selected = true;
                }
            }
        }

        if (mMainViewModel != null) {
            mMainViewModel.updateTaskCabSelection(mSyncTaskActionMode != null, sel_cnt, tot_cnt);
        }

        if (mSyncTaskActionMode != null) {
            if (tot_cnt == 0) {
                // deleting the last item leaves nothing to act on —
                // leave the CAB instead of stranding a 0/0 bar
                exitSyncTaskCab();
                return;
            }
            Menu cab_menu = mSyncTaskActionMode.getMenu();
            mSyncTaskActionMode.setTitle(sel_cnt + "/" + tot_cnt);
            MenuItem mi;
            mi = cab_menu.findItem(R.id.cab_task_activate);
            if (mi != null) mi.setVisible(!test_mode_selected && inact_prof_selected && any_selected);
            mi = cab_menu.findItem(R.id.cab_task_inactivate);
            if (mi != null) mi.setVisible(!test_mode_selected && act_prof_selected && any_selected);
            mi = cab_menu.findItem(R.id.cab_task_copy);
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_task_rename);
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_task_delete);
            if (mi != null) mi.setVisible(any_selected);
            mi = cab_menu.findItem(R.id.cab_task_move_up);
            // sel_cnt == 1: strip-era rule — move acted on one item only;
            // the bounds-hiding (first row hides Up etc.) is DROPPED, the
            // action no-ops at bounds (taskActionMove's c_pos>0/last-pos
            // guards remain)
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_task_move_down);
            if (mi != null) mi.setVisible(sel_cnt == 1);
            mi = cab_menu.findItem(R.id.cab_task_unselect_all);
            if (mi != null) mi.setVisible(any_selected);
            mi = cab_menu.findItem(R.id.cab_task_select_all);
            if (mi != null) mi.setVisible(sel_cnt != tot_cnt);
        } else {
            setActionBarSelectMode(sel_cnt, tot_cnt);
        }

        refreshOptionMenu();
    }

    private void setSyncTaskContextButtonHide() {
        mActionBar.setIcon(R.drawable.smbsync);
        mActionBar.setHomeButtonEnabled(false);
        mActionBar.setTitle(R.string.app_name);

        mGp.ui.syncTaskAdapter.setAllItemChecked(false);
        mGp.ui.syncTaskAdapter.setShowCheckBox(false);
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();
    }

    private void setActionBarSelectMode(int sel_cnt, int tot_cnt) {
        ActionBar actionBar = getSupportActionBar();
        actionBar.setHomeButtonEnabled(true);
        actionBar.setDisplayHomeAsUpEnabled(true);
        String sel_txt = "" + sel_cnt + "/" + tot_cnt;
        actionBar.setTitle(sel_txt);
    }

    private void setActionBarNormalMode() {
        ActionBar actionBar = getSupportActionBar();
        actionBar.setTitle(R.string.app_name);
        actionBar.setHomeButtonEnabled(false);
        actionBar.setDisplayHomeAsUpEnabled(false);
    }

    // phase30 (item 4): strip gone — the normal mode clears selection
    // and exits the CAB; Add-task moved to the options overflow.
    private void setSyncTaskContextButtonNormalMode() {
        setActionBarNormalMode();

        mGp.ui.syncTaskAdapter.setAllItemChecked(false);
        mGp.ui.syncTaskAdapter.setShowCheckBox(false);
        mGp.ui.syncTaskAdapter.notifyDataSetChanged();

        exitSyncTaskCab();

        refreshOptionMenu();
    }

    // ---- phase30 (items 3+4): message-console ActionMode -------------------
    // The merged History tab hosts the live-sync message console; its
    // 7-button strip is gone. Long-press the console: Clear (confirm-
    // guarded, same handler semantics as the strip era) and the pinned
    // auto-scroll toggle (freeze while a sync streams; released returns
    // to the bottom). Native scrolling covers move/scroll/page.
    private androidx.appcompat.view.ActionMode mMessageActionMode = null;

    private void setMessageConsoleCabListener() {
        mGp.ui.syncMessageListView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (mGp.ui.syncMessageListAdapter == null || mGp.ui.syncMessageListAdapter.isEmpty()) return true;
                if (mMessageActionMode != null) return true;
                mMessageActionMode = startSupportActionMode(new androidx.appcompat.view.ActionMode.Callback() {
                    @Override
                    public boolean onCreateActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                        mode.getMenuInflater().inflate(R.menu.cab_message, menu);
                        refreshMessageCabPinLabel(mode);
                        return true;
                    }

                    @Override
                    public boolean onPrepareActionMode(androidx.appcompat.view.ActionMode mode, Menu menu) {
                        refreshMessageCabPinLabel(mode);
                        return true;
                    }

                    @Override
                    public boolean onActionItemClicked(androidx.appcompat.view.ActionMode mode, MenuItem item) {
                        if (item.getItemId() == R.id.cab_message_pin) {
                            toggleMessagePin();
                            refreshMessageCabPinLabel(mode);
                            return true;
                        } else if (item.getItemId() == R.id.cab_message_clear) {
                            confirmClearMessages();
                            mode.finish();
                            return true;
                        }
                        return false;
                    }

                    @Override
                    public void onDestroyActionMode(androidx.appcompat.view.ActionMode mode) {
                        mMessageActionMode = null;
                    }
                });
                return true;
            }
        });
    }

    private void refreshMessageCabPinLabel(androidx.appcompat.view.ActionMode mode) {
        MenuItem pin_item = mode.getMenu().findItem(R.id.cab_message_pin);
        if (mGp.ui.freezeMessageViewScroll) {
            pin_item.setTitle(R.string.msgs_msg_cont_label_pinned_inactive);
        } else {
            pin_item.setTitle(R.string.msgs_msg_cont_label_pinned_active);
        }
    }

    private void toggleMessagePin() {
        mGp.ui.freezeMessageViewScroll = !mGp.ui.freezeMessageViewScroll;
        if (mMainViewModel != null) mMainViewModel.setMessageScrollPinned(mGp.ui.freezeMessageViewScroll);
        if (mGp.ui.freezeMessageViewScroll) {
            CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_log_activate_pinned));
        } else {
            mGp.ui.syncMessageListView.setSelection(mGp.ui.syncMessageListAdapter.getCount() - 1);
            CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_log_inactivate_pinned));
        }
    }

    private void confirmClearMessages() {
        NotifyEvent ntfy = new NotifyEvent(mContext);
        ntfy.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                mGp.ui.syncMessageListView.setSelection(0);
                if (mGp.ui.syncMessageListAdapter != null) mGp.ui.syncMessageListAdapter.clear();
                mUtil.addLogMsg("W", getString(R.string.msgs_log_msg_cleared));
                CommonUtilities.saveMsgList(mGp);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        mUtil.showCommonDialog(true, "W",
                mContext.getString(R.string.msgs_log_confirm_clear_all_msg), "", ntfy);
    }

    private void editSyncTask(String prof_name, boolean prof_act, int prof_num) {
        NotifyEvent ntfy_check = new NotifyEvent(mContext);
        ntfy_check.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(prof_num);
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                SyncTaskEditor pmp = SyncTaskEditor.newInstance();
                pmp.showDialog(getSupportFragmentManager(), pmp, "EDIT", item,
                        mTaskUtil, mUtil, mCommonDlg, mGp, ntfy);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        ApplicationPasswordUtil.applicationPasswordAuthentication(mGp, mActivity, getSupportFragmentManager(),
                mUtil, false, ntfy_check, ApplicationPasswordUtil.APPLICATION_PASSWORD_RESOURCE_EDIT_SYNC_TASK);
    }

    private void syncSpecificSyncTask(SyncTaskItem sti) {
        final ArrayList<SyncTaskItem> t_list = new ArrayList<SyncTaskItem>();
        t_list.add(sti);
        mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_selected_profiles));
        mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_prof_name_list) + " " + sti.getSyncTaskName());
        CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_selected_profiles));
        startSyncTask(t_list);
    }

    private void syncSelectedSyncTask() {
        final ArrayList<SyncTaskItem> t_list = new ArrayList<SyncTaskItem>();
        SyncTaskItem item;
        String sync_list_tmp = "";
        String sep = "";
        boolean test_sync_task_found = false;
        boolean error_sync_task_found_tmp = false;
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            item = mGp.ui.syncTaskAdapter.getItem(i);
            if (item.isChecked() && !item.isSyncTaskError()) {
                t_list.add(item);
                sync_list_tmp += sep + item.getSyncTaskName();
                sep = SYNC_TASK_LIST_SEPARATOR;
                if (item.isSyncTestMode()) test_sync_task_found = true;
            } else if (item.isChecked() && item.isSyncTaskError()) {
                error_sync_task_found_tmp = true;
                sync_list_tmp = item.getSyncTaskName();
                break;//fail start sync
            }
        }
        final String sync_list = sync_list_tmp;
        final boolean error_sync_task_found = error_sync_task_found_tmp;

        NotifyEvent ntfy_test_mode = new NotifyEvent(mContext);
        ntfy_test_mode.setListener(new NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                if (error_sync_task_found) {
                    mUtil.addLogMsg("E", mContext.getString(R.string.msgs_main_sync_selected_task_has_error));
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_main_sync_selected_task_has_error, sync_list), "", null);
                } else if (t_list.isEmpty()) {
                    mUtil.addLogMsg("E", mContext.getString(R.string.msgs_main_sync_select_prof_no_active_profile));
                    mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_main_sync_select_prof_no_active_profile), "", null);
                } else {
                    mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_selected_profiles_checked_boxes));
                    mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_prof_name_list) + " " + sync_list);
                    CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_selected_profiles_checked_boxes));
                    startSyncTask(t_list);
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }

        });
        if (test_sync_task_found) {
            mUtil.showCommonDialog(true, "W",
                    mContext.getString(R.string.msgs_main_sync_test_mode_warnning), "", ntfy_test_mode);
        } else {
            ntfy_test_mode.notifyToListener(true, null);
        }
    }

    private void syncAutoSyncTask() {
        final ArrayList<SyncTaskItem> t_list = new ArrayList<SyncTaskItem>();
        String sync_list_tmp = "", sep = "";
        for (int i = 0; i < mGp.ui.syncTaskAdapter.getCount(); i++) {
            SyncTaskItem item = mGp.ui.syncTaskAdapter.getItem(i);
            if (item.isSyncTaskAuto() && !item.isSyncTestMode() && !item.isSyncTaskError()) {
                t_list.add(item);
                sync_list_tmp += sep + item.getSyncTaskName();
                sep = SYNC_TASK_LIST_SEPARATOR;
            }
        }

        if (t_list.isEmpty()) {
            mUtil.addLogMsg("E", mContext.getString(R.string.msgs_active_sync_prof_not_found));
            mUtil.showCommonDialog(false, "E", mContext.getString(R.string.msgs_active_sync_prof_not_found), "", null);
        } else {
            final String sync_list = sync_list_tmp;
            mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_all_active_profiles));
            mUtil.addLogMsg("I", mContext.getString(R.string.msgs_main_sync_prof_name_list) + sync_list);
//			tabHost.setCurrentTabByTag(TAB_TAG_MSG);
            CommonUtilities.showToastMessageShort(mActivity, mContext.getString(R.string.msgs_main_sync_all_active_profiles));
            startSyncTask(t_list);
        }

    }

    private void setUiEnabled() {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered");
        enableMainUi = true;

        if (!mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonNormalMode();
        else setSyncTaskContextButtonSelectMode();

        if (!mGp.ui.syncHistoryAdapter.isShowCheckBox()) exitHistoryCab();
        else refreshHistoryCabTitle();

        refreshOptionMenu();
    }

    private void setUiDisabled() {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered");
        enableMainUi = false;

        if (!mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonNormalMode();
        else setSyncTaskContextButtonSelectMode();

        if (!mGp.ui.syncHistoryAdapter.isShowCheckBox()) exitHistoryCab();
        else refreshHistoryCabTitle();

        // phase30-review: the strip era hid the schedule container while
        // a sync ran; the CAB equivalent is leaving it
        if (mScheduleActionMode != null) exitScheduleCab();

        refreshOptionMenu();
    }

    private boolean isUiEnabled() {
        return enableMainUi;
    }

    // ---------------------------------------------------------------
    // phase31: host-side plumbing for the promoted full-screen
    // SyncTaskEditor (was a DialogFragment owning its own window).
    // ---------------------------------------------------------------

    private SyncTaskEditor mSyncTaskEditor = null;
    // phase31: an orientation/font change arrived while the editor was
    // open — the main screen must still honour it once the editor closes.
    private boolean mReloadScreenDeferredByEditor = false;

    private boolean isSyncTaskEditorOpen() {
        return mSyncTaskEditor != null && mSyncTaskEditor.isAdded();
    }

    /**
     * Marks the editor fragment as open and shows the container overlay.
     * Called from SyncTaskEditor.onAttach — the fragment notifies the
     * host because the container visibility, the action bar and the
     * window FLAG_SECURE are host-owned. Reference-guarded: exactly one
     * editor can occupy the container, and a replaced fragment must not
     * steal the successor's registration (no counter — the reference IS
     * the depth).
     */
    public void syncTaskEditorOpened(SyncTaskEditor editor) {
        if (mSyncTaskEditor == editor) return;
        mSyncTaskEditor = editor;
        View container = findViewById(R.id.sync_task_editor_container);
        if (container != null) container.setVisibility(View.VISIBLE);
        if (mActionBar != null) mActionBar.hide();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    /**
     * Re-applies the CURRENT editor registration to freshly inflated
     * views/windows. Needed whenever setContentView runs while a
     * retained editor is open: the editor's onAttach (registration)
     * can precede the view existing — a config-change relaunch
     * restores the retained fragment inside super.onCreate, before
     * setContentView inflates the GONE container. Without this, the
     * editor stays invisible while the window is FLAG_SECURE-black
     * (the registration set the flag but could not show the
     * container). Idempotent — a no-op when no editor is registered
     * or the container already shows it.
     */
    private void reapplySyncTaskEditorHostState() {
        if (!isSyncTaskEditorOpen()) return;
        View container = findViewById(R.id.sync_task_editor_container);
        if (container != null && container.getVisibility() != View.VISIBLE) {
            container.setVisibility(View.VISIBLE);
        }
        if (mActionBar != null) mActionBar.hide();
        // FLAG_SECURE/out-flag ordering is already paired by
        // opened/hidden; this path only runs for a live editor.
    }

    /**
     * Host-side unregister — from SyncTaskEditor.onDestroyView (OK, Cancel,
     * terminate-guard, activity teardown). Uses the reference to drop only
     * its OWN registration (a replaced fragment must not clear the NEW
     * one's flags).
     */
    public void syncTaskEditorHidden(SyncTaskEditor editor) {
        if (mSyncTaskEditor == editor) {
            mSyncTaskEditor = null;
            View container = findViewById(R.id.sync_task_editor_container);
            if (container != null) container.setVisibility(View.GONE);
            if (!isFinishing()) {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
            if (mActionBar != null && !isFinishing()) mActionBar.show();
            if (!isFinishing()) refreshOptionMenu();
            if (mReloadScreenDeferredByEditor && !isFinishing()) {
                mReloadScreenDeferredByEditor = false;
                reloadScreen(false);
            }
        }
    }

    final public void refreshOptionMenu() {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered");
//		if (Build.VERSION.SDK_INT>=11)
//			this.invalidateOptionsMenu();
        supportInvalidateOptionsMenu();
    }

    private void startSyncTask(ArrayList<SyncTaskItem> alp) {
        String[] task_name = new String[alp.size()];
        for (int i = 0; i < alp.size(); i++) task_name[i] = alp.get(i).getSyncTaskName();
        try {
            mSvcClient.aidlStartSpecificSyncTask(task_name);
//			mMainTabHost.setCurrentTab(2);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    private void syncThreadStarted() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        setUiDisabled();
        mGp.ui.progressSpinView.setVisibility(LinearLayout.VISIBLE);
//        mGp.ui.progressSpinView.setBackgroundColor(mGp.themeColorList.dialog_msg_background_color);
        mGp.ui.progressSpinView.bringToFront();
        mGp.ui.progressSpinSyncprof.setVisibility(TextView.VISIBLE);
        mGp.ui.progressSpinCancel.setText(getString(R.string.msgs_progress_spin_dlg_sync_cancel));
        mGp.ui.progressSpinCancel.setEnabled(true);
        // CANCELボタンの指定
        mGp.ui.progressSpinCancelListener = new OnClickListener() {
            public void onClick(View v) {
                NotifyEvent ntfy = new NotifyEvent(mContext);
                ntfy.setListener(new NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        try {
                            mSvcClient.aidlCancelSyncTask();
                        } catch (RemoteException e) {
                            e.printStackTrace();
                        }
//                        mGp.ui.progressSpinCancel.setText(getString(R.string.msgs_progress_dlg_canceling));
                        mGp.ui.progressSpinCancel.setEnabled(false);
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                mUtil.showCommonDialog(true, "W", getString(R.string.msgs_main_sync_cancel_confirm), "", ntfy);
            }
        };
        mGp.ui.progressSpinCancel.setOnClickListener(mGp.ui.progressSpinCancelListener);

        ScheduleUtil.setSchedulerInfo(mActivity, mGp, mUtil);

        LogUtil.flushLog(mContext, mGp);
    }

    private void syncThreadEnded() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        LogUtil.flushLog(mContext, mGp);

        mGp.ui.progressBarCancelListener = null;
        mGp.ui.progressBarImmedListener = null;
        mGp.ui.progressSpinCancelListener = null;
        mGp.ui.progressBarCancel.setOnClickListener(null);
        mGp.ui.progressSpinCancel.setOnClickListener(null);
        mGp.ui.progressBarImmed.setOnClickListener(null);

        mGp.ui.progressSpinView.setVisibility(LinearLayout.GONE);

        mGp.ui.syncHistoryAdapter.notifyDataSetChanged();

        setUiEnabled();
    }

    private ISvcCallback mSvcCallbackStub = new ISvcCallback.Stub() {
        @Override
        public void cbThreadStarted() throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    syncThreadStarted();
                }
            });
        }

        @Override
        public void cbThreadEnded() throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    syncThreadEnded();
                }
            });
        }

        @Override
        public void cbShowConfirmDialog(final String method, final String msg,
                                        final String pair_a_path, final long pair_a_length, final long pair_a_last_mod,
                                        final String pair_b_path, final long pair_b_length, final long pair_b_last_mod) throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    showConfirmDialog(method, msg, pair_a_path, pair_a_length, pair_a_last_mod, pair_b_path, pair_b_length, pair_b_last_mod);
                }
            });
        }

        @Override
        public void cbHideConfirmDialog() throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    hideConfirmDialog();
                }
            });
        }

        @Override
        public void cbWifiStatusChanged(String status, String ssid) throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    refreshOptionMenu();
                    if (mGp.ui.syncTaskAdapter.isShowCheckBox()) setSyncTaskContextButtonSelectMode();
                    else setSyncTaskContextButtonNormalMode();
                }
            });
        }

        @Override
        public void cbMediaStatusChanged() throws RemoteException {
            mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    refreshOptionMenu();
//                    mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                    mGp.ui.syncTaskAdapter.notifyDataSetChanged();
                }
            });
        }

    };

    private ISvcClient mSvcClient = null;

    private void openService(final NotifyEvent p_ntfy) {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        mGp.activityIsBackground=false;
        mSvcConnection = new ServiceConnection() {
            public void onServiceConnected(ComponentName arg0, IBinder service) {
                mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
                mSvcClient = ISvcClient.Stub.asInterface(service);
                p_ntfy.notifyToListener(true, null);
            }

            public void onServiceDisconnected(ComponentName name) {
                mSvcConnection = null;
                mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
            }
        };

        Intent intmsg = new Intent(mContext, SyncService.class);
        bindService(intmsg, mSvcConnection, BIND_AUTO_CREATE);
    }

    private void closeService() {

        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered, conn=" + mSvcConnection);

        if (mSvcConnection != null) {
//    		try {
//				if (mSvcClient!=null) mSvcClient.aidlStopService();
//			} catch (RemoteException e) {
//				e.printStackTrace();
//			}
            mSvcClient = null;
            try {
                unbindService(mSvcConnection);
            } catch (Exception e) {
                e.printStackTrace();
            }
            mSvcConnection = null;
//	    	Log.v("","close service");
        }
//        Intent intent = new Intent(this, SyncService.class);
//        stopService(intent);
    }

    final private void setCallbackListener() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        try {
            mSvcClient.setCallBack(mSvcCallbackStub);
        } catch (RemoteException e) {
            e.printStackTrace();
            mUtil.addDebugMsg(1, "E", "setCallbackListener error :" + e.toString());
        }
    }

    final private void unsetCallbackListener() {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        if (mSvcClient != null) {
            try {
                mSvcClient.removeCallBack(mSvcCallbackStub);
            } catch (RemoteException e) {
                e.printStackTrace();
                mUtil.addDebugMsg(1, "E", "unsetCallbackListener error :" + e.toString());
            }
        }
    }

    private void reshowDialogWindow() {
        if (mGp.ui.dialogWindowShowed) {
            syncThreadStarted();
            mGp.ui.progressSpinSyncprof.setText(mGp.ui.progressSpinSyncprofText);
            mGp.ui.progressSpinMsg.setText(mGp.ui.progressSpinMsgText);
            if (mGp.ui.confirmDialogShowed)
                showConfirmDialog(mGp.ui.confirmDialogMethod, mGp.ui.confirmDialogMessage,
                        mGp.ui.confirmDialogFilePathPairA, mGp.ui.confirmDialogFileLengthPairA, mGp.ui.confirmDialogFileLastModPairA,
                        mGp.ui.confirmDialogFilePathPairB, mGp.ui.confirmDialogFileLengthPairB, mGp.ui.confirmDialogFileLastModPairB);
        }
    }

    private void hideConfirmDialog() {
        mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
    }

    private void showConfirmDialog(final String method, final String msg,
                                   final String pair_a_path, final long pair_a_length, final long pair_a_last_mod,
                                   final String pair_b_path, final long pair_b_length, final long pair_b_last_mod) {
        // phase34: the CONFLICT_FILE arm was dead-commented since the
        // upstream TwoWaySync separation (98718704/9fa429da, 2019) —
        // revived for the per-task ASK conflict policy, but riding the
        // STANDARD override dialog (YES/NO/YESALL/NOALL map 1:1 onto
        // Overwrite / Don't copy / Overwrite all / Skip all) instead
        // of the old Pair-A/B picker whose UI vestiges
        // (confirmConflictView) stay retired.
        if (method.equals(SMBSYNC2_CONFIRM_REQUEST_CONFLICT_FILE)) {
            showConfirmDialogConflictFile(pair_a_path, pair_a_length, pair_a_last_mod,
                    pair_b_path, pair_b_length, pair_b_last_mod);
        } else {
            showConfirmDialogOverride(method, msg, pair_a_path);
        }

    }

    private void showConfirmDialogOverride(String method, String msg, String fp) {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        final int prog_view=mGp.ui.progressSpinView.getVisibility();
        mGp.ui.progressSpinView.setVisibility(ProgressBar.GONE);

        mGp.ui.confirmOverrideView.setVisibility(LinearLayout.VISIBLE);
        mGp.ui.confirmConflictView.setVisibility(LinearLayout.GONE);
        mGp.ui.confirmDialogShowed = true;
        mGp.ui.confirmDialogFilePathPairA = fp;
        mGp.ui.confirmDialogMethod = method;
        mGp.ui.confirmDialogMessage = msg;

        mGp.ui.confirmView.setVisibility(LinearLayout.VISIBLE);
        mGp.ui.confirmView.setBackgroundColor(mGp.themeColorList.text_background_color);
        mGp.ui.confirmView.bringToFront();
        String msg_text = "";
        if (method.equals(SMBSYNC2_CONFIRM_REQUEST_COPY)) {
            msg_text = String.format(getString(R.string.msgs_mirror_confirm_copy_confirm), fp);
        } else if (method.equals(SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE)) {
            msg_text = String.format(getString(R.string.msgs_mirror_confirm_delete_file_confirm), fp);
        } else if (method.equals(SMBSYNC2_CONFIRM_REQUEST_DELETE_DIR)) {
            msg_text = String.format(getString(R.string.msgs_mirror_confirm_delete_dir_confirm), fp);
        } else if (method.equals(SMBSYNC2_CONFIRM_REQUEST_MOVE)) {
            msg_text = String.format(getString(R.string.msgs_mirror_confirm_move_confirm), fp);
        } else if (method.equals(SMBSYNC2_CONFIRM_REQUEST_ARCHIVE_DATE_FROM_FILE)) {
            long fd=(new File(fp)).lastModified();
            String date_time= StringUtil.convDateTimeTo_YearMonthDayHourMinSec(fd);
            msg_text = String.format(getString(R.string.msgs_mirror_confirm_archive_date_time_from_file_confirm), date_time, fp);
        }
        mGp.ui.confirmMsg.setText(msg_text);

        // Yesボタンの指定
        mGp.ui.confirmYesListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_YES);
            }
        };
        mGp.ui.confirmYes.setOnClickListener(mGp.ui.confirmYesListener);
        // YesAllボタンの指定
        mGp.ui.confirmYesAllListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_YESALL);
            }
        };
        mGp.ui.confirmYesAll.setOnClickListener(mGp.ui.confirmYesAllListener);
        // Noボタンの指定
        mGp.ui.confirmNoListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_NO);
            }
        };
        mGp.ui.confirmNo.setOnClickListener(mGp.ui.confirmNoListener);
        // NoAllボタンの指定
        mGp.ui.confirmNoAllListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_NOALL);
            }
        };
        mGp.ui.confirmNoAll.setOnClickListener(mGp.ui.confirmNoAllListener);
        // Task cancelボタンの指定
        mGp.ui.confirmCancelListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_CANCEL);
            }
        };
        mGp.ui.confirmCancel.setOnClickListener(mGp.ui.confirmCancelListener);

        // phase34: the override dialog's four buttons carry YES/NO/
        // YESALL/NOALL labels from the layout; the CONFLICT leg needs
        // Overwrite / Don't copy / Overwrite all / Skip all. Relabel
        // per invocation and RESTORE the stock texts on every
        // non-conflict invocation (the buttons outlive this dialog).
        mGp.ui.confirmYes.setText(R.string.msgs_mirror_confirm_yes_btn);
        mGp.ui.confirmNo.setText(R.string.msgs_mirror_confirm_no_btn);
        mGp.ui.confirmYesAll.setText(R.string.msgs_mirror_confirm_yesall_btn);
        mGp.ui.confirmNoAll.setText(R.string.msgs_mirror_confirm_noall_btn);
    }

    /**
     * phase34: the per-task ASK conflict-policy dialog — built on the
     * stock override dialog (same wait/notify AIDL machinery, same
     * YES/NO/YESALL/NOALL replies) with conflict-specific wording.
     * YES/YESALL = overwrite the unsynced destination item,
     * NO/NOALL = leave it (skip the incoming file), CANCEL = abort
     * the sync task (syncThreadCtrl.setDisabled() in the engine leg).
     */
    private void showConfirmDialogConflictFile(final String pair_a_path, final long pair_a_length, final long pair_a_last_mod,
                                                final String pair_b_path, final long pair_b_length, final long pair_b_last_mod) {
        mUtil.addDebugMsg(1, "I", CommonUtilities.getExecutedMethodName() + " entered");
        final int prog_view=mGp.ui.progressSpinView.getVisibility();
        mGp.ui.progressSpinView.setVisibility(ProgressBar.GONE);

        mGp.ui.confirmOverrideView.setVisibility(LinearLayout.VISIBLE);
        mGp.ui.confirmConflictView.setVisibility(LinearLayout.GONE);
        mGp.ui.confirmDialogShowed = true;
        mGp.ui.confirmDialogFilePathPairA = pair_a_path;
        mGp.ui.confirmDialogFileLengthPairA = pair_a_length;
        mGp.ui.confirmDialogFileLastModPairA = pair_a_last_mod;
        mGp.ui.confirmDialogFilePathPairB = pair_b_path;
        mGp.ui.confirmDialogFileLengthPairB = pair_b_length;
        mGp.ui.confirmDialogFileLastModPairB = pair_b_last_mod;
        mGp.ui.confirmDialogMethod = SMBSYNC2_CONFIRM_REQUEST_CONFLICT_FILE;
        mGp.ui.confirmDialogMessage = "";

        mGp.ui.confirmView.setVisibility(LinearLayout.VISIBLE);
        mGp.ui.confirmView.setBackgroundColor(mGp.themeColorList.text_background_color);
        mGp.ui.confirmView.bringToFront();

        String msg_text = getString(R.string.msgs_mirror_confirm_conflict_title)
                + "\n\n"
                + String.format(getString(R.string.msgs_mirror_confirm_conflict_body), pair_a_path, pair_b_path);
        mGp.ui.confirmMsg.setText(msg_text);

        // phase34: relabel the shared four-button row for this leg
        // (restored to stock by showConfirmDialogOverride on its next
        // invocation — the buttons outlive any single dialog).
        mGp.ui.confirmYes.setText(R.string.msgs_mirror_confirm_conflict_btn_overwrite);
        mGp.ui.confirmNo.setText(R.string.msgs_mirror_confirm_conflict_btn_keep);
        mGp.ui.confirmYesAll.setText(R.string.msgs_mirror_confirm_conflict_btn_overwrite_all);
        mGp.ui.confirmNoAll.setText(R.string.msgs_mirror_confirm_conflict_btn_keep_all);

        // Same listener wiring as the override leg (YES/NO/YESALL/
        // NOALL/CANCEL into the generic AIDL reply) — only the labels
        // differ, so duplicate the override listeners verbatim.
        mGp.ui.confirmYesListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_YES);
            }
        };
        mGp.ui.confirmYes.setOnClickListener(mGp.ui.confirmYesListener);
        mGp.ui.confirmYesAllListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_YESALL);
            }
        };
        mGp.ui.confirmYesAll.setOnClickListener(mGp.ui.confirmYesAllListener);
        mGp.ui.confirmNoListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_NO);
            }
        };
        mGp.ui.confirmNo.setOnClickListener(mGp.ui.confirmNoListener);
        mGp.ui.confirmNoAllListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_NOALL);
            }
        };
        mGp.ui.confirmNoAll.setOnClickListener(mGp.ui.confirmNoAllListener);
        mGp.ui.confirmCancelListener = new OnClickListener() {
            public void onClick(View v) {
                mGp.ui.confirmView.setVisibility(LinearLayout.GONE);
                mGp.ui.progressSpinView.setVisibility(prog_view);
                sendConfirmResponse(mGp, mSvcClient, SMBSYNC2_CONFIRM_RESP_CANCEL);
            }
        };
        mGp.ui.confirmCancel.setOnClickListener(mGp.ui.confirmCancelListener);
    }

    static public void sendConfirmResponse(GlobalParameters gp, ISvcClient sc, int response) {
        gp.ui.confirmDialogShowed = false;
        try {
            sc.aidlConfirmReply(response);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        gp.ui.confirmYesListener = null;
        gp.ui.confirmYesAllListener = null;
        gp.ui.confirmNoListener = null;
        gp.ui.confirmNoAllListener = null;
        gp.ui.confirmCancelListener = null;
        gp.ui.confirmCancel.setOnClickListener(null);
        gp.ui.confirmYes.setOnClickListener(null);
        gp.ui.confirmYesAll.setOnClickListener(null);
        gp.ui.confirmNo.setOnClickListener(null);
        gp.ui.confirmNoAll.setOnClickListener(null);

        gp.ui.confirmDialogConflictButtonSelectAListener = null;
        gp.ui.confirmDialogConflictButtonSelectBListener = null;
        gp.ui.confirmDialogConflictButtonSyncIgnoreFileListener = null;
        gp.ui.confirmDialogConflictButtonCancelSyncTaskListener = null;

    }

    final private boolean checkJcifsOptionChanged() {
        boolean changed = false;

        String  prevSmbLmCompatibility = mGp.settingsSmbLmCompatibility,
                prevSmbUseExtendedSecurity = mGp.settingsSmbUseExtendedSecurity;
        String p_response_timeout=mGp.settingsSmbClientResponseTimeout;
        String p_disable_plain_text_passwords=mGp.settingsSmbDisablePlainTextPasswords;

        mGp.initJcifsOption(mContext);

        if (!mGp.settingsSmbLmCompatibility.equals(prevSmbLmCompatibility)) changed = true;
        else if (!mGp.settingsSmbUseExtendedSecurity.equals(prevSmbUseExtendedSecurity)) changed = true;
        else if (!mGp.settingsSmbClientResponseTimeout.equals(p_response_timeout)) changed = true;
        else if (!mGp.settingsSmbDisablePlainTextPasswords.equals(p_disable_plain_text_passwords)) changed = true;

        if (changed) {
            listSettingsOption();
            NotifyEvent ntfy=new NotifyEvent(mContext);
            ntfy.setListener(new NotifyEventListener() {
                @Override
                public void positiveResponse(Context context, Object[] objects) {
                    mUtil.flushLog();
//                    Intent in_act = new Intent(context, ActivityMain.class);
//                    int pi_id = R.string.app_name;
//                    PendingIntent pi = PendingIntent.getActivity(context, pi_id, in_act, PendingIntent.FLAG_CANCEL_CURRENT);
//                    AlarmManager am = (AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
//                    am.set(AlarmManager.RTC, System.currentTimeMillis() + 100, pi);
//                    Runtime.getRuntime().exit(0);
                    mGp.settingExitClean=true;
                    finish();
                }
                @Override
                public void negativeResponse(Context context, Object[] objects) {
                    mGp.settingExitClean=true;
                }
            });
            mUtil.showCommonDialog(true, "W",
                    mContext.getString(R.string.msgs_smbsync_main_settings_jcifs_changed_restart), "", ntfy);
        }

        return changed;
    }

    //will trigger prompt to restart app if language changed by user or when import settings with a new language
    //when language is changed by user or import settings, ActivityMain onActivityResult() -> reloadSettingParms() -> mGp.loadSettingsParms() refreshes settingScreenThemeLanguageValue
    //reloadSettingParms() -> checkThemeLanguageChanged() triggers prompt to restart if language changed
    final private boolean checkThemeLanguageChanged() {
        boolean changed = false;

        if (!mGp.settingScreenThemeLanguageValue.equals(mGp.onStartSettingScreenThemeLanguageValue)) {
            changed = true;
            mGp.onStartSettingScreenThemeLanguageValue = mGp.settingScreenThemeLanguageValue;//do not prompt again to restart if it is cancelled, apply language on next restart
        }
        return changed;
    }

    private void saveTaskData() {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered");

        if (!isTaskTermination) {
            if (!isTaskDataExisted() || mGp.ui.syncMessageListAdapter.resetDataChanged()) {
            }
        }
    }

    private String printStackTraceElement(StackTraceElement[] ste) {
        String st_msg = "";
        for (int i = 0; i < ste.length; i++) {
            st_msg += "\n at " + ste[i].getClassName() + "." +
                    ste[i].getMethodName() + "(" + ste[i].getFileName() +
                    ":" + ste[i].getLineNumber() + ")";
        }
        return st_msg;
    }

    private void restoreTaskData() {
        mUtil.addDebugMsg(2, "I", CommonUtilities.getExecutedMethodName() + " entered");
        File lf = new File(mGp.applicationRootDirectory + "/" + SMBSYNC2_SERIALIZABLE_FILE_NAME);
        if (lf.exists()) {
        }
    }

    private boolean isTaskDataExisted() {
        File lf = new File(getFilesDir() + "/" + SMBSYNC2_SERIALIZABLE_FILE_NAME);
        return lf.exists();
    }

    private void deleteTaskData() {
        File lf =
                new File(mGp.applicationRootDirectory + "/" + SMBSYNC2_SERIALIZABLE_FILE_NAME);
        if (lf.exists()) {
            lf.delete();
            mUtil.addDebugMsg(1, "I", "RestartData was delete.");
        }
    }

    /*
     * A class, that can be used as a TouchListener on any view (e.g. a Button).
     * It cyclically runs a clickListener, emulating keyboard-like behaviour. First
     * click is fired immediately, next one after the initialDelay, and subsequent
     * ones after the repeatDelay.
     *
     * Android default onLongClick can be returned by int ViewConfiguration.getLongPressTimeout() : 500 msec default
     * Interval is scheduled after the onClick completes, so it has to run fast.
     * If it runs slow, it does not generate skipped onClicks. Can be rewritten to
     * achieve this.
     */
    final static private int ANDROID_LONG_PRESS_TIMEOUT = 500;
    final static private int DEFAULT_LONG_PRESS_REPEAT_INTERVAL = 100;
    private class RepeatListener implements View.OnTouchListener {

        private Handler handler = new Handler();

        private final int mLongPressTimeout;
        private final int mRepeatInterval;
        private final boolean mConsumeEvent;
        private final OnClickListener mClickListener;
        private View mTouchedView;
//      private Rect mRect; // Variable to hold the bounds of the view rectangle

        private Runnable handlerRunnable = new Runnable() {
            @Override
            public void run() {
//                mUtil.addDebugMsg(1, "I", "runnable enterd, enabled="+mTouchedView.isEnabled());
                if (mTouchedView.isEnabled()) {
                    handler.postDelayed(this, mRepeatInterval);
                    mClickListener.onClick(mTouchedView);
                } else {
                    //view was disabled by the clickListener: remove the callback
                    //mUtil.addDebugMsg(2, "I", "runnable cancelled by View Removed");
                    handler.removeCallbacks(handlerRunnable);
                    mTouchedView.setPressed(false);
                    mTouchedView = null;
                }
                //mUtil.addDebugMsg(2, "I", "runnable running");
            }
        };

        /**
         * @param initialDelay The interval after first click event
         * @param repeatDelay The interval after second and subsequent click
         *        events (100 msec recommended)
         * @param clickListener The OnClickListener, that will be called
         *        periodically
         * @param consumeEvent: return value after touch event used
         *        set to false to be able to use the event by other methods directly by caller listener or to pass to parent view if needed
         * [@param] speedIncrementDelay: Optional, not implemented here
         *         delay after which the speed is even more incremented
         *         by default we will increment the speed by a 3x factor
         *         set to 0 to disable
         */
        public RepeatListener(int initialDelay, int repeatDelay, boolean consumeEvent, OnClickListener clickListener) {
            if (clickListener == null)
                throw new IllegalArgumentException("null runnable");
            if (initialDelay < 0 || repeatDelay < 0)
                throw new IllegalArgumentException("negative interval");

            mLongPressTimeout = initialDelay;
            mRepeatInterval = repeatDelay;
            mClickListener = clickListener;
            mConsumeEvent = consumeEvent;
        }

        public boolean onTouch(View view, MotionEvent motionEvent) {
            switch (motionEvent.getAction()) {
                case MotionEvent.ACTION_DOWN:
//                    mUtil.addDebugMsg(1, "I", "runnable cancelled by ACTION_DOWN");
                    handler.removeCallbacks(handlerRunnable);
                    handler.postDelayed(handlerRunnable, mLongPressTimeout);
                    mTouchedView = view;
                    mTouchedView.setPressed(true);
                    mClickListener.onClick(view);
                    return mConsumeEvent;
                case MotionEvent.ACTION_MOVE:
                    break;
                case MotionEvent.ACTION_CANCEL:
//                    mUtil.addDebugMsg(1, "I", "runnable cancelled by ACTION_CANCEL");
                case MotionEvent.ACTION_UP:
//                    mUtil.addDebugMsg(1, "I", "runnable cancelled by Finger UP");
                    handler.removeCallbacks(handlerRunnable);
                    mTouchedView.setPressed(false);
                    mTouchedView = null;
                    return mConsumeEvent;
            }
            return false;
        }
    }

}

//class ActivityDataHolder implements Serializable {
//    private static final long serialVersionUID = 1L;
//}
