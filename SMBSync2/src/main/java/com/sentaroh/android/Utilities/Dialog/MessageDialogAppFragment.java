package com.sentaroh.android.Utilities.Dialog;

import android.app.Activity;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.app.FragmentManager;
import android.app.FragmentTransaction;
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
 * Source port of the Utilities-1.0.19 aar's MessageDialogAppFragment
 * (phase20 Stage D dialog cluster): the message dialog variant for
 * FRAMEWORK-FragmentManager hosts. Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md).
 *
 * The FRAMEWORK android.app.DialogFragment parent is KEPT AS-IS (the
 * phase20 standing rule mirroring phase18's android.preference rule):
 * javap-verified the aar class extends android.app.DialogFragment,
 * and its 3 app hosts are framework-FragmentManager activities
 * (ActivitySettings extends PreferenceActivity; ShortcutAutoSync/
 * ActivityIntentHandler call getFragmentManager()). Reparenting to
 * androidx would change which host managers accept the fragment — a
 * phase30/32 decision, never a port rider. The parent pin is enforced
 * by DialogClusterConstantsTest.
 *
 * phase38f: dialog content is Compose (MessageDialogScreen.kt), hosted
 * in a ComponentDialog window returned by this framework DialogFragment;
 * the framework-parent pin and argument-key surface are unchanged.
 *
 * Resources resolve through the app R table (aar-namespace transitive
 * table retired with the aar at phase24).
 *
 * Upstream quirks FROZEN verbatim: no button-text bundle keys in
 * newInstance (unlike the support twin); the BUG-19917 workaround key;
 * terminateRequired-defaults-true self-cancel; the APPLICATION_TAG
 * string is the WRONG class name ("MessageDialogFragment", no "App"
 * — aar bytecode ldc, javap-verified; observable logcat surface,
 * kept verbatim).
 */
public class MessageDialogAppFragment extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "MessageDialogFragment";
    private Dialog mDialog = null;
    private MessageDialogAppFragment mFragment = null;
    private boolean terminateRequired = true;
    private String mDialogTitleType = "";
    private String mDialogTitle = "";
    private String mDialogMsgText = "";
    private boolean mDialogTypeNegative = false;
    private NotifyEvent mNotifyEvent = null;
    private boolean mResultSent = false;

    public static MessageDialogAppFragment newInstance(boolean negative, String type,
            String title, String msgtext) {
        MessageDialogAppFragment frag = new MessageDialogAppFragment();
        Bundle bundle = new Bundle();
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
                    MessageDialogAppFragment.this.mDialog.hide();
                    MessageDialogAppFragment.this.initViewWidget();
                    MessageDialogAppFragment.this.mDialog.onContentChanged();
                    MessageDialogAppFragment.this.mDialog.show();
                }
            });
        }
    }

    private void initViewWidget() {
        Activity activity = this.getActivity();
        if (activity == null || this.mDialog == null) {
            return;
        }
        GlobalParameters gp = GlobalWorkArea.getGlobalParameters(activity);
        MessageDialogLabels labels = MessageDialogLabels.fromContext(activity);
        MessageDialogUiState state = MessageDialogUiStateMapper.buildAppDialogState(
                this.mDialogTypeNegative,
                this.mDialogTitleType,
                this.mDialogTitle,
                this.mDialogMsgText,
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
