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
 * Source port of the Utilities-1.0.19 aar's ProgressSpinDialogFragment
 * (phase20 Stage D dialog cluster): the indeterminate spinner progress
 * dialog. Recovered from the pre-strip aar bytecode (CFR + javap -c;
 * census at .opencode/plans/v2/notes/phase20-census.md). Support-era
 * parents become androidx.fragment.app per the phase20 standing rule.
 *
 * Upstream quirks FROZEN verbatim (census quirks 1-4):
 * - onCancel invokes super.onCancel(di) TWICE (bytecode offsets 2 and
 *   33 — the second is a no-op for an already-cancelled dialog);
 * - dismiss() is a pure super delegation — kept because the method
 *   table shipped it;
 * - onCreateDialog calls setShowsDialog(false) inside the mDialog
 *   null-check and caches the Dialog (double-invocation guard), and
 *   showDialog assigns mDialogCancellable AFTER commitAllowing
 *   StateLoss (benign upstream race, byte-frozen);
 * - the "cacelTitle*" UPSTREAM TYPO Bundle keys (same family as the
 *   ProgressBar twin);
 * - reInitViewWidget is dead code (onConfigurationChanged overridden
 *   EMPTY) — kept byte-faithful, including the both-arms-enabled
 *   cancel-button quirk and the unchecked getCurrentFocus().
 */
public class ProgressSpinDialogFragment extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "ProgressSpinDialogFragment";
    private Dialog mDialog = null;
    private boolean mTerminateRequired = true;
    private ProgressSpinDialogFragment mFragment = null;
    private boolean mDialogCancellable = true;
    private String mDialogTitle = "";
    private String mDialogMsgText = "";
    private String mDialogCanTitleInit;
    private String mDialogCanTitlePressed;
    private boolean mDialogCancelBtnEnabled = true;
    private Handler mUiHandler = new Handler();
    private NotifyEvent mNotifyEvent = null;
    private ThemeColorList mThemeColorList;

    public static ProgressSpinDialogFragment newInstance(String title, String msgtext,
            String cancelTitleInit, String cancelTitlePressed) {
        ProgressSpinDialogFragment frag = new ProgressSpinDialogFragment();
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
        if (!this.mTerminateRequired) {
            this.mFragment = this;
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

    public void onDestroy() {
        super.onDestroy();
    }

    public void onCancel(DialogInterface di) {
        super.onCancel(di);
        if (!this.mTerminateRequired) {
            Button btnCancel =
                    (Button) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment_btn_cancel);
            btnCancel.performClick();
        }
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        super.onDismiss(di);
    }

    public void dismiss() {
        super.dismiss();
    }

    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (this.mDialog == null) {
            super.setShowsDialog(false);
            this.mDialog = new Dialog(this.getActivity(),
                    ThemeUtil.getAppTheme(this.getActivity()));
            this.mDialog.requestWindowFeature(1);
            this.mDialog.setCancelable(this.mDialogCancellable);
            this.mDialog.setCanceledOnTouchOutside(false);
        }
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
                    ProgressSpinDialogFragment.this.mDialog.hide();
                    ProgressSpinDialogFragment.this.mDialog.getWindow().getCurrentFocus().invalidate();
                    ProgressSpinDialogFragment.this.initViewWidget();
                    Button btnCancel = (Button) ProgressSpinDialogFragment.this.mDialog
                            .findViewById(R.id.progress_spin_dlg_fragment_btn_cancel);
                    if (ProgressSpinDialogFragment.this.mDialogCancelBtnEnabled) {
                        btnCancel.setEnabled(true);
                    } else {
                        btnCancel.setEnabled(true);
                    }
                    CommonDialog.setDlgBoxSizeCompact(ProgressSpinDialogFragment.this.mDialog);
                    ProgressSpinDialogFragment.this.mDialog.show();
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
        this.mDialog.setContentView(R.layout.progress_spin_dlg_fragment);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment_ll_title);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        LinearLayout dlg_view =
                (LinearLayout) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment);
        TextView tv_title =
                (TextView) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment_title);
        tv_title.setTextColor(this.mThemeColorList.title_text_color);
        tv_title.setText(this.mDialogTitle);
        TextView tv_msg =
                (TextView) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment_msg);
        tv_msg.setText(this.mDialogMsgText);
        final Button btnCancel =
                (Button) this.mDialog.findViewById(R.id.progress_spin_dlg_fragment_btn_cancel);
        btnCancel.setText(this.mDialogCanTitleInit);
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                ProgressSpinDialogFragment.this.mDialogCancelBtnEnabled = false;
                btnCancel.setEnabled(false);
                btnCancel.setText(ProgressSpinDialogFragment.this.mDialogCanTitlePressed);
                if (ProgressSpinDialogFragment.this.mNotifyEvent != null) {
                    ProgressSpinDialogFragment.this.mNotifyEvent.notifyToListener(false,
                            new Object[]{ProgressSpinDialogFragment.this.mFragment});
                }
            }
        });
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy,
            boolean cancellable) {
        this.mTerminateRequired = false;
        this.mNotifyEvent = ntfy;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
        this.mDialogCancellable = cancellable;
    }

    public void updateMsgText(final String msgtext) {
        if (this.mUiHandler != null) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    ProgressSpinDialogFragment.this.mDialogMsgText = msgtext;
                    TextView tv_msg = (TextView) ProgressSpinDialogFragment.this.mDialog
                            .findViewById(R.id.progress_spin_dlg_fragment_msg);
                    tv_msg.setText(ProgressSpinDialogFragment.this.mDialogMsgText);
                }
            });
        }
    }
}
