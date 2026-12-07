package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.Fragment;
import android.app.FragmentManager;
import android.app.FragmentTransaction;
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

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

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
 * Resources resolve through the com.sentaroh.android.Utilities.R
 * transitive table (phase19 moved common_dialog/dialog_* into app res
 * under the same names — phase17 ThemeUtil precedent).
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
    private ThemeColorList mThemeColorList;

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
                    MessageDialogAppFragment.this.mDialog.hide();
                    MessageDialogAppFragment.this.initViewWidget();
                    CommonDialog.setDlgBoxSizeCompact(MessageDialogAppFragment.this.mDialog);
                    MessageDialogAppFragment.this.mDialog.onContentChanged();
                    MessageDialogAppFragment.this.mDialog.show();
                }
            });
        }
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
        if (this.mDialogTitleType.equals("I")) {
            title_icon.setImageResource(R.drawable.dialog_information);
        } else if (this.mDialogTitleType.equals("W")) {
            title_icon.setImageResource(R.drawable.dialog_warning);
        } else if (this.mDialogTitleType.equals("E")) {
            title_icon.setImageResource(R.drawable.dialog_error);
        }
        title.setTextColor(this.mThemeColorList.title_text_color);
        title.setText(this.mDialogTitle);
        TextView msg_text = (TextView) this.mDialog.findViewById(R.id.common_dialog_msg);
        if (this.mDialogMsgText.equals("")) {
            msg_text.setVisibility(8);
        } else {
            msg_text.setText(this.mDialogMsgText);
        }
        Button btnOk = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_ok);
        Button btnCancel = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_cancel);
        if (this.mDialogTypeNegative) {
            btnCancel.setVisibility(0);
        } else {
            btnCancel.setVisibility(8);
        }
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MessageDialogAppFragment.this.mFragment.dismissAllowingStateLoss();
                if (MessageDialogAppFragment.this.mNotifyEvent != null) {
                    MessageDialogAppFragment.this.mNotifyEvent.notifyToListener(true, null);
                }
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                MessageDialogAppFragment.this.mFragment.dismissAllowingStateLoss();
                if (MessageDialogAppFragment.this.mNotifyEvent != null) {
                    MessageDialogAppFragment.this.mNotifyEvent.notifyToListener(false, null);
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
