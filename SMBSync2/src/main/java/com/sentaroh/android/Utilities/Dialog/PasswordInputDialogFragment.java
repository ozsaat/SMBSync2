package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
 * Source port of the Utilities-1.0.19 aar's PasswordInputDialogFragment
 * (phase20 Stage D dialog cluster): the new-password input dialog
 * (entry + confirmation fields, min-length gate, matched/unmatched
 * hint messages). Zero live app call sites (the app captures
 * passwords through its own password_input_dlg-based dialogs); ported
 * to complete the dialog cluster per the census. Recovered from the
 * pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md). Support-era parents
 * become androidx.fragment.app per the phase20 standing rule.
 *
 * RESOURCE NOTE (overlay, phase19-census): this class reads
 * password_input_dlg by NAME through the Utilities.R table — the
 * merged table serves the APP copy of the layout (app ids win the
 * merger; aapt2-proven phase19). Every id it reads by name
 * (password_input_dlg_icon/_title/_title_view, password_input_
 * preference_msg/_new_pswd/_conf_pswd, common_dialog_btn_*) exists in
 * BOTH layout copies, so the overlay divergence is inert here.
 *
 * Upstream quirks FROZEN verbatim:
 * - the reInit path restores BOTH password fields in clear text
 *   (upstream showed the typed password after rotation on the
 *   reInitViewWidget path — dead in practice: onConfigurationChanged
 *   triggers only on config change while shown); kept byte-faithful,
 *   FLAG_SECURE hardening belongs to phase30's credential-surface
 *   pass, not this port;
 * - checkPassword's min_length==0 branch checks non-empty + equal;
 *   the >0 branch checks length>=min THEN equal; the empty-vs-short
 *   message split (new_not_specified / less_than_min_length) — the
 *   state machine pinned by DialogClusterConstantsTest.
 */
