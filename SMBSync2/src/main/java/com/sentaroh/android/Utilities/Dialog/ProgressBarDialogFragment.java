package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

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
 * verified. Resources (progress_bar_dlg_fragment layout) live in app
 * res since phase19 under the same name (com.sentaroh.android
 * .Utilities.R transitive table).
 *
 * Upstream quirks FROZEN verbatim (census quirk 4):
 * - the Bundle keys are the UPSTREAM TYPOS "cacelTitleInit"/
 *   "cacelTitlePressed" (round-trip inside this class only; pinned
 *   by DialogClusterConstantsTest);
 * - reInitViewWidget's cancel-button re-enable branch assigns
 *   setEnabled(true) on BOTH arms (an upstream copy-paste bug,
 *   byte-frozen; fix belongs to phase30's progress-consolidation,
 *   not this port);
 * - reInitViewWidget nulls no getCurrentFocus() check (unlike the
 *   FileSelect twin) — a latent NPE-on-reconfig-without-focus that
 *   shipped upstream; kept verbatim (the method is never called: the
 *   overridden onConfigurationChanged is EMPTY, so this is dead code
 *   in the aar binary too — kept byte-faithful, not deleted).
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
    private String mDialogCanTitleInit;
    private String mDialogCanTitlePressed;
    private int mDialogProgress = 0;
    private boolean mDialogCancelBtnEnabled = true;
    private Handler mUiHandler = new Handler();
    private NotifyEvent mNotifyEvent = null;
    private ThemeColorList mThemeColorList;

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

    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);
        CommonDialog.setDlgBoxSizeCompact(this.mDialog);
        return view;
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
        }
    }

    public final void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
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
            Button btnCancel =
                    (Button) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment_btn_cancel);
            btnCancel.performClick();
        }
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        super.onDismiss(di);
    }

    public Dialog onCreateDialog(Bundle savedInstanceState) {
        this.mDialog = new Dialog(this.getActivity(),
                ThemeUtil.getAppTheme(this.getActivity()));
        this.mDialog.requestWindowFeature(1);
        this.mDialog.setCancelable(this.mDialogCancellable);
        this.mDialog.setCanceledOnTouchOutside(false);
        if (!this.mTerminateRequired) {
            this.initViewWidget();
        }
        return this.mDialog;
    }

    private void reInitViewWidget() {
        if (!this.mTerminateRequired) {
            Handler hndl = new Handler();
            hndl.post(new Runnable() {
                @Override
                public void run() {
                    ProgressBarDialogFragment.this.mDialog.hide();
                    ProgressBarDialogFragment.this.mDialog.getWindow().getCurrentFocus().invalidate();
                    ProgressBarDialogFragment.this.initViewWidget();
                    Button btnCancel = (Button) ProgressBarDialogFragment.this.mDialog
                            .findViewById(R.id.progress_bar_dlg_fragment_btn_cancel);
                    if (ProgressBarDialogFragment.this.mDialogCancelBtnEnabled) {
                        btnCancel.setEnabled(true);
                    } else {
                        btnCancel.setEnabled(true);
                    }
                    CommonDialog.setDlgBoxSizeCompact(ProgressBarDialogFragment.this.mDialog);
                    ProgressBarDialogFragment.this.mDialog.show();
                }
            });
        }
    }

    // WrongConstant: raw visibility ints inside are the verbatim aar
    // bytecode-literals (0=VISIBLE etc.), family-wide in this port —
    // the phase18 raw-int fidelity precedent.
    @SuppressLint("WrongConstant")
    private void initViewWidget() {
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.getActivity());
        this.mDialog.setContentView(R.layout.progress_bar_dlg_fragment);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment_ll_title);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        LinearLayout dlg_view =
                (LinearLayout) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment);
        TextView tv_title =
                (TextView) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment_title);
        tv_title.setTextColor(this.mThemeColorList.title_text_color);
        tv_title.setText(this.mDialogTitle);
        TextView tv_msg =
                (TextView) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment_msg);
        if (this.mDialogMsgText.equals("")) {
            tv_msg.setVisibility(8);
        } else {
            tv_msg.setVisibility(0);
            tv_msg.setText(this.mDialogMsgText);
        }
        final Button btnCancel =
                (Button) this.mDialog.findViewById(R.id.progress_bar_dlg_fragment_btn_cancel);
        btnCancel.setText(this.mDialogCanTitleInit);
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ProgressBarDialogFragment.this.mDialogCancelBtnEnabled = false;
                btnCancel.setEnabled(false);
                btnCancel.setText(ProgressBarDialogFragment.this.mDialogCanTitlePressed);
                if (ProgressBarDialogFragment.this.mNotifyEvent != null) {
                    ProgressBarDialogFragment.this.mNotifyEvent.notifyToListener(false,
                            new Object[]{ProgressBarDialogFragment.this.mFragment});
                }
            }
        });
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy,
            boolean cancellable) {
        this.mTerminateRequired = false;
        this.mNotifyEvent = ntfy;
        this.mDialogCancellable = cancellable;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }

    // WrongConstant: raw visibility int inside is the verbatim aar
    // bytecode-literal (0=VISIBLE), family-wide in this port — the
    // phase18 raw-int fidelity precedent.
    @SuppressLint("WrongConstant")
    public void updateMsgText(final String msgtext) {
        if (this.mUiHandler != null) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    ProgressBarDialogFragment.this.mDialogMsgText = msgtext;
                    TextView tv_msg = (TextView) ProgressBarDialogFragment.this.mDialog
                            .findViewById(R.id.progress_bar_dlg_fragment_msg);
                    tv_msg.setVisibility(0);
                    tv_msg.setText(ProgressBarDialogFragment.this.mDialogMsgText);
                }
            });
        }
    }

    // WrongConstant: raw visibility int inside is the verbatim aar
    // bytecode-literal (0=VISIBLE), family-wide in this port — the
    // phase18 raw-int fidelity precedent.
    @SuppressLint("WrongConstant")
    public void updateProgress(final int progress) {
        if (this.mUiHandler != null) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    ProgressBarDialogFragment.this.mDialogProgress = progress;
                    ProgressBar pb = (ProgressBar) ProgressBarDialogFragment.this.mDialog
                            .findViewById(R.id.progress_bar_dlg_fragment_progress_bar);
                    pb.setProgress(ProgressBarDialogFragment.this.mDialogProgress);
                }
            });
        }
    }
}
