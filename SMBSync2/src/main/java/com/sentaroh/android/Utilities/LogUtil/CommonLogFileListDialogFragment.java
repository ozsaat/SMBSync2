package com.sentaroh.android.Utilities.LogUtil;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.sentaroh.android.SMBSync2.GlobalParameters;
import com.sentaroh.android.SMBSync2.compose.Smbsync2ThemeSetting;
import com.sentaroh.android.SMBSync2.compose.TextFileViewerHost;
import com.sentaroh.android.Utilities.CommonGlobalParms;
import com.sentaroh.android.Utilities.ContextButton.ContextButtonUtil;
import com.sentaroh.android.Utilities.Dialog.CommonDialog;
import com.sentaroh.android.Utilities.Dialog.MessageDialogFragment;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

import java.io.File;
import java.util.ArrayList;

public class CommonLogFileListDialogFragment
        extends DialogFragment {
    private static final Logger log = LoggerFactory.getLogger(CommonLogFileListDialogFragment.class);
    private static final String APPLICATION_TAG = "LogFileManagement";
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
    private boolean mDisableChangeLogEnabled = false;

    public static CommonLogFileListDialogFragment newInstance(boolean retainInstance, String title, String enable_msg) {
        if (log.isInfoEnabled()) {
            log.info("newInstance");
        }
        CommonLogFileListDialogFragment frag = new CommonLogFileListDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("theme_id", "");
        bundle.putBoolean("retainInstance", retainInstance);
        bundle.putBoolean("showSaveButton", true);
        bundle.putString("title", title);
        bundle.putString("enableMsg", enable_msg);
        frag.setArguments(bundle);
        return frag;
    }

    public static CommonLogFileListDialogFragment newInstance(String theme_id, boolean retainInstance, String title, String enable_msg) {
        if (log.isInfoEnabled()) {
            log.info("newInstance");
        }
        CommonLogFileListDialogFragment frag = new CommonLogFileListDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putString("theme_id", theme_id);
        bundle.putBoolean("retainInstance", retainInstance);
        bundle.putBoolean("showSaveButton", true);
        bundle.putString("title", title);
        bundle.putString("enableMsg", enable_msg);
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
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        if (this.mShowSaveButton) {
            btn_save.setVisibility(0);
        } else {
            btn_save.setVisibility(8);
        }
        CommonDialog.setButtonEnabled(this.getActivity(), btn_save, this.mGp.isLogEnabled());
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
    private final void confirmSettingsLogOption(final boolean enabled) {
        CheckBox cb_log_enabled = (CheckBox) this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
        NotifyEvent ntfy = new NotifyEvent(this.mContext);
        ntfy.setListener(new NotifyEvent.NotifyEventListener() {

            public void positiveResponse(Context c, Object[] o) {
                Button btn_save = (Button) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_save);
                CheckBox cb_log_enabled = (CheckBox) CommonLogFileListDialogFragment.this.mDialog.findViewById(R.id.log_file_list_dlg_log_enabled);
                if (CommonLogFileListDialogFragment.this.mNotifyUpdateLogOption != null) {
                    CommonLogFileListDialogFragment.this.mNotifyUpdateLogOption.notifyToListener(true, new Object[]{enabled});
                }
                btn_save.setEnabled(enabled);
                Handler hndl = new Handler();
                hndl.postDelayed(new Runnable() {

                    @Override
                    public void run() {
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
        LinearLayout ll_select_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_select_all_view);
        LinearLayout ll_unselect_all = (LinearLayout) ll_prof.findViewById(R.id.log_context_button_unselect_all_view);
        ll_delete.setVisibility(8);
        if (this.mLogFileManagementAdapter.isEmptyAdapter()) {
            ll_select_all.setVisibility(8);
            ll_unselect_all.setVisibility(8);
        } else {
            ll_select_all.setVisibility(0);
            ll_unselect_all.setVisibility(8);
        }
    }

    private int resolveUsedTheme() {
        if (this.mGp instanceof GlobalParameters) {
            return Smbsync2ThemeSetting.discriminator(((GlobalParameters) this.mGp).settingScreenTheme);
        }
        return 0;
    }

    private boolean resolveDynamicColor() {
        return (this.mGp instanceof GlobalParameters)
                && ((GlobalParameters) this.mGp).settingUseDynamicColor;
    }

    private void showLogFile(CommonLogFileListAdapter lfm_adapter, int pos) {
        Activity activity = this.getActivity();
        if (activity == null) return;
        CommonLogFileListItem item = lfm_adapter.getItem(pos);
        TextFileViewerHost.showFile(activity,
                ThemeUtil.getAppTheme(activity),
                item.log_file_name, item.log_file_path,
                resolveUsedTheme(), resolveDynamicColor());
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