public class PasswordInputDialogFragment extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "PasswordInputDialogFragment";
    private Dialog mDialog = null;
    private PasswordInputDialogFragment mFragment = null;
    private boolean terminateRequired = true;
    private String mDialogTitle = "";
    private int mDialogMinLength = 0;
    private NotifyEvent mNotifyEvent = null;
    private ThemeColorList mThemeColorList;
    private EditText newPasswdEditText;
    private EditText confirmPasswdEditText;
    private TextView mDlgMsg;
    private Context mContext = null;
    private String mPswd = "";
    private String mConfPswd = "";

    public static PasswordInputDialogFragment newInstance(String title, int min_length) {
        PasswordInputDialogFragment frag = new PasswordInputDialogFragment();
        Bundle bundle = new Bundle();
        if (title != null) {
            bundle.putString("title", title);
        } else {
            bundle.putString("title", "");
        }
        bundle.putInt("min_length", min_length);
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
        this.mContext = this.getActivity().getApplicationContext();
        if (!this.terminateRequired) {
            Bundle bd = this.getArguments();
            this.setRetainInstance(true);
            this.mDialogTitle = bd.getString("title");
            this.mDialogMinLength = bd.getInt("min_length");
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
        // phase30 credential-surface hardening: no screenshots/recents
        // thumbnails of a password dialog
        this.mDialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        this.mDialog.getWindow().setSoftInputMode(16);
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
                    PasswordInputDialogFragment.this.mDialog.hide();
                    String pswd =
                            PasswordInputDialogFragment.this.newPasswdEditText.getText().toString();
                    String conf_pswd =
                            PasswordInputDialogFragment.this.confirmPasswdEditText.getText().toString();
                    PasswordInputDialogFragment.this.initViewWidget();
                    PasswordInputDialogFragment.this.newPasswdEditText.setText(pswd);
                    PasswordInputDialogFragment.this.confirmPasswdEditText.setText(conf_pswd);
                    Button btnOk = (Button) PasswordInputDialogFragment.this.mDialog
                            .findViewById(R.id.common_dialog_btn_ok);
                    PasswordInputDialogFragment.this.checkPassword(btnOk);
                    CommonDialog.setDlgBoxSizeCompact(
                            PasswordInputDialogFragment.this.mDialog);
                    PasswordInputDialogFragment.this.mDialog.onContentChanged();
                    PasswordInputDialogFragment.this.mDialog.show();
                }
            });
        }
    }

    // WrongConstant: raw visibility ints inside are the verbatim aar
    // bytecode-literals (0=VISIBLE etc.), family-wide in this port —
    // the phase18 raw-int fidelity precedent.
    @SuppressLint("WrongConstant")
    private void initViewWidget() {
        this.mDialog.setContentView(R.layout.password_input_dlg);
        ImageView title_icon = (ImageView) this.mDialog.findViewById(R.id.password_input_dlg_icon);
        TextView title = (TextView) this.mDialog.findViewById(R.id.password_input_dlg_title);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.password_input_dlg_title_view);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        LinearLayout btn_view =
                (LinearLayout) this.mDialog.findViewById(R.id.common_dialog_btn_view);
        title_icon.setImageResource(R.drawable.dialog_information);
        title.setTextColor(this.mThemeColorList.title_text_color);
        title.setText(this.mDialogTitle);
        this.mDlgMsg = (TextView) this.mDialog.findViewById(R.id.password_input_preference_msg);
        final Button btnOk = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_ok);
        Button btnCancel = (Button) this.mDialog.findViewById(R.id.common_dialog_btn_cancel);
        btnCancel.setVisibility(0);
        this.newPasswdEditText =
                (EditText) this.mDialog.findViewById(R.id.password_input_preference_new_pswd);
        this.confirmPasswdEditText =
                (EditText) this.mDialog.findViewById(R.id.password_input_preference_conf_pswd);
        this.newPasswdEditText.setText(this.mPswd);
        this.confirmPasswdEditText.setText(this.mConfPswd);
        this.newPasswdEditText.setFocusable(true);
        this.mDlgMsg.setText(this.mContext
                .getString(R.string.msgs_password_input_preference_specify_new_password));
        this.checkPassword(btnOk);
        this.newPasswdEditText.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                PasswordInputDialogFragment.this.checkPassword(btnOk);
            }
        });
        this.confirmPasswdEditText.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                PasswordInputDialogFragment.this.checkPassword(btnOk);
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                PasswordInputDialogFragment.this.mFragment.dismiss();
                if (PasswordInputDialogFragment.this.mNotifyEvent != null) {
                    PasswordInputDialogFragment.this.mNotifyEvent.notifyToListener(true,
                            new Object[]{PasswordInputDialogFragment.this.newPasswdEditText
                                    .getText().toString()});
                }
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                PasswordInputDialogFragment.this.mFragment.dismiss();
                if (PasswordInputDialogFragment.this.mNotifyEvent != null) {
                    PasswordInputDialogFragment.this.mNotifyEvent.notifyToListener(false, null);
                }
            }
        });
    }

    // StringFormatMatches: the aar bytecode boxes mDialogMinLength via
    // Integer.valueOf(...) into String.format over a "%s" placeholder
    // (msgs_password_input_preference_less_than_min_length — javap
    // offsets 313-323 of the pre-strip class). %s + Integer is
    // runtime-correct (String.valueOf(Object)) and is the SHIPPED
    // rendering users have always seen; the string resources are
    // phase19-frozen verbatim (S7) and are not re-typed here. Kept
    // byte-faithful per the phase18 raw-int-fidelity precedent.
    @SuppressLint("StringFormatMatches")
    private void checkPassword(Button btn_ok) {
        btn_ok.setEnabled(false);
        if (this.mDialogMinLength == 0) {
            if (this.newPasswdEditText.getText().length() > 0
                    && this.confirmPasswdEditText.getText().length() > 0) {
                if (this.newPasswdEditText.getText().toString()
                        .equals(this.confirmPasswdEditText.getText().toString())) {
                    btn_ok.setEnabled(true);
                    this.mDlgMsg.setText(this.mContext
                            .getString(R.string.msgs_password_input_preference_match));
                } else {
                    this.mDlgMsg.setText(this.mContext
                            .getString(R.string.msgs_password_input_preference_unmatch));
                }
            } else if (this.newPasswdEditText.getText().length() == 0) {
                this.mDlgMsg.setText(this.mContext.getString(
                        R.string.msgs_password_input_preference_new_not_specified));
            } else {
                this.mDlgMsg.setText(this.mContext.getString(
                        R.string.msgs_password_input_preference_conf_not_specified));
            }
        } else if (this.newPasswdEditText.getText().length() >= this.mDialogMinLength) {
            if (this.newPasswdEditText.getText().toString()
                    .equals(this.confirmPasswdEditText.getText().toString())) {
                btn_ok.setEnabled(true);
                this.mDlgMsg.setText(this.mContext
                        .getString(R.string.msgs_password_input_preference_match));
            } else {
                this.mDlgMsg.setText(this.mContext
                        .getString(R.string.msgs_password_input_preference_unmatch));
            }
        } else if (this.newPasswdEditText.getText().length() == 0) {
            this.mDlgMsg.setText(this.mContext.getString(
                    R.string.msgs_password_input_preference_new_not_specified));
        } else {
            String msg = this.mContext
                    .getString(R.string.msgs_password_input_preference_less_than_min_length);
            this.mDlgMsg.setText(String.format(msg, this.mDialogMinLength));
        }
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy) {
        this.terminateRequired = false;
        this.mNotifyEvent = ntfy;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }
}
