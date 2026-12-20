package com.sentaroh.android.Utilities.Dialog;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Window;
import android.view.WindowManager;

import androidx.activity.ComponentDialog;
import androidx.compose.ui.platform.ComposeView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.sentaroh.android.SMBSync2.GlobalParameters;
import com.sentaroh.android.SMBSync2.GlobalWorkArea;
import com.sentaroh.android.SMBSync2.compose.ProgressDialogHost;
import com.sentaroh.android.SMBSync2.compose.ProgressDialogListener;
import com.sentaroh.android.SMBSync2.compose.Smbsync2ThemeSetting;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.smbsync2.ui.dialog.ProgressDialogController;

/**
 * Source port of the Utilities-1.0.19 aar's ProgressBarDialogFragment
 * (phase20 Stage D dialog cluster): the progress-bar dialog (title,
 * message, cancel button) used from ActivityMain and surviving aar
 * bytecode alike. Recovered from the pre-strip aar bytecode (CFR +
 * javap -c; census at .opencode/plans/v2/notes/phase20-census.md).
 * Support-era parents become androidx.fragment.app per the phase20
 * standing rule.
 *
 * The updateMsgText(String)/updateProgress(int) descriptors are
 * invoked by SURVIVING aar bytecode (ZipUtil — 2 sites) — member-diff
 * verified.
 *
 * phase50: dialog content is now Compose (progressDialogScreen via the
 * shared smbsync2DialogCard) hosted in this DialogFragment's own
 * ComponentDialog window; the retired progress_bar_dlg_fragment.xml
 * layout is gone. The fragment keeps the lifecycle / arguments /
 * NotifyEvent / onCancel parity and the update descriptors above so
 * ZipUtil and the DialogClusterConstantsTest pins stay intact.
 *
 * Upstream quirks FROZEN verbatim (census quirk 4):
 * - the Bundle keys are the UPSTREAM TYPOS "cacelTitleInit"/
 *   "cacelTitlePressed" (round-trip inside this class only; pinned
 *   by DialogClusterConstantsTest);
 * - the BUG-19917 workaround key is written on empty outState and
 *   pinned by the same test;
 * - terminateRequired defaults TRUE (self-cancel unless showDialog
 *   was used).
 */
public class ProgressBarDialogFragment extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "ProgressBarDialogFragment";
    private Dialog mDialog = null;
    private boolean mTerminateRequired = true;
    private ProgressBarDialogFragment mFragment = null;
    private boolean mDialogCancellable = true;
    private String mDialogTitle = "";
    private String mDialogMsgText = "";
    private String mDialogCanTitleInit = "";
    private String mDialogCanTitlePressed = "";
    private int mDialogProgress = 0;
    private boolean mDialogCancelBtnEnabled = true;
    private boolean mResultSent = false;
    private Handler mUiHandler = new Handler();
    private NotifyEvent mNotifyEvent = null;
    private ProgressDialogController mController = null;

    public static ProgressBarDialogFragment newInstance(String title, String msgtext,
            String cancelTitleInit, String cancelTitlePressed) {
        ProgressBarDialogFragment frag = new ProgressBarDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("title", title);
        bundle.putString("msgtext", msgtext);
        bundle.putString("cacelTitleInit", cancelTitleInit);
        bundle.putString("cacelTitlePressed", cancelTitlePressed);
        frag.setArguments(bundle);
        return frag;
    }

    public void setNotifyEvent(NotifyEvent ntfy) {
        this.mNotifyEvent = ntfy;
    }

    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (outState.isEmpty()) {
            outState.putBoolean("WORKAROUND_FOR_BUG_19917_KEY", true);
        }
    }

    public final void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.mFragment = this;
        if (!this.mTerminateRequired) {
            Bundle bd = this.getArguments();
            this.setRetainInstance(true);
            this.mDialogTitle = bd.getString("title");
            this.mDialogMsgText = bd.getString("msgtext");
            this.mDialogCanTitleInit = bd.getString("cacelTitleInit");
            this.mDialogCanTitlePressed = bd.getString("cacelTitlePressed");
            this.mController = new ProgressDialogController(
                    this.mDialogTitle, this.mDialogMsgText, this.mDialogCanTitleInit);
        }
    }

    public final void onAttach(Activity activity) {
        super.onAttach(activity);
    }

    public final void onDetach() {
        super.onDetach();
    }

    public final void onStart() {
        super.onStart();
        if (this.mTerminateRequired) {
            this.mDialog.cancel();
        }
    }

    public final void onStop() {
        super.onStop();
    }

    public void onDestroyView() {
        if (this.getDialog() != null && this.getRetainInstance()) {
            this.getDialog().setDismissMessage(null);
        }
        super.onDestroyView();
    }

    public void onCancel(DialogInterface di) {
        if (!this.mTerminateRequired) {
            handleCancel();
        }
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        super.onDismiss(di);
    }

    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Activity activity = this.getActivity();
        ComponentDialog dialog = new ComponentDialog(activity,
                ThemeUtil.getAppTheme(activity));
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(this.mDialogCancellable);
        dialog.setCanceledOnTouchOutside(false);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        this.mDialog = dialog;
        if (!this.mTerminateRequired) {
            this.initViewWidget();
        }
        return this.mDialog;
    }

    private void initViewWidget() {
        Activity activity = this.getActivity();
        if (activity == null || this.mDialog == null) {
            return;
        }
        GlobalParameters gp = GlobalWorkArea.getGlobalParameters(activity);
        if (this.mController == null) {
            this.mController = new ProgressDialogController(
                    this.mDialogTitle, this.mDialogMsgText, this.mDialogCanTitleInit);
        }
        ComposeView composeView = ProgressDialogHost.createView(
                activity,
                this.mController,
                Smbsync2ThemeSetting.discriminator(gp.settingScreenTheme),
                gp.settingUseDynamicColor,
                new ProgressDialogListener() {
                    @Override
                    public void onCancel() {
                        handleCancel();
                    }
                });
        this.mDialog.setContentView(composeView);
    }

    private void handleCancel() {
        if (this.mResultSent) {
            return;
        }
        this.mResultSent = true;
        this.mDialogCancelBtnEnabled = false;
        if (this.mController != null) {
            this.mController.cancelPressed(this.mDialogCanTitlePressed);
        }
        if (this.mNotifyEvent != null) {
            this.mNotifyEvent.notifyToListener(false,
                    new Object[]{this.mFragment});
        }
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy,
            boolean cancellable) {
        this.mTerminateRequired = false;
        this.mNotifyEvent = ntfy;
        this.mDialogCancellable = cancellable;
        this.mResultSent = false;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }

    public void updateMsgText(final String msgtext) {
        if (this.mUiHandler != null) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    ProgressBarDialogFragment.this.mDialogMsgText = msgtext;
                    if (ProgressBarDialogFragment.this.mController != null) {
                        ProgressBarDialogFragment.this.mController.updateMessage(msgtext);
                    }
                }
            });
        }
    }

    public void updateProgress(final int progress) {
        if (this.mUiHandler != null) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    ProgressBarDialogFragment.this.mDialogProgress = progress;
                    if (ProgressBarDialogFragment.this.mController != null) {
                        ProgressBarDialogFragment.this.mController.updateProgress(progress);
                    }
                }
            });
        }
    }
}
