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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

/**
 * Source port of the Utilities-1.0.19 aar's MessageDialogFragment
 * (phase20 Stage D dialog cluster): the message dialog driven from
 * androidx.FragmentManager hosts (the ~150 dialog-spawn family's
 * common confirm surface). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at .opencode/plans/v2/notes/phase20-census.md).
 * Support-era parents become androidx.fragment.app per the phase20
 * standing rule.
 *
 * Resources (common_dialog layout, dialog_* icons) live in app res
 * since phase19 under the same names — accessed through the app R
 * table since phase24 (the aar-namespace transitive table this class
 * read through phase23 died with the Utilities aar's deletion). The
 * showDialog(FragmentManager, Fragment, NotifyEvent) descriptor was
 * formerly invoked by surviving aar bytecode
 * (CommonLogFileListDialogFragment$11/$31 — jetifier rewrote those
 * call sites' android.support references to androidx at build time;
 * jetifier itself exited at phase24). Since the phase21 LogUtil
 * cluster port those callers are in-repo source under the same FQCNs,
 * compiled directly against this class.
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
    private ThemeColorList mThemeColorList;
    private int mMessageTextColor = -1;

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

    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);
        CommonDialog.setDlgBoxSizeCompact(this.mDialog);
        return view;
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
            Button btnOk = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_ok);
            Button btnCancel = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_cancel);
            if (this.mDialogTypeNegative) {
                btnCancel.performClick();
            } else {
                btnOk.performClick();
            }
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
        this.mDialog.setCanceledOnTouchOutside(false);
        if (!this.terminateRequired) {
            this.mThemeColorList = ThemeUtil.getThemeColorList(this.getActivity());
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
                    CommonDialog.setDlgBoxSizeCompact(MessageDialogFragment.this.mDialog);
                    MessageDialogFragment.this.mDialog.onContentChanged();
                    MessageDialogFragment.this.mDialog.show();
                }
            });
        }
    }

    public void setMessageTextColor(int color) {
        this.mMessageTextColor = color;
    }

    // WrongConstant: raw visibility ints inside are the verbatim aar
    // bytecode-literals (0=VISIBLE etc.), family-wide in this port —
    // the phase18 raw-int fidelity precedent.
    @SuppressLint("WrongConstant")
    private void initViewWidget() {
        this.mDialog.setContentView(R.layout.common_dialog);
        ImageView title_icon = (ImageView) this.mDialog.findViewById(R.id.common_dialog_icon);
        TextView title = (TextView) this.mDialog.findViewById(R.id.common_dialog_title);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.common_dialog_title_view);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        ScrollView msg_view = (ScrollView) this.mDialog.findViewById(R.id.common_dialog_msg_view);
        LinearLayout btn_view =
                (LinearLayout) this.mDialog.findViewById(R.id.common_dialog_btn_view);
        TextView msg_text = (TextView) this.mDialog.findViewById(R.id.common_dialog_msg);
        if (this.mDialogTitleType.equals("I")) {
            title_icon.setImageResource(R.drawable.dialog_information);
            title.setTextColor(this.mThemeColorList.title_text_color);
        } else if (this.mDialogTitleType.equals("W")) {
            title_icon.setImageResource(R.drawable.dialog_warning);
            title.setTextColor(this.mThemeColorList.title_text_color);
        } else if (this.mDialogTitleType.equals("E")) {
            title_icon.setImageResource(R.drawable.dialog_error);
            title.setTextColor(this.mThemeColorList.text_color_error);
        } else if (this.mDialogTitleType.equals("D")) {
            title_icon.setImageResource(R.drawable.dialog_error);
            title.setTextColor(this.mThemeColorList.text_color_error);
            msg_view.setBackgroundColor(this.mThemeColorList.title_background_color);
            btn_view.setBackgroundColor(this.mThemeColorList.title_background_color);
            msg_text.setTextColor(this.mThemeColorList.text_color_error);
        }
        if (this.mDialogMsgText.equals("")) {
            msg_text.setVisibility(8);
        } else {
            msg_text.setText(this.mDialogMsgText);
            if (this.mMessageTextColor != -1) {
                msg_text.setTextColor(this.mMessageTextColor);
            }
        }
        title.setText(this.mDialogTitle);
        Button btnOk = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_ok);
        if (!this.mDialogButtonTextOk.equals("")) {
            btnOk.setText(this.mDialogButtonTextOk);
        }
        Button btnCancel = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_cancel);
        if (!this.mDialogButtonTextCancel.equals("")) {
            btnCancel.setText(this.mDialogButtonTextCancel);
        }
        if (this.mDialogTypeNegative) {
            btnCancel.setVisibility(0);
        } else {
            btnCancel.setVisibility(8);
        }
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MessageDialogFragment.this.mFragment.dismissAllowingStateLoss();
                if (MessageDialogFragment.this.mNotifyEvent != null) {
                    MessageDialogFragment.this.mNotifyEvent.notifyToListener(true, null);
                }
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MessageDialogFragment.this.mFragment.dismissAllowingStateLoss();
                if (MessageDialogFragment.this.mNotifyEvent != null) {
                    MessageDialogFragment.this.mNotifyEvent.notifyToListener(false, null);
                }
            }
        });
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy) {
        this.terminateRequired = false;
        this.mNotifyEvent = ntfy;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }
}
