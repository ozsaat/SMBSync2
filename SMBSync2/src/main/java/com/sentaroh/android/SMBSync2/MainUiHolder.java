package com.sentaroh.android.SMBSync2;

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
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * phase37: Activity-owned holder peeled out of GlobalParameters
 * (widget/adapter/listener fields). The holder is reached through
 * gp.ui; ActivityMain populates the view/adapter fields in onCreate /
 * createTabView and releases them in onDestroy via
 * clearActivityReferences(), so widget/listener references no longer
 * stay rooted in the process-wide GP singleton after the Activity dies.
 *
 * Java (not Kotlin) by necessity: AdapterScheduleList is a
 * package-private Java class, and a public Kotlin property cannot
 * expose a package-private type.
 *
 * Schedule status text and in-app dialog/progress text remain on the
 * holder because ScheduleUtil / SyncThread write them next to the
 * corresponding view references.
 */
public class MainUiHolder {
    public Handler uiHandler = null;

    public boolean freezeMessageViewScroll = false;

    public AdapterSyncMessage syncMessageListAdapter = null;

    public ListView syncMessageListView = null;

    public boolean messageListViewMoveToBottomRequired = false;

    public Runnable messageListChangedCallback = null;

    public AdapterSyncHistory syncHistoryAdapter = null;

    public ListView syncHistoryListView = null;

    public AdapterScheduleList syncScheduleAdapter = null;

    public ListView syncScheduleListView = null;

    public TextView syncScheduleMessage = null;

    public AdapterSyncTask syncTaskAdapter = null;

    public ListView syncTaskListView = null;

    public TextView syncTaskEmptyMessage = null;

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

    public View.OnClickListener confirmCancelListener = null;

    public Button confirmYes = null;

    public View.OnClickListener confirmYesListener = null;

    public Button confirmNo = null;

    public View.OnClickListener confirmNoListener = null;

    public Button confirmYesAll = null;

    public View.OnClickListener confirmYesAllListener = null;

    public Button confirmNoAll = null;

    public View.OnClickListener confirmNoAllListener = null;

    public TextView confirmDialogConflictFilePathA = null;

    public TextView confirmDialogConflictFileLengthA = null;

    public TextView confirmDialogConflictFileLastModA = null;

    public TextView confirmDialogConflictFilePathB = null;

    public TextView confirmDialogConflictFileLengthB = null;

    public TextView confirmDialogConflictFileLastModB = null;

    public Button confirmDialogConflictButtonSelectA = null;

    public View.OnClickListener confirmDialogConflictButtonSelectAListener = null;

    public Button confirmDialogConflictButtonSelectB = null;

    public View.OnClickListener confirmDialogConflictButtonSelectBListener = null;

    public Button confirmDialogConflictButtonSyncIgnoreFile = null;

    public View.OnClickListener confirmDialogConflictButtonSyncIgnoreFileListener = null;

    public Button confirmDialogConflictButtonCancelSyncTask = null;

    public View.OnClickListener confirmDialogConflictButtonCancelSyncTaskListener = null;

    public LinearLayout progressBarView = null;

    public TextView progressBarMsg = null;

    public ProgressBar progressBarPb = null;

    public Button progressBarCancel = null;

    public View.OnClickListener progressBarCancelListener = null;

    public Button progressBarImmed = null;

    public View.OnClickListener progressBarImmedListener = null;

    public LinearLayout progressSpinView = null;

    public TextView progressSpinSyncprof = null;

    public TextView progressSpinMsg = null;

    public Button progressSpinCancel = null;

    public View.OnClickListener progressSpinCancelListener = null;

    public void clearActivityReferences() {
        syncMessageListAdapter = null;
        syncMessageListView = null;
        messageListChangedCallback = null;
        syncHistoryAdapter = null;
        syncHistoryListView = null;
        syncScheduleAdapter = null;
        syncScheduleListView = null;
        syncScheduleMessage = null;
        syncTaskAdapter = null;
        syncTaskListView = null;
        syncTaskEmptyMessage = null;
        scheduleInfoView = null;
        scheduleErrorView = null;
        confirmView = null;
        confirmOverrideView = null;
        confirmConflictView = null;
        confirmMsg = null;
        confirmCancel = null;
        confirmCancelListener = null;
        confirmYes = null;
        confirmYesListener = null;
        confirmNo = null;
        confirmNoListener = null;
        confirmYesAll = null;
        confirmYesAllListener = null;
        confirmNoAll = null;
        confirmNoAllListener = null;
        confirmDialogConflictFilePathA = null;
        confirmDialogConflictFileLengthA = null;
        confirmDialogConflictFileLastModA = null;
        confirmDialogConflictFilePathB = null;
        confirmDialogConflictFileLengthB = null;
        confirmDialogConflictFileLastModB = null;
        confirmDialogConflictButtonSelectA = null;
        confirmDialogConflictButtonSelectAListener = null;
        confirmDialogConflictButtonSelectB = null;
        confirmDialogConflictButtonSelectBListener = null;
        confirmDialogConflictButtonSyncIgnoreFile = null;
        confirmDialogConflictButtonSyncIgnoreFileListener = null;
        confirmDialogConflictButtonCancelSyncTask = null;
        confirmDialogConflictButtonCancelSyncTaskListener = null;
        progressBarView = null;
        progressBarMsg = null;
        progressBarPb = null;
        progressBarCancel = null;
        progressBarCancelListener = null;
        progressBarImmed = null;
        progressBarImmedListener = null;
        progressSpinView = null;
        progressSpinSyncprof = null;
        progressSpinMsg = null;
        progressSpinCancel = null;
        progressSpinCancelListener = null;
    }
}
