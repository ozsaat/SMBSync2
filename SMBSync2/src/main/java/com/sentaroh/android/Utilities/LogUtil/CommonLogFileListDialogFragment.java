package com.sentaroh.android.Utilities.LogUtil;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.WindowManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CheckedTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.core.content.FileProvider;

import com.sentaroh.android.Utilities.CommonGlobalParms;
import com.sentaroh.android.Utilities.ContextButton.ContextButtonUtil;
import com.sentaroh.android.Utilities.Dialog.CommonDialog;
import com.sentaroh.android.Utilities.Dialog.MessageDialogFragment;
import com.sentaroh.android.Utilities.Dialog.ProgressBarDialogFragment;
import com.sentaroh.android.Utilities.LocalMountPoint;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.android.Utilities.ThreadCtrl;
import com.sentaroh.android.Utilities.ZipUtil;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;

public class CommonLogFileListDialogFragment
        extends DialogFragment {
    private static final Logger log = LoggerFactory.getLogger(CommonLogFileListDialogFragment.class);
    private static final String APPLICATION_TAG = "LogFileManagement";
    private static final String MAIL_TO = "gm.developer.fhoshino@gmail.com";
    private Dialog mDialog = null;
    private boolean mTerminateRequired = true;
    private CommonLogFileListDialogFragment mFragment = null;
    private String mDialogTitle = null;
    private CommonGlobalParms mGp = null;
    private CommonLogFileListAdapter mLogFileManagementAdapter = null;
    private Context mContext = null;
    private Handler mUiHandler = null;
    private NotifyEvent mNotifyUpdateLogOption = null;
    private ArrayList<CommonLogFileListItem> mLogFileList = null;
    private boolean mShowSaveButton = true;
    private String mEnableMessage = "";
    private String mSendMessage = "";
    private String mSendSubject = "";
    private ThemeColorList mThemeColorList = null;
    private String mZipFilePassword = "";
    private boolean mDisableChangeLogEnabled = false;

    public static CommonLogFileListDialogFragment newInstance(boolean retainInstance, String title, String send_msg, String enable_msg, String send_subject) {
        if (log.isInfoEnabled()) {
            log.info("newInstance");
        }
        CommonLogFileListDialogFragment frag = new CommonLogFileListDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("theme_id", "");
        bundle.putBoolean("retainInstance", retainInstance);
        bundle.putBoolean("showSaveButton", true);
        bundle.putString("title", title);
        bundle.putString("msgtext", send_msg);
        bundle.putString("enableMsg", enable_msg);
        bundle.putString("subject", send_subject);
        frag.setArguments(bundle);
        return frag;
    }

    public static CommonLogFileListDialogFragment newInstance(String theme_id, boolean retainInstance, String title, String send_msg, String enable_msg, String send_subject) {
        if (log.isInfoEnabled()) {
            log.info("newInstance");
        }
        CommonLogFileListDialogFragment frag = new CommonLogFileListDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("theme_id", theme_id);
        bundle.putBoolean("retainInstance", retainInstance);
        bundle.putBoolean("showSaveButton", true);
        bundle.putString("title", title);
        bundle.putString("msgtext", send_msg);
        bundle.putString("enableMsg", enable_msg);
        bundle.putString("subject", send_subject);
        frag.setArguments(bundle);
        return frag;
    }

    public CommonLogFileListDialogFragment() {
        if (log.isInfoEnabled()) {
            log.info("Constructor(Default)");
        }
    }

    public void onAttach(Activity activity) {
        super.onAttach(activity);
        if (log.isInfoEnabled()) {
            log.info("onAttach");
        }
    }

    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (log.isInfoEnabled()) {
            log.info("onSaveInstanceState");
        }
        if (outState.isEmpty()) {
            outState.putBoolean("WORKAROUND_FOR_BUG_19917_KEY", true);
        }
        this.saveViewContents();
    }

    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (log.isInfoEnabled()) {
            log.info("onConfigurationChanged");
        }
        this.reInitViewWidget();
    }

    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        if (log.isInfoEnabled()) {
            log.info("onActivityCreated");
        }
    }

    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        if (log.isInfoEnabled()) {
            log.info("onCreateView");
        }
        View view = super.onCreateView(inflater, container, savedInstanceState);
        return view;
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (log.isInfoEnabled()) {
            log.info("onCreate");
        }
        this.mUiHandler = new Handler();
        this.mFragment = this;
        if (!this.mTerminateRequired) {
            this.mContext = this.getActivity();
            Bundle bd = this.getArguments();
            this.setRetainInstance(bd.getBoolean("retainInstance"));
            this.mDialogTitle = bd.getString("title");
            this.mEnableMessage = bd.getString("enableMsg");
            this.mSendMessage = bd.getString("msgtext");
            this.mSendSubject = bd.getString("subject");
            this.mShowSaveButton = bd.getBoolean("showSaveButton");
            this.mLogFileList = CommonLogUtil.createLogFileList(this.mGp);
        }
    }

    @SuppressLint("WrongConstant")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (log.isInfoEnabled()) {
            log.info("onCreateDialog");
        }
        this.mDialog = new Dialog(this.getActivity(), ThemeUtil.getAppTheme(this.getActivity()));
        this.mDialog.requestWindowFeature(1);
        this.mDialog.setCanceledOnTouchOutside(false);
        if (!this.mTerminateRequired) {
            this.initViewWidget();
        }
        return this.mDialog;
    }

    @SuppressLint("WrongConstant")
    public void onStart() {
        CommonDialog.setDlgBoxSizeLimit(this.mDialog, true);
        super.onStart();
        if (log.isInfoEnabled()) {
            log.info("onStart");
        }
        if (this.mTerminateRequired) {
            this.mDialog.cancel();
        } else {
            this.mDialog.setOnKeyListener(new DialogInterface.OnKeyListener() {

                public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                    if (keyCode == 4 && event.getAction() == 0
                            && CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isShowCheckBox()) {
                        for (int i = 0; i < CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getCount(); ++i) {
                            CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked = false;
                        }
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(false);
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                        CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
                        return true;
                    }
                    return false;
                }
            });
        }
    }

    public void onCancel(DialogInterface di) {
        if (log.isInfoEnabled()) {
            log.info("onCancel");
        }
        this.mFragment.dismiss();
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        if (log.isInfoEnabled()) {
            log.info("onDismiss");
        }
        super.onDismiss(di);
    }

    public void onStop() {
        super.onStop();
        if (log.isInfoEnabled()) {
            log.info("onStop");
        }
    }

    public void onDestroyView() {
        if (log.isInfoEnabled()) {
            log.info("onDestroyView");
        }
        if (this.getDialog() != null && this.getRetainInstance()) {
            this.getDialog().setDismissMessage(null);
        }
        super.onDestroyView();
        this.deleteTempLogFile();
    }

    public void onDetach() {
        super.onDetach();
        if (log.isInfoEnabled()) {
            log.info("onDetach");
        }
    }

    private void reInitViewWidget() {
        if (log.isInfoEnabled()) {
            log.info("reInitViewWidget");
        }
        if (!this.mTerminateRequired) {
            Handler hndl = new Handler();
            hndl.post(new Runnable() {

                @Override
                public void run() {
                    boolean scb = CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isShowCheckBox();
                    SaveViewContents sv = CommonLogFileListDialogFragment.this.saveViewContents();
                    CommonLogFileListDialogFragment.this.initViewWidget();
                    CommonLogFileListDialogFragment.this.restoreViewContents(sv);
                    if (scb) {
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(true);
                        CommonLogFileListDialogFragment.this.setContextButtonSelecteMode();
                    } else {
                        CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
                    }
                }
            });
        }
    }

    private SaveViewContents saveViewContents() {
        SaveViewContents sv = new SaveViewContents();
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        sv.log_enabled = cb_log_enabled.isChecked();
        return sv;
    }

    private void restoreViewContents(SaveViewContents sv) {
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        cb_log_enabled.setChecked(sv.log_enabled);
    }

    @SuppressLint("WrongConstant")
    private void initViewWidget() {
        if (log.isInfoEnabled()) {
            log.info("initViewWidget");
        }
        this.mDialog.setContentView(R.layout.log_file_list_dlg);
        ThemeColorList tcl = ThemeUtil.getThemeColorList(this.getActivity());
        LinearLayout title_view = (LinearLayout) this.mDialog.findViewById(R.id.log_file_list_dlg_title_view);
        title_view.setBackgroundColor(tcl.title_background_color);
        TextView dlg_title = (TextView) this.mDialog.findViewById(R.id.log_file_list_dlg_title);
        dlg_title.setTextColor(tcl.title_text_color);
        dlg_title.setText(this.mDialogTitle);
        ImageButton dlg_done = (ImageButton) this.mDialog.findViewById(R.id.log_file_list_dlg_done);
        dlg_done.setVisibility(8);
        ListView lv_log_file = (ListView) this.mDialog.findViewById(R.id.log_file_list_dlg_log_listview);
        Button btn_close = (Button) this.mDialog.findViewById(R.id.log_file_list_dlg_log_close);
        NotifyEvent ntfy_cb_listener = new NotifyEvent(this.mContext);
        ntfy_cb_listener.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
                if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isShowCheckBox()) {
                    CommonLogFileListDialogFragment.this.setContextButtonSelecteMode();
                }
            }

            public void negativeResponse(Context c, Object[] o) {
            }
        });
        this.mLogFileManagementAdapter = new CommonLogFileListAdapter(this.getActivity(), R.layout.log_file_list_item, this.mLogFileList, ntfy_cb_listener);
        lv_log_file.setAdapter((ListAdapter) this.mLogFileManagementAdapter);
        this.setContextButtonListener();
        this.setContextButtonNormalMode();
        Button btn_save = (Button) this.mDialog.findViewById(R.id.log_file_list_dlg_log_save);
        Button btn_send_dev = (Button) this.mDialog.findViewById(R.id.log_file_list_dlg_log_send);
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        if (this.mShowSaveButton) {
            btn_save.setVisibility(0);
        } else {
            btn_save.setVisibility(8);
        }
        CommonDialog.setButtonEnabled(this.getActivity(), btn_save, this.mGp.isLogEnabled());
        CommonDialog.setButtonEnabled(this.getActivity(), btn_send_dev, this.mGp.isLogEnabled());
        cb_log_enabled.setChecked(this.mGp.isLogEnabled());
        this.mDisableChangeLogEnabled = true;
        cb_log_enabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {

            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (!CommonLogFileListDialogFragment.this.mDisableChangeLogEnabled) {
                    CommonLogFileListDialogFragment.this.confirmSettingsLogOption(isChecked);
                }
                CommonLogFileListDialogFragment.this.mDisableChangeLogEnabled = false;
            }
        });
        this.mUiHandler.post(new Runnable() {

            @Override
            public void run() {
                CommonLogFileListDialogFragment.this.mDisableChangeLogEnabled = false;
            }
        });
        btn_save.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                CommonLogFileListDialogFragment.this.rotateLogFile(CommonLogFileListDialogFragment.this.mLogFileManagementAdapter);
            }
        });
        btn_send_dev.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                CommonLogFileListDialogFragment.this.confirmSendLog();
            }
        });
        lv_log_file.setOnItemClickListener(new AdapterView.OnItemClickListener() {

            public void onItemClick(AdapterView<?> arg0, View arg1, int pos, long arg3) {
                if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) 0).log_file_name == null) {
                    return;
                }
                if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isShowCheckBox()) {
                    CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) pos).isChecked =
                            !CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) pos).isChecked;
                    CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                    CommonLogFileListDialogFragment.this.setContextButtonSelecteMode();
                } else {
                    CommonLogFileListDialogFragment.this.showLogFile(CommonLogFileListDialogFragment.this.mLogFileManagementAdapter, pos);
                }
            }
        });
        lv_log_file.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {

            public boolean onItemLongClick(AdapterView<?> arg0, View arg1, int pos, long arg3) {
                if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isEmptyAdapter()) {
                    return true;
                }
                if (!CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) pos).isChecked) {
                    if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.isAnyItemSelected()) {
                        int i;
                        int down_sel_pos = -1;
                        int up_sel_pos = -1;
                        int tot_cnt = CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getCount();
                        if (pos + 1 <= tot_cnt) {
                            for (i = pos + 1; i < tot_cnt; ++i) {
                                if (!CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked) continue;
                                up_sel_pos = i;
                                break;
                            }
                        }
                        if (pos > 0) {
                            for (i = pos; i >= 0; --i) {
                                if (!CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked) continue;
                                down_sel_pos = i;
                                break;
                            }
                        }
                        if (up_sel_pos != -1 && down_sel_pos == -1) {
                            for (i = pos; i < up_sel_pos; ++i) {
                                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked = true;
                            }
                        } else if (up_sel_pos != -1 && down_sel_pos != -1) {
                            for (i = down_sel_pos + 1; i < up_sel_pos; ++i) {
                                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked = true;
                            }
                        } else if (up_sel_pos == -1 && down_sel_pos != -1) {
                            for (i = down_sel_pos + 1; i <= pos; ++i) {
                                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) i).isChecked = true;
                            }
                        }
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                    } else {
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(true);
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getItem((int) pos).isChecked = true;
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                    }
                    CommonLogFileListDialogFragment.this.setContextButtonSelecteMode();
                }
                return true;
            }
        });
        btn_close.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                CommonLogFileListDialogFragment.this.mFragment.dismiss();
            }
        });
    }

    @SuppressLint("WrongConstant")
    private void confirmSendLog() {
        CommonLogUtil.flushLog(this.mContext, this.mGp);
        File ilf = new File(this.mGp.getLogDirName() + "/" + this.mGp.getLogFileName() + ".txt");
        if (ilf.length() == 0L) {
            MessageDialogFragment mdf = MessageDialogFragment.newInstance(false, "W",
                    this.mContext.getString(R.string.msgs_log_file_list_empty_can_not_send), "");
            mdf.showDialog(this.mFragment.getFragmentManager(), (Fragment) mdf, null);
            return;
        }
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.getActivity());
        this.createTempLogFile();
        final Dialog dialog = new Dialog(this.getActivity(), ThemeUtil.getAppTheme(this.getActivity()));
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.confirm_send_log_dlg);
        dialog.setCanceledOnTouchOutside(false);
        LinearLayout title_view = (LinearLayout) dialog.findViewById(R.id.confirm_send_log_dlg_title_view);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        TextView title = (TextView) dialog.findViewById(R.id.confirm_send_log_dlg_title);
        title.setTextColor(this.mThemeColorList.title_text_color);
        TextView msg = (TextView) dialog.findViewById(R.id.confirm_send_log_dlg_msg);
        msg.setText(this.mSendMessage);
        final Button btn_send_password = (Button) dialog.findViewById(R.id.confirm_send_log_dlg_send_password);
        Button btn_ok = (Button) dialog.findViewById(R.id.confirm_send_log_dlg_ok_btn);
        final Button btn_cancel = (Button) dialog.findViewById(R.id.confirm_send_log_dlg_cancel_btn);
        Button btn_preview = (Button) dialog.findViewById(R.id.confirm_send_log_dlg_preview);
        CommonDialog.setDlgBoxSizeLimit(dialog, false);
        btn_preview.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                try {
                    CommonLogFileListDialogFragment.this.startLogfileViewerIntent(
                            CommonLogFileListDialogFragment.this.mContext,
                            CommonLogFileListDialogFragment.this.getTempLogFilePath());
                } catch (Exception e) {
                    MessageDialogFragment mdf = MessageDialogFragment.newInstance(false, "W",
                            CommonLogFileListDialogFragment.this.mContext.getString(R.string.msgs_log_file_browse_app_can_not_found),
                            e.getMessage());
                    mdf.showDialog(CommonLogFileListDialogFragment.this.mFragment.getFragmentManager(), (Fragment) mdf, null);
                }
            }
        });
        btn_send_password.setVisibility(8);
        CommonDialog.setViewEnabled(getActivity(), btn_send_password, true);
        btn_send_password.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                if (CommonLogFileListDialogFragment.this.mZipFilePassword != null
                        && !CommonLogFileListDialogFragment.this.mZipFilePassword.equals("")) {
                    CommonLogFileListDialogFragment.this.confirmSendPassword(CommonLogFileListDialogFragment.this.mZipFilePassword);
                }
            }
        });
        btn_ok.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                CommonLogFileListDialogFragment.this.getProblemDescription(
                        CommonLogFileListDialogFragment.this.getTempLogFilePath(), btn_send_password);
            }
        });
        btn_cancel.setOnClickListener(new View.OnClickListener() {

            public void onClick(View arg0) {
                dialog.dismiss();
                CommonLogFileListDialogFragment.this.deleteTempLogFile();
            }
        });
        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {

            public void onCancel(DialogInterface arg0) {
                btn_cancel.performClick();
            }
        });
        dialog.show();
    }

    public void startLogfileViewerIntent(Context c, String fpath) {
        Intent intent = new Intent("android.intent.action.VIEW");
        intent.setDataAndType(Uri.parse("file://" + fpath), "text/plain");
        this.startActivity(Intent.createChooser(intent, fpath));
    }

    @SuppressLint("WrongConstant")
    private void getProblemDescription(String fp, final Button btn_send_password) {
        final Dialog dialog = new Dialog(this.getActivity());
        dialog.requestWindowFeature(1);
        // phase30 credential-surface hardening: this dialog carries the
        // log zip's password — no screenshots/recents thumbnails
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setContentView(R.layout.confirm_send_log_option_dlg);
        LinearLayout ll_dlg_view = (LinearLayout) dialog.findViewById(R.id.confirm_send_log_option_dlg_view);
        LinearLayout title_view = (LinearLayout) dialog.findViewById(R.id.confirm_send_log_option_dlg_title_view);
        TextView tv_title = (TextView) dialog.findViewById(R.id.confirm_send_log_option_dlg_title);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        tv_title.setTextColor(this.mThemeColorList.title_text_color);
        TextView tv_msg = (TextView) dialog.findViewById(R.id.confirm_send_log_option_dlg_msg);
        tv_msg.setTextColor(this.mThemeColorList.text_color_error);
        final EditText et_prob = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_question);
        et_prob.setHint(this.mContext.getString(R.string.msgs_log_file_prob_question_desc_title));
        et_prob.setInputType(131073);
        final CheckedTextView ct_use_password = (CheckedTextView) dialog.findViewById(R.id.confirm_send_log_option_dlg_use_password);
        final LinearLayout ll_password_view = (LinearLayout) dialog.findViewById(R.id.confirm_send_log_option_dlg_password_view);
        final EditText et_password = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_password);
        EditText et_confirm_password = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_confirm_password);
        Button btn_ok = (Button) dialog.findViewById(R.id.confirm_send_log_option_dlg_ok_btn);
        final Button btn_cancel = (Button) dialog.findViewById(R.id.confirm_send_log_option_dlg_cancel_btn);
        CommonDialog.setDlgBoxSizeLimit(dialog, false);
        ct_use_password.setChecked(false);
        ll_password_view.setVisibility(8);
        ct_use_password.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                boolean isChecked = !ct_use_password.isChecked();
                ct_use_password.setChecked(isChecked);
                if (isChecked) {
                    ll_password_view.setVisibility(0);
                } else {
                    ll_password_view.setVisibility(8);
                }
                CommonLogFileListDialogFragment.this.setSendButtonEnabled(dialog);
            }
        });
        et_prob.addTextChangedListener(new TextWatcher() {

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                CommonLogFileListDialogFragment.this.setSendButtonEnabled(dialog);
            }
        });
        et_password.addTextChangedListener(new TextWatcher() {

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                CommonLogFileListDialogFragment.this.setSendButtonEnabled(dialog);
            }
        });
        et_confirm_password.addTextChangedListener(new TextWatcher() {

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                CommonLogFileListDialogFragment.this.setSendButtonEnabled(dialog);
            }
        });
        this.setSendButtonEnabled(dialog);
        btn_ok.setOnClickListener(new View.OnClickListener() {

            public void onClick(View view) {
                CommonLogFileListDialogFragment.this.sendLogFileToDeveloper(
                        CommonLogFileListDialogFragment.this.getTempLogFilePath(),
                        et_prob.getText().toString(), et_password.getText().toString());
                if (ct_use_password.isChecked() && !et_password.getText().toString().equals("")) {
                    CommonLogFileListDialogFragment.this.mZipFilePassword = et_password.getText().toString();
                    btn_send_password.setVisibility(0);
                }
                dialog.dismiss();
            }
        });
        btn_cancel.setOnClickListener(new View.OnClickListener() {

            public void onClick(View view) {
                dialog.dismiss();
            }
        });
        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {

            public void onCancel(DialogInterface dialogInterface) {
                btn_cancel.performClick();
            }
        });
        dialog.show();
    }

    @SuppressLint("WrongConstant")
    private void setSendButtonEnabled(Dialog dialog) {
        TextView msg = (TextView) dialog.findViewById(R.id.confirm_send_log_option_dlg_msg);
        Button btn_ok = (Button) dialog.findViewById(R.id.confirm_send_log_option_dlg_ok_btn);
        Button btn_cancel = (Button) dialog.findViewById(R.id.confirm_send_log_option_dlg_cancel_btn);
        CheckedTextView ct_use_password = (CheckedTextView) dialog.findViewById(R.id.confirm_send_log_option_dlg_use_password);
        LinearLayout ll_password_view = (LinearLayout) dialog.findViewById(R.id.confirm_send_log_option_dlg_password_view);
        EditText et_prob = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_question);
        EditText et_password = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_password);
        EditText et_confirm_password = (EditText) dialog.findViewById(R.id.confirm_send_log_option_dlg_confirm_password);
        if (et_prob.getText().length() < 10) {
            msg.setText(this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_description));
            CommonDialog.setViewEnabled(getActivity(), btn_ok, false);
            et_prob.requestFocus();
            return;
        }
        if (ct_use_password.isChecked()) {
            if (et_password.length() == 0) {
                msg.setText(this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_password_not_specified));
                CommonDialog.setViewEnabled(getActivity(), btn_ok, false);
                return;
            }
            if (et_confirm_password.length() == 0) {
                msg.setText(this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_confirm_password_not_specified));
                CommonDialog.setViewEnabled(getActivity(), btn_ok, false);
                return;
            }
            if (et_password.getText().length() < 6 || et_password.getText().length() > 20) {
                msg.setText(this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_password_length_error));
                CommonDialog.setViewEnabled(getActivity(), btn_ok, false);
                return;
            }
            if (!et_password.getText().toString().equals(et_confirm_password.getText().toString())) {
                msg.setText(this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_password_and_confirm_password_not_matched));
                CommonDialog.setViewEnabled(getActivity(), btn_ok, false);
                return;
            }
        }
        msg.setText("");
        CommonDialog.setViewEnabled(getActivity(), btn_ok, true);
    }

    private void confirmSendPassword(final String password) {
        NotifyEvent ntfy = new NotifyEvent(this.mContext);
        ntfy.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
                CommonLogFileListDialogFragment.this.sendPasswordMail(password);
            }

            public void negativeResponse(Context c, Object[] o) {
            }
        });
        MessageDialogFragment mdf = MessageDialogFragment.newInstance(true, "W",
                this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_send_password_title),
                this.mContext.getString(R.string.msgs_log_file_list_confirm_send_log_send_password_message));
        mdf.showDialog(this.getFragmentManager(), (Fragment) mdf, ntfy);
    }

    @SuppressLint("WrongConstant")
    private void sendPasswordMail(String password) {
        Intent intent = new Intent();
        intent.setFlags(0x10000000);
        intent.setAction("android.intent.action.SEND");
        intent.setType("text/plain");
        intent.putExtra("android.intent.extra.EMAIL", new String[]{MAIL_TO});
        intent.putExtra("android.intent.extra.SUBJECT", "None");
        intent.putExtra("android.intent.extra.TEXT", password);
        this.mContext.startActivity(intent);
    }

    private void deleteTempLogFile() {
        String fp = this.getTempLogFilePath();
        if (fp != null) {
            File lf = new File(fp);
            lf.delete();
        }
    }

    private String getTempLogFilePath() {
        if (this.mGp != null) {
            return this.mGp.getLogDirName() + "/temp_log.txt";
        }
        return null;
    }

    private void deleteZipLogFile() {
        File lf = new File(this.getZipLogFilePath());
        lf.delete();
    }

    private String getZipLogFilePath() {
        return this.mGp.getLogDirName() + "/log.zip";
    }

    private void createTempLogFile() {
        log.info("Create temp log file");
        File olf = new File(this.getTempLogFilePath());
        ArrayList<File> in_log_file_list = new ArrayList<File>();
        for (int i = this.mLogFileList.size() - 1; i >= 0; --i) {
            if (this.mLogFileList.get((int) i).log_file_path == null) continue;
            in_log_file_list.add(new File(this.mLogFileList.get((int) i).log_file_path));
            log.info("log file appended, path=" + this.mLogFileList.get((int) i).log_file_path);
        }
        in_log_file_list.add(new File(this.mGp.getLogDirName() + "/" + this.mGp.getLogFileName() + ".txt"));
        try {
            FileOutputStream fos = new FileOutputStream(olf);
            for (File in_file : in_log_file_list) {
                FileInputStream fis = new FileInputStream(in_file);
                byte[] buff = new byte[262144];
                int rc = 0;
                fos.write(new String(in_file.getPath() + "\n").getBytes());
                while ((rc = fis.read(buff)) > 0) {
                    fos.write(buff, 0, rc);
                }
                fis.close();
                fos.write(new String("\n").getBytes());
            }
            fos.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("WrongConstant")
    public final void sendLogFileToDeveloper(String log_file_path, String desc, String password) {
        CommonLogUtil.resetLogReceiver(this.mContext, this.mGp);
        String zip_file_name = this.getZipLogFilePath();
        File lf = new File(zip_file_name);
        lf.delete();
        String[] lmp = LocalMountPoint.convertFilePathToMountpointFormat(this.mContext, log_file_path);
        ZipUtil.createZipFile(this.mContext, null, null, zip_file_name, lmp[0], log_file_path);
        if (password.equals("")) {
            ZipUtil.createZipFile(this.mContext, null, null, zip_file_name, lmp[0], log_file_path);
        } else {
            ZipUtil.createAes256EncZipFile(this.mContext, null, null, zip_file_name, lmp[0], password, log_file_path);
        }
        Intent intent = new Intent();
        intent.setFlags(0x10000000);
        intent.setAction("android.intent.action.SEND");
        intent.setType("application/zip");
        intent.putExtra("android.intent.extra.EMAIL", new String[]{MAIL_TO});
        intent.putExtra("android.intent.extra.SUBJECT", this.mSendSubject);
        intent.putExtra("android.intent.extra.TEXT", desc);
        Uri file_uri = this.createLogFileUri(this.mContext, lf.getPath());
        intent.putExtra("android.intent.extra.STREAM", (Parcelable) file_uri);
        try {
            this.mContext.startActivity(intent);
        } catch (Exception e) {
            CommonDialog mCommonDlg = new CommonDialog(this.getActivity(), this.getActivity().getSupportFragmentManager());
            mCommonDlg.showCommonDialog(false, "E",
                    this.mContext.getString(R.string.msgs_log_file_send_app_can_not_found), e.getMessage(), null);
        }
    }

    public Uri createLogFileUri(Context c, String fpath) {
        Uri uri = Uri.fromFile(new File(fpath));
        return uri;
    }

    @SuppressLint("WrongConstant")
    private final void confirmSettingsLogOption(final boolean enabled) {
        Button btn_save = (Button) this.mDialog.findViewById(R.id.log_file_list_dlg_log_save);
        Button btn_send_dev = (Button) this.mDialog.findViewById(R.id.log_file_list_dlg_log_send);
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        NotifyEvent ntfy = new NotifyEvent(this.mContext);
        ntfy.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
                Button btn_save = (Button) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_save);
                Button btn_send_dev = (Button) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_send);
                CheckBox cb_log_enabled = (CheckBox) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
                if (CommonLogFileListDialogFragment.this.mNotifyUpdateLogOption != null) {
                    CommonLogFileListDialogFragment.this.mNotifyUpdateLogOption.notifyToListener(true, new Object[]{enabled});
                }
                btn_save.setEnabled(enabled);
                btn_send_dev.setEnabled(enabled);
                Handler hndl = new Handler();
                hndl.postDelayed(new Runnable() {

                    @Override
                    public void run() {
                        int prev_count = CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getCount();
                        CommonLogFileListDialogFragment.this.mLogFileList = CommonLogUtil.createLogFileList(CommonLogFileListDialogFragment.this.mGp);
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.replaceDataList(CommonLogFileListDialogFragment.this.mLogFileList);
                        CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                        if (CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.getCount() != 0) {
                            CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
                        }
                    }
                }, 200L);
            }

            public void negativeResponse(Context c, Object[] o) {
                Button btn_save = (Button) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_save);
                Button btn_send_dev = (Button) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_send);
                CheckBox cb_log_enabled = (CheckBox) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
                CommonLogFileListDialogFragment.this.mDisableChangeLogEnabled = true;
                cb_log_enabled.setChecked(!cb_log_enabled.isChecked());
            }
        });
        String msg = "";
        msg = enabled ? this.mEnableMessage : this.getString(R.string.msgs_log_file_list_confirm_log_disable);
        MessageDialogFragment cdf = MessageDialogFragment.newInstance(true, "W", msg, "");
        cdf.showDialog(this.getFragmentManager(), (Fragment) cdf, ntfy);
    }

    @SuppressLint("WrongConstant")
    private void setContextButtonListener() {
        LinearLayout ll_prof = (LinearLayout) this.mDialog.findViewById(R.id.log_context_view);
        ImageButton ib_delete = (ImageButton) ll_prof.findViewById(R.id.log_context_button_delete);
        ImageButton ib_share = (ImageButton) ll_prof.findViewById(R.id.log_context_button_share);
        ImageButton ib_select_all = (ImageButton) ll_prof.findViewById(R.id.log_context_button_select_all);
        ImageButton ib_unselect_all = (ImageButton) ll_prof.findViewById(R.id.log_context_button_unselect_all);
        ImageButton dlg_done = (ImageButton) this.mDialog.findViewById(R.id.log_file_list_dlg_done);
        dlg_done.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setAllItemChecked(false);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(false);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
            }
        });
        ib_delete.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                CommonLogFileListDialogFragment.this.confirmDeleteLogFile();
            }
        });
        ContextButtonUtil.setButtonLabelListener(this.mContext, ib_delete,
                this.mContext.getString(R.string.msgs_log_file_list_label_delete));
        ib_share.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                CommonLogFileListDialogFragment.this.sendLogFile();
            }
        });
        ContextButtonUtil.setButtonLabelListener(this.mContext, ib_share,
                this.mContext.getString(R.string.msgs_log_file_list_label_share));
        ib_select_all.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setAllItemChecked(true);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(true);
                CommonLogFileListDialogFragment.this.setContextButtonSelecteMode();
            }
        });
        ContextButtonUtil.setButtonLabelListener(this.mContext, ib_select_all,
                this.mContext.getString(R.string.msgs_log_file_list_label_select_all));
        ib_unselect_all.setOnClickListener(new View.OnClickListener() {

            public void onClick(View v) {
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setAllItemChecked(false);
            }
        });
        ContextButtonUtil.setButtonLabelListener(this.mContext, ib_unselect_all,
                this.mContext.getString(R.string.msgs_log_file_list_label_unselect_all));
    }

    @SuppressLint("WrongConstant")
    private void setContextButtonSelecteMode() {
        TextView dlg_title = (TextView) this.mDialog.findViewById(R.id.log_file_list_dlg_title);
        String sel = "" + this.mLogFileManagementAdapter.getItemSelectedCount() + "/" + this.mLogFileManagementAdapter.getCount();
        dlg_title.setText(sel);
        ImageButton dlg_done = (ImageButton) this.mDialog.findViewById(R.id.log_file_list_dlg_done);
        dlg_done.setVisibility(0);
        LinearLayout ll_prof = (LinearLayout) this.mDialog.findViewById(R.id.log_context_view);
        LinearLayout ll_delete = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_delete_view);
        LinearLayout ll_share = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_share_view);
        LinearLayout ll_select_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_select_all_view);
        LinearLayout ll_unselect_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_unselect_all_view);
        boolean deletable_log_selected = false;
        for (int i = 0; i < this.mLogFileManagementAdapter.getCount(); ++i) {
            if (!this.mLogFileManagementAdapter.getItem((int) i).isChecked
                    || this.mLogFileManagementAdapter.getItem((int) i).isCurrentLogFile) continue;
            deletable_log_selected = true;
            break;
        }
        if (deletable_log_selected) {
            ll_delete.setVisibility(0);
        } else {
            ll_delete.setVisibility(8);
        }
        if (this.mLogFileManagementAdapter.getItemSelectedCount() > 0) {
            ll_share.setVisibility(0);
        } else {
            ll_share.setVisibility(8);
        }
        ll_select_all.setVisibility(0);
        if (this.mLogFileManagementAdapter.isAnyItemSelected()) {
            ll_unselect_all.setVisibility(0);
        } else {
            ll_unselect_all.setVisibility(8);
        }
    }

    @SuppressLint("WrongConstant")
    private void setContextButtonNormalMode() {
        TextView dlg_title = (TextView) this.mDialog.findViewById(R.id.log_file_list_dlg_title);
        dlg_title.setText(this.mDialogTitle);
        ImageButton dlg_done = (ImageButton) this.mDialog.findViewById(R.id.log_file_list_dlg_done);
        dlg_done.setVisibility(8);
        LinearLayout ll_prof = (LinearLayout) this.mDialog.findViewById(R.id.log_context_view);
        LinearLayout ll_delete = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_delete_view);
        LinearLayout ll_share = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_share_view);
        LinearLayout ll_select_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_select_all_view);
        LinearLayout ll_unselect_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_unselect_all_view);
        ll_delete.setVisibility(8);
        ll_share.setVisibility(8);
        if (this.mLogFileManagementAdapter.isEmptyAdapter()) {
            ll_select_all.setVisibility(8);
            ll_unselect_all.setVisibility(8);
        } else {
            ll_select_all.setVisibility(0);
            ll_unselect_all.setVisibility(8);
        }
    }

    @SuppressLint("WrongConstant")
    private void showLogFile(CommonLogFileListAdapter lfm_adapter, int pos) {
        Intent intent = new Intent("android.intent.action.VIEW");
        intent.setFlags(0x10000000);
        intent.addFlags(1);
        Uri uri = FileProvider.getUriForFile(this.mContext, this.mGp.getLogFileProviderAuth(),
                new File(lfm_adapter.getItem((int) pos).log_file_path));
        intent.setDataAndType(uri, "text/plain");
        try {
            this.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            CommonDialog mCommonDlg = new CommonDialog(this.getActivity(), this.getActivity().getSupportFragmentManager());
            mCommonDlg.showCommonDialog(false, "E",
                    this.mContext.getString(R.string.msgs_log_file_browse_app_can_not_found), e.getMessage(), null);
        }
    }

    @SuppressLint("WrongConstant")
    private void sendLogFile() {
        final String zip_file_name = this.getZipLogFilePath();
        int no_of_files = 0;
        for (int i = 0; i < this.mLogFileManagementAdapter.getCount(); ++i) {
            if (!this.mLogFileManagementAdapter.getItem((int) i).isChecked) continue;
            ++no_of_files;
        }
        final String[] file_name = new String[no_of_files];
        int files_pos = 0;
        for (int i = 0; i < this.mLogFileManagementAdapter.getCount(); ++i) {
            if (!this.mLogFileManagementAdapter.getItem((int) i).isChecked) continue;
            file_name[files_pos] = this.mLogFileManagementAdapter.getItem((int) i).log_file_path;
            ++files_pos;
        }
        final ThreadCtrl tc = new ThreadCtrl();
        NotifyEvent ntfy = new NotifyEvent(this.mContext);
        ntfy.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
            }

            public void negativeResponse(Context c, Object[] o) {
                tc.setDisabled();
            }
        });
        final ProgressBarDialogFragment pbdf = ProgressBarDialogFragment.newInstance(
                this.mContext.getString(R.string.msgs_log_file_list_dlg_send_zip_file_creating), "",
                this.mContext.getString(R.string.msgs_common_dialog_cancel),
                this.mContext.getString(R.string.msgs_common_dialog_cancel));
        pbdf.showDialog(this.getFragmentManager(), (Fragment) pbdf, ntfy, true);
        Thread th = new Thread() {

            @Override
            public void run() {
                File lf = new File(zip_file_name);
                lf.delete();
                String[] lmp = LocalMountPoint.convertFilePathToMountpointFormat(
                        CommonLogFileListDialogFragment.this.mContext, file_name[0]);
                ZipUtil.createZipFile(CommonLogFileListDialogFragment.this.mContext, tc, pbdf,
                        zip_file_name, lmp[0], file_name);
                if (tc.isEnabled()) {
                    Intent intent = new Intent();
                    intent.setFlags(0x10000000);
                    intent.setAction("android.intent.action.SEND");
                    intent.setType("application/zip");
                    Uri file_uri = CommonLogFileListDialogFragment.this.createLogFileUri(
                            CommonLogFileListDialogFragment.this.mContext, lf.getPath());
                    intent.putExtra("android.intent.extra.STREAM", (Parcelable) file_uri);
                    try {
                        CommonLogFileListDialogFragment.this.mFragment.getActivity().startActivity(intent);
                    } catch (Exception e) {
                        CommonDialog mCommonDlg = new CommonDialog(
                                CommonLogFileListDialogFragment.this.getActivity(),
                                CommonLogFileListDialogFragment.this.getActivity().getSupportFragmentManager());
                        mCommonDlg.showCommonDialog(false, "E",
                                CommonLogFileListDialogFragment.this.mContext.getString(R.string.msgs_log_file_send_app_can_not_found),
                                e.getMessage(), null);
                    }
                    CommonLogFileListDialogFragment.this.mUiHandler.post(new Runnable() {

                        @Override
                        public void run() {
                            CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setAllItemChecked(false);
                            CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(false);
                            CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                            CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
                        }
                    });
                } else {
                    lf.delete();
                    MessageDialogFragment mdf = MessageDialogFragment.newInstance(false, "W",
                            CommonLogFileListDialogFragment.this.mContext.getString(R.string.msgs_log_file_list_dlg_send_zip_file_cancelled), "");
                    mdf.showDialog(CommonLogFileListDialogFragment.this.mFragment.getFragmentManager(), (Fragment) mdf, null);
                }
                pbdf.dismiss();
            }
        };
        th.start();
    }

    private void confirmDeleteLogFile() {
        String delete_list = "";
        String sep = "";
        final ArrayList<String> file_path_list = new ArrayList<String>();
        for (int i = 0; i < this.mLogFileManagementAdapter.getCount(); ++i) {
            CommonLogFileListItem item = this.mLogFileManagementAdapter.getItem(i);
            if (!item.isChecked || item.isCurrentLogFile) continue;
            delete_list = delete_list + sep + item.log_file_name;
            sep = "\n";
            file_path_list.add(item.log_file_path);
        }
        NotifyEvent ntfy = new NotifyEvent(null);
        ntfy.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
                for (int i = 0; i < file_path_list.size(); ++i) {
                    File lf = new File((String) file_path_list.get(i));
                    lf.delete();
                }
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setAllItemChecked(false);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.setShowCheckBox(false);
                CommonLogFileListDialogFragment.this.mLogFileList = CommonLogUtil.createLogFileList(CommonLogFileListDialogFragment.this.mGp);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.replaceDataList(CommonLogFileListDialogFragment.this.mLogFileList);
                CommonLogFileListDialogFragment.this.mLogFileManagementAdapter.notifyDataSetChanged();
                CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
            }

            public void negativeResponse(Context c, Object[] o) {
            }
        });
        MessageDialogFragment cdf = MessageDialogFragment.newInstance(true, "W",
                this.mContext.getString(R.string.msgs_log_file_list_delete_confirm_msg), delete_list);
        cdf.showDialog(this.mFragment.getFragmentManager(), (Fragment) cdf, ntfy);
    }

    public void performRotateLog() {
        CommonLogUtil.rotateLogFile(this.mContext, this.mGp);
    }

    public void rotateLogFile(final CommonLogFileListAdapter lfm_adapter) {
        this.performRotateLog();
        this.mUiHandler.postDelayed(new Runnable() {

            @Override
            public void run() {
                lfm_adapter.setAllItemChecked(false);
                lfm_adapter.setShowCheckBox(false);
                CommonLogFileListDialogFragment.this.mLogFileList = CommonLogUtil.createLogFileList(CommonLogFileListDialogFragment.this.mGp);
                lfm_adapter.replaceDataList(CommonLogFileListDialogFragment.this.mLogFileList);
                lfm_adapter.notifyDataSetChanged();
                CommonLogFileListDialogFragment.this.setContextButtonNormalMode();
            }
        }, 200L);
    }

    public void showDialog(FragmentManager fm, Fragment frag, CommonGlobalParms gp, NotifyEvent ntfy) {
        if (log.isInfoEnabled()) {
            log.info("showDialog");
        }
        this.mTerminateRequired = false;
        this.mGp = gp;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
        this.mNotifyUpdateLogOption = ntfy;
    }

    class SaveViewContents {
        public boolean log_enabled = false;

        SaveViewContents() {
        }
    }
}
