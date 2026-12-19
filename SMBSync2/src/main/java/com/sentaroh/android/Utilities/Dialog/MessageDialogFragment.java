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
import com.sentaroh.android.SMBSync2.compose.MessageDialogHost;
import com.sentaroh.android.SMBSync2.compose.MessageDialogListener;
import com.sentaroh.android.SMBSync2.compose.Smbsync2ThemeSetting;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.smbsync2.ui.dialog.MessageDialogLabels;
import com.sentaroh.smbsync2.ui.dialog.MessageDialogUiState;
import com.sentaroh.smbsync2.ui.dialog.MessageDialogUiStateMapper;

/**
 * Source port of the Utilities-1.0.19 aar's MessageDialogFragment
 * (phase20 Stage D dialog cluster): the message dialog driven from
 * androidx.FragmentManager hosts (the ~150 dialog-spawn family's
 * common confirm surface). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at .opencode/plans/v2/notes/phase20-census.md).
 * Support-era parents become androidx.fragment.app per the phase20
 * standing rule.
 *
 * phase38f: the dialog content is now Compose (Material3 alert-dialog
 * styling in MessageDialogScreen.kt) hosted in a ComponentDialog window
 * provided by this DialogFragment. The fragment still owns the lifecycle
 * / arguments / NotifyEvent / onCancel parity; the ComposeView lives in
 * the fragment's own window (single window — the M3 AlertDialog wrapper
 * would stack a second dialog window). Raw-Dialog FLAG_SECURE password/
 * export/log dialogs are untouched.
 *
 * Resources (dialog_* icons) live in app res since phase19. The retired
 * common_dialog layout was the legacy XML body; phase38f replaced it
 * with MessageDialogUiState/Mapper + MessageDialogScreen.
 *
 * Upstream quirks FROZEN verbatim (census quirk list):
 * - the BUG-19917 empty-bundle workaround key written on empty outState;
 * - terminateRequired defaults TRUE: a fragment instance added without
 *   going through showDialog() cancels itself at onStart (defensive
 *   upstream pattern; the app always constructs via newInstance +
 *   showDialog);
 * - the WORKAROUND key + argument keys ("type"/"title"/"msgtext"/
 *   "negative"/"button_text_ok"/"button_text_cancel") pinned by
 *   DialogClusterConstantsTest.
 */
public class MessageDialogFragment extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "MessageDialogFragment";
    private Dialog mDialog = null;
    private MessageDialogFragment mFragment = null;
    private boolean terminateRequired = true;
    private String mDialogTitleType = "";
    private String mDialogTitle = "";
    private String mDialogMsgText = "";
    private String mDialogButtonTextOk = "";
    private String mDialogButtonTextCancel = "";
    private boolean mDialogTypeNegative = false;
    private NotifyEvent mNotifyEvent = null;
    private int mMessageTextColor = -1;
    private boolean mResultSent = false;

    public static MessageDialogFragment newInstance(boolean negative, String type,
            String title, String msgtext) {
        MessageDialogFragment frag = new MessageDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("button_text_ok", "");
        bundle.putString("button_text_cancel", "");
        if (title != null) {
            bundle.putString("title", title);
        } else {
            bundle.putString("title", "");
        }
        if (msgtext != null) {
            bundle.putString("msgtext", msgtext);
        } else {
            bundle.putString("msgtext", "");
        }
        bundle.putString("type", type);
        bundle.putBoolean("negative", negative);
        frag.setArguments(bundle);
        return frag;
    }

    public static MessageDialogFragment newInstance(boolean negative, String type,
            String title, String msgtext, String button_text_ok,
            String button_text_cancel) {
        MessageDialogFragment frag = new MessageDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("button_text_ok", button_text_ok);
        bundle.putString("button_text_cancel", button_text_cancel);
        if (title != null) {
            bundle.putString("title", title);
        } else {
            bundle.putString("title", "");
        }
        if (msgtext != null) {
            bundle.putString("msgtext", msgtext);
        } else {
            bundle.putString("msgtext", "");
        }
        bundle.putString("type", type);
        bundle.putBoolean("negative", negative);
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
        this.reInitViewWidget();
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!this.terminateRequired) {
            Bundle bd = this.getArguments();
            this.setRetainInstance(true);
            this.mDialogTitleType = bd.getString("type");
            this.mDialogTitle = bd.getString("title");
            this.mDialogMsgText = bd.getString("msgtext");
            this.mDialogTypeNegative = bd.getBoolean("negative");
            this.mDialogButtonTextOk = bd.getString("button_text_ok", "");
            this.mDialogButtonTextCancel = bd.getString("button_text_cancel", "");
        }
        this.mFragment = this;
    }

    public final void onAttach(Activity activity) {
        super.onAttach(activity);
    }

    public final void onDetach() {
        super.onDetach();
    }

    public final void onStart() {
        super.onStart();
        if (this.terminateRequired) {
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
        if (!this.terminateRequired) {
            if (this.mDialogTypeNegative) {
                handleNegative();
            } else {
                handlePositive();
            }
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
        dialog.setCanceledOnTouchOutside(false);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        this.mDialog = dialog;
        if (!this.terminateRequired) {
            this.initViewWidget();
        }
        return this.mDialog;
    }

    private void reInitViewWidget() {
        if (!this.terminateRequired) {
            Handler hndl = new Handler();
            hndl.post(new Runnable() {
                @Override
                public void run() {
                    MessageDialogFragment.this.mDialog.hide();
                    MessageDialogFragment.this.initViewWidget();
                    MessageDialogFragment.this.mDialog.onContentChanged();
                    MessageDialogFragment.this.mDialog.show();
                }
            });
        }
    }

    public void setMessageTextColor(int color) {
        this.mMessageTextColor = color;
    }

    private void initViewWidget() {
        Activity activity = this.getActivity();
        if (activity == null || this.mDialog == null) {
            return;
        }
        GlobalParameters gp = GlobalWorkArea.getGlobalParameters(activity);
        MessageDialogLabels labels = MessageDialogLabels.fromContext(activity);
        MessageDialogUiState state = MessageDialogUiStateMapper.buildSupportDialogState(
                this.mDialogTypeNegative,
                this.mDialogTitleType,
                this.mDialogTitle,
                this.mDialogMsgText,
                this.mDialogButtonTextOk,
                this.mDialogButtonTextCancel,
                this.mMessageTextColor >= 0 ? Integer.valueOf(this.mMessageTextColor) : null,
                labels);
        ComposeView composeView = MessageDialogHost.createView(
                activity,
                state,
                Smbsync2ThemeSetting.discriminator(gp.settingScreenTheme),
                gp.settingUseDynamicColor,
                new MessageDialogListener() {
                    @Override
                    public void onConfirm() {
                        handlePositive();
                    }

                    @Override
                    public void onDismiss() {
                        handleNegative();
                    }
                });
        this.mDialog.setContentView(composeView);
    }

    private void handlePositive() {
        if (this.mResultSent) {
            return;
        }
        this.mResultSent = true;
        this.mFragment.dismissAllowingStateLoss();
        if (this.mNotifyEvent != null) {
            this.mNotifyEvent.notifyToListener(true, null);
        }
    }

    private void handleNegative() {
        if (this.mResultSent) {
            return;
        }
        this.mResultSent = true;
        this.mFragment.dismissAllowingStateLoss();
        if (this.mNotifyEvent != null) {
            this.mNotifyEvent.notifyToListener(false, null);
        }
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy) {
        this.terminateRequired = false;
        this.mNotifyEvent = ntfy;
        this.mResultSent = false;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }
}
