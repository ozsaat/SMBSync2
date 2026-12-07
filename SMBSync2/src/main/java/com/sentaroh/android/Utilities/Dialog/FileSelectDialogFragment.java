package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.sentaroh.android.Utilities.LocalMountPoint;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.R;
import com.sentaroh.android.Utilities.SafFile;
import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistAdapter;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistItem;
import com.sentaroh.android.Utilities.Widget.CustomSpinnerAdapter;
import com.sentaroh.android.Utilities.Widget.CustomTextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

/**
 * Source port of the Utilities-1.0.19 aar's FileSelectDialogFragment
 * (phase20 Stage D dialog cluster): the expandable file/directory
 * selector dialog. ZERO live app call sites (aar-internal only — a
 * deprecated sibling of CommonFileSelector kept for the aar's own
 * historical consumers); ported to complete the dialog package
 * boundary per the census (the phase24 jetifier exit needs the
 * Dialog package free of support-era fragment parents). Recovered
 * from the pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md). Support-era parents
 * become androidx.fragment.app per the phase20 standing rule.
 *
 * Aar-resident collaborators (TreeFilelist{Adapter,Item},
 * Widget.{CustomSpinnerAdapter,CustomTextView}) remain aar bytecode
 * until phase22 and are resolvable from app-source at dex time — the
 * phase17 ThemeUtil→aar-R precedent inverted.
 *
 * Upstream quirks FROZEN verbatim (census quirk list):
 * - the custom spinner raw layout ints 17367048/17367058 (=
 *   android.R.layout.simple_spinner_item/simple_dropdown_item_1line;
 *   the phase18 DirectorySelectPreference precedent — raw-int
 *   fidelity, resource ids unverifiable on the JVM);
 * - onSaveInstanceState touches live views via saveViewContents()
 *   with only the mSavedViewContentsValue allocation as guard (the
 *   create-dialog dismissal inside is unconditional) — shipped
 *   crash surface kept identical;
 * - the misspelled SavedViewContentsValue fields mainDailog*
 *   (package-private shape surface, pinned by
 *   DialogClusterConstantsTest);
 * - ApplicationTag string is the WRONG class name on the
 *   CommonFileSelector twin only ("FileSelectDialogFragment" there,
 *   javap-verified; this class's own tag is correct-for-itself —
 *   both twins' tags read the same 24-char literal, kept verbatim);
 * - the empty-if mRestartStatus block in onResume — kept;
 * - KeyEvent raw 66 (KEYCODE_ENTER) swallow in the filename field.
 *
 * LongLogTag: APPLICATION_TAG "FileSelectDialogFragment" is 24 chars
 * (>23) but is kept VERBATIM — it is observable logcat output users
 * may filter on, recovered from the aar bytecode (bytecode ldc
 * string, census §serial-form). Renaming it would silently break
 * log filters targeting the shipped tag (phase18 raw-int-fidelity
 * precedent applied to a string literal).
 */
@SuppressLint("LongLogTag")
public class FileSelectDialogFragment extends DialogFragment {
    private boolean mDebugEnable = false;
    private static final String APPLICATION_TAG = "FileSelectDialogFragment";
    private Dialog mDialog = null;
    private boolean mTerminateRequired = true;
    private Dialog mCreateDirDialog = null;
    private FileSelectDialogFragment mFragment = null;
    private String mDialogTitle = "";
    private String mDialogLocalUrl = "";
    private String mDialogLocalDir = "";
    private String mDialogFileName = "";
    private boolean mDialogEnableCreate = true;
    private boolean mDialogFileOnly = false;
    private boolean mDialogDirectoryOnly = false;
    private boolean mDialogIncludeRoot = false;
    private boolean mDialogHideMp = false;
    private boolean mDialogSingleSelect = true;
    private boolean mDialogMpLimitInternalAndSdcard = false;
    private boolean mDialogSelectedFilePathWithMountPoint = false;
    private boolean mDialogHideHiddenDirsFiles = false;
    private NotifyEvent mNotifyEvent = null;
    private SafManager mSafFileMgr = null;
    private int mRestartStatus = 0;
    private SavedViewContentsValue mSavedViewContentsValue = null;
    private ListView mTreeFileListView = null;
    private TreeFilelistAdapter mTreeFilelistAdapter = null;
    private Spinner mLocalMountPointSpinner = null;
    private ThemeColorList mThemeColorList;

    public static FileSelectDialogFragment newInstance(boolean debug, boolean enableCreate,
            boolean fileOnly, boolean hideMp, boolean includeRoot, boolean singleSelect,
            String lurl, String ldir, String file_name, String title) {
        if (debug) {
            Log.v(APPLICATION_TAG, "newInstance debug=" + debug + ", enableCreate="
                    + enableCreate + ", fileOnly=" + fileOnly + ", title=" + title
                    + ", lurl=" + lurl + ", ldir=" + ldir + ", filename=" + file_name
                    + ", singleSelect=" + singleSelect);
        }
        FileSelectDialogFragment frag = new FileSelectDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putBoolean("debug", debug);
        bundle.putString("title", title);
        bundle.putString("filename", file_name);
        bundle.putString("lurl", lurl);
        bundle.putString("ldir", ldir);
        bundle.putBoolean("enableCreate", enableCreate);
        bundle.putBoolean("fileOnly", fileOnly);
        bundle.putBoolean("directoryOnly", false);
        bundle.putBoolean("includeRoot", includeRoot);
        bundle.putBoolean("hideMp", hideMp);
        bundle.putBoolean("singleSelect", singleSelect);
        bundle.putBoolean("mpInternalSdcard", false);
        bundle.putBoolean("selectedFilePathWithMountPoint", false);
        bundle.putBoolean("hideHiddenDirsFiles", false);
        frag.setArguments(bundle);
        return frag;
    }

    public static FileSelectDialogFragment newInstance(boolean debug, boolean enableCreate,
            boolean fileOnly, boolean hideMp, boolean includeRoot, boolean singleSelect,
            boolean mp_internal_and_sdcard, String lurl, String ldir, String file_name,
            String title) {
        if (debug) {
            Log.v(APPLICATION_TAG, "newInstance debug=" + debug + ", enableCreate="
                    + enableCreate + ", fileOnly=" + fileOnly + ", title=" + title
                    + ", lurl=" + lurl + ", ldir=" + ldir + ", filename=" + file_name
                    + ", singleSelect=" + singleSelect);
        }
        FileSelectDialogFragment frag = new FileSelectDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putBoolean("debug", debug);
        bundle.putString("title", title);
        bundle.putString("filename", file_name);
        bundle.putString("lurl", lurl);
        bundle.putString("ldir", ldir);
        bundle.putBoolean("enableCreate", enableCreate);
        bundle.putBoolean("fileOnly", fileOnly);
        bundle.putBoolean("directoryOnly", false);
        bundle.putBoolean("includeRoot", includeRoot);
        bundle.putBoolean("hideMp", hideMp);
        bundle.putBoolean("singleSelect", singleSelect);
        bundle.putBoolean("mpInternalSdcard", mp_internal_and_sdcard);
        bundle.putBoolean("selectedFilePathWithMountPoint", false);
        bundle.putBoolean("hideHiddenDirsFiles", false);
        frag.setArguments(bundle);
        return frag;
    }

    public static FileSelectDialogFragment newInstance(String lurl, String ldir,
            String file_name, String title) {
        FileSelectDialogFragment frag = new FileSelectDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putBoolean("debug", false);
        bundle.putString("title", title);
        bundle.putString("filename", file_name);
        bundle.putString("lurl", lurl);
        bundle.putString("ldir", ldir);
        bundle.putBoolean("enableCreate", true);
        bundle.putBoolean("fileOnly", false);
        bundle.putBoolean("directoryOnly", false);
        bundle.putBoolean("includeRoot", false);
        bundle.putBoolean("hideMp", false);
        bundle.putBoolean("singleSelect", true);
        bundle.putBoolean("mpInternalSdcard", false);
        bundle.putBoolean("selectedFilePathWithMountPoint", false);
        bundle.putBoolean("hideHiddenDirsFiles", false);
        frag.setArguments(bundle);
        return frag;
    }

    public void setOptionDebug(boolean p) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("debug", p);
        this.setArguments(bundle);
    }

    public void setOptionEnableCreate(boolean enableCreate) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("enableCreate", enableCreate);
        this.setArguments(bundle);
    }

    public void setOptionFileOnly(boolean fileOnly) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("fileOnly", fileOnly);
        this.setArguments(bundle);
    }

    public void setOptionDirectoryOnly(boolean directoryOnly) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("directoryOnly", directoryOnly);
        this.setArguments(bundle);
    }

    public void setOptionIncludeRoot(boolean includeRoot) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("includeRoot", includeRoot);
        this.setArguments(bundle);
    }

    public void setOptionHideMountPoint(boolean hideMp) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("hideMp", hideMp);
        this.setArguments(bundle);
    }

    public void setOptionSingleSelect(boolean singleSelect) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("singleSelect", singleSelect);
        this.setArguments(bundle);
    }

    public void setOptionLimitMountPoint(boolean limit_mp) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("mpInternalSdcard", limit_mp);
        this.setArguments(bundle);
    }

    public void setOptionSelectedFilePathWithMountPoint(boolean with_mp) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("selectedFilePathWithMountPoint", with_mp);
        this.setArguments(bundle);
    }

    public void setHideHiddenDirsFiles(boolean hide_hidden) {
        Bundle bundle = this.getArguments();
        bundle.putBoolean("hideHiddenDirsFiles", hide_hidden);
        this.setArguments(bundle);
    }

    public void setNotifyEvent(NotifyEvent ntfy) {
        this.mNotifyEvent = ntfy;
    }

    public FileSelectDialogFragment() {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "Constructor(Default)");
        }
    }

    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onSaveInstanceState");
        }
        if (outState.isEmpty()) {
            outState.putBoolean("WORKAROUND_FOR_BUG_19917_KEY", true);
        }
        this.saveViewContents();
    }

    public final void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onConfigurationChanged");
        }
        this.reInitViewWidget();
    }

    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onCreateView");
        }
        View view = super.onCreateView(inflater, container, savedInstanceState);
        CommonDialog.setDlgBoxSizeLimit(this.mDialog, true);
        return view;
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle bd = this.getArguments();
        this.mDebugEnable = bd.getBoolean("debug");
        this.mDialogTitle = bd.getString("title");
        String w_fn = bd.getString("filename");
        this.mDialogFileName = w_fn.startsWith("/") ? w_fn.substring(1) : w_fn;
        this.mDialogLocalUrl = bd.getString("lurl");
        this.mDialogLocalDir = bd.getString("ldir");
        this.mDialogEnableCreate = bd.getBoolean("enableCreate");
        this.mDialogFileOnly = bd.getBoolean("fileOnly");
        this.mDialogDirectoryOnly = bd.getBoolean("directoryOnly");
        this.mDialogIncludeRoot = bd.getBoolean("includeRoot");
        this.mDialogHideMp = bd.getBoolean("hideMp");
        this.mDialogSingleSelect = bd.getBoolean("singleSelect");
        this.mDialogMpLimitInternalAndSdcard = bd.getBoolean("mpInternalSdcard");
        this.mDialogSelectedFilePathWithMountPoint =
                bd.getBoolean("selectedFilePathWithMountPoint");
        this.mDialogHideHiddenDirsFiles = bd.getBoolean("hideHiddenDirsFiles");
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onCreate");
        }
        if (savedInstanceState != null) {
            this.mRestartStatus = 2;
        }
        this.mSafFileMgr = new SafManager(this.getActivity().getApplicationContext(),
                this.mDebugEnable);
        this.mFragment = this;
        if (!this.mTerminateRequired && this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "Create=" + this.mDialogEnableCreate + ", FileOnly="
                    + this.mDialogFileOnly + ", IncludeRoot=" + this.mDialogIncludeRoot
                    + ", SingleSelect=" + this.mDialogSingleSelect + ", Title="
                    + this.mDialogTitle + ", lurl=" + this.mDialogLocalUrl + ", ldir="
                    + this.mDialogLocalDir + ", file name=" + this.mDialogFileName);
        }
    }

    public final void onResume() {
        super.onResume();
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onResume restart=" + this.mRestartStatus);
        }
        if (this.mRestartStatus == 1) {
            // empty if block (upstream)
        }
        this.mRestartStatus = 1;
    }

    public final void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onActivityCreated");
        }
    }

    public final void onAttach(Activity activity) {
        super.onAttach(activity);
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onAttach");
        }
    }

    public final void onDetach() {
        super.onDetach();
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onDetach");
        }
    }

    public final void onStart() {
        super.onStart();
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onStart");
        }
        if (this.mTerminateRequired) {
            this.mDialog.cancel();
        }
    }

    public final void onStop() {
        super.onStop();
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onStop");
        }
    }

    public void onDestroyView() {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onDestroyView");
        }
        if (this.getDialog() != null && this.getRetainInstance()) {
            this.getDialog().setDismissMessage(null);
        }
        super.onDestroyView();
    }

    public void onCancel(DialogInterface di) {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onCancel");
        }
        if (!this.mTerminateRequired) {
            Button btnCancel =
                    (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_cancel_btn);
            btnCancel.performClick();
        }
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onDismiss");
        }
        super.onDismiss(di);
    }

    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "onCreateDialog");
        }
        this.mDialog = new Dialog(this.getActivity(),
                ThemeUtil.getAppTheme(this.getActivity()));
        this.mDialog.setCanceledOnTouchOutside(false);
        this.mDialog.requestWindowFeature(1);
        if (!this.mTerminateRequired) {
            this.initViewWidget();
            this.restoreViewContents();
        }
        return this.mDialog;
    }

    private void resetSavedViewContents() {
        this.mSavedViewContentsValue = null;
    }

    private void saveViewContents() {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "saveViewContents");
        }
        this.mSavedViewContentsValue = new SavedViewContentsValue();
        if (this.mCreateDirDialog != null) {
            EditText etDir =
                    (EditText) this.mCreateDirDialog.findViewById(R.id.single_item_input_dir);
            this.mSavedViewContentsValue.createDialogEditText = etDir.getText().toString();
            this.mSavedViewContentsValue.createDialogEditTextSelStart = etDir.getSelectionStart();
            this.mSavedViewContentsValue.createDialogEditTextSelEnd = etDir.getSelectionEnd();
            this.mCreateDirDialog.dismiss();
        }
        EditText file_name =
                (EditText) this.mDialog.findViewById(R.id.file_select_edit_dlg_file_name);
        this.mSavedViewContentsValue.mainDialogFilename = file_name.getText().toString();
        this.mSavedViewContentsValue.mainDialogFilenameSelStart = file_name.getSelectionStart();
        this.mSavedViewContentsValue.mainDialogFilenameTextSelEnd = file_name.getSelectionEnd();
        CustomTextView dir_name =
                (CustomTextView) this.mDialog.findViewById(R.id.file_select_edit_dlg_dir_name);
        this.mSavedViewContentsValue.mainDialogDirName = dir_name.getText().toString();
        this.mSavedViewContentsValue.mainDailogListViewPos[0] =
                this.mTreeFileListView.getFirstVisiblePosition();
        if (this.mTreeFileListView.getChildAt(0) != null) {
            this.mSavedViewContentsValue.mainDailogListViewPos[1] =
                    this.mTreeFileListView.getChildAt(0).getTop();
        }
        this.mSavedViewContentsValue.mainDailogListItems = this.mTreeFilelistAdapter.getDataList();
        this.mSavedViewContentsValue.mainDialogSpinnerPos =
                this.mLocalMountPointSpinner.getSelectedItemPosition();
    }

    private void restoreViewContents() {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "restoreViewContents mSavedViewContentsValue="
                    + this.mSavedViewContentsValue);
        }
        if (this.mSavedViewContentsValue == null) {
            return;
        }
        Handler hndl = new Handler();
        hndl.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (FileSelectDialogFragment.this.mCreateDirDialog != null) {
                    Button btnCreate = (Button) FileSelectDialogFragment.this.mDialog
                            .findViewById(R.id.file_select_edit_dlg_create_btn);
                    btnCreate.performClick();
                    EditText etDir = (EditText) FileSelectDialogFragment.this.mCreateDirDialog
                            .findViewById(R.id.single_item_input_dir);
                    etDir.setText(FileSelectDialogFragment.this.mSavedViewContentsValue
                            .createDialogEditText);
                    etDir.setSelection(
                            FileSelectDialogFragment.this.mSavedViewContentsValue
                                    .createDialogEditTextSelStart,
                            FileSelectDialogFragment.this.mSavedViewContentsValue
                                    .createDialogEditTextSelEnd);
                }
            }
        }, 10L);
        if (this.mSavedViewContentsValue.mainDialogSpinnerPos != -1) {
            this.mLocalMountPointSpinner.setSelection(
                    this.mSavedViewContentsValue.mainDialogSpinnerPos);
        }
        if (this.mSavedViewContentsValue.mainDailogListItems != null) {
            this.mTreeFilelistAdapter.setDataList(
                    this.mSavedViewContentsValue.mainDailogListItems);
            this.mTreeFileListView.setSelectionFromTop(
                    this.mSavedViewContentsValue.mainDailogListViewPos[0],
                    this.mSavedViewContentsValue.mainDailogListViewPos[1]);
        }
        this.resetSavedViewContents();
    }

    private void reInitViewWidget() {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "reInitViewWidget");
        }
        if (!this.mTerminateRequired) {
            Handler hndl = new Handler();
            hndl.post(new Runnable() {
                @Override
                public void run() {
                    FileSelectDialogFragment.this.mDialog.hide();
                    FileSelectDialogFragment.this.saveViewContents();
                    if (FileSelectDialogFragment.this.mDialog.getWindow() != null
                            && FileSelectDialogFragment.this.mDialog.getWindow()
                                    .getCurrentFocus() != null) {
                        FileSelectDialogFragment.this.mDialog.getWindow()
                                .getCurrentFocus().invalidate();
                    }
                    FileSelectDialogFragment.this.initViewWidget();
                    FileSelectDialogFragment.this.restoreViewContents();
                    CommonDialog.setDlgBoxSizeLimit(FileSelectDialogFragment.this.mDialog, true);
                    FileSelectDialogFragment.this.mDialog.onContentChanged();
                    FileSelectDialogFragment.this.mDialog.show();
                }
            });
        }
    }

    public static void setSpinnerBackground(Context c, Spinner spinner,
            boolean theme_is_light) {
        if (theme_is_light) {
            spinner.setBackgroundDrawable(
                    c.getResources().getDrawable(R.drawable.spinner_color_background_light));
        } else {
            spinner.setBackgroundDrawable(
                    c.getResources().getDrawable(R.drawable.spinner_color_background));
        }
    }

    // ResourceType: the 17367048/17367058 raw spinner layout ints below
    // are the verbatim javap-recovered aar constants (= android.R.layout
    // .simple_spinner_item / simple_spinner_dropdown_item, phase18
    // census precedent); NOT substituted — resource-id equality is
    // unverifiable on the JVM (unit-test framework jar reassigns ids
    // sequentially) and a wrong id silently breaks spinner rendering.
    @SuppressLint("ResourceType")
    private void initViewWidget() {
        ArrayList<TreeFilelistItem> tfl;
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "initViewWidget");
            Log.v(APPLICATION_TAG, "Create=" + this.mDialogEnableCreate + ", Title="
                    + this.mDialogTitle + ", lurl=" + this.mDialogLocalUrl + ", ldir="
                    + this.mDialogLocalDir + ", file name=" + this.mDialogFileName);
        }
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.getActivity());
        this.mDialog.setContentView(R.layout.file_select_edit_dlg);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.file_select_edit_dlg_title_view);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        TextView title = (TextView) this.mDialog.findViewById(R.id.file_select_edit_dlg_title);
        title.setTextColor(this.mThemeColorList.title_text_color);
        title.setText(this.mDialogTitle);
        final TextView dlg_msg =
                (TextView) this.mDialog.findViewById(R.id.file_select_edit_dlg_msg);
        Button btnHome = (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_home_dir_btn);
        btnHome.setVisibility(0);
        Button btnCreate =
                (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_create_btn);
        final Button btnOk = (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_ok_btn);
        Button btnCancel =
                (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_cancel_btn);
        Button btnRefresh =
                (Button) this.mDialog.findViewById(R.id.file_select_edit_dlg_refresh_btn);
        LinearLayout ll_dlg_view =
                (LinearLayout) this.mDialog.findViewById(R.id.file_select_edit_dlg_view);
        FragmentActivity context = this.getActivity();
        if (this.mDialogEnableCreate) {
            btnCreate.setVisibility(0);
        }
        this.mLocalMountPointSpinner =
                (Spinner) this.mDialog.findViewById(R.id.file_select_edit_dlg_rdir);
        FileSelectDialogFragment.setSpinnerBackground(context, this.mLocalMountPointSpinner,
                ThemeUtil.isLightThemeUsed(this.getActivity()));
        this.mLocalMountPointSpinner.setVisibility(0);
        CustomSpinnerAdapter adapter = new CustomSpinnerAdapter(context, 17367048);
        adapter.setDropDownViewResource(17367058);
        this.mLocalMountPointSpinner.setPrompt(
                context.getString(R.string.msgs_file_select_edit_local_mount_point));
        this.mLocalMountPointSpinner.setAdapter(adapter);
        int a_no = -1;
        ArrayList<String> ml = LocalMountPoint.getLocalMountPointList(context);
        this.mLocalMountPointSpinner.setOnItemSelectedListener(null);
        if (this.mDialogMpLimitInternalAndSdcard) {
            adapter.add(Environment.getExternalStorageDirectory().toString());
            for (File item : context.getExternalFilesDirs(null)) {
                if (item == null || item.getPath() == null
                        || item.getPath().startsWith(
                                Environment.getExternalStorageDirectory().toString())) {
                    continue;
                }
                adapter.add(item.getPath().substring(0, item.getPath().indexOf("/Android")));
                break;
            }
            this.mLocalMountPointSpinner.setEnabled(true);
            for (int i = 0; i < adapter.getCount(); ++i) {
                if (!((String) adapter.getItem(i)).equals(this.mDialogLocalUrl)) {
                    continue;
                }
                a_no = i;
                break;
            }
            this.mLocalMountPointSpinner.setSelection(a_no);
        } else if (ml.size() == 0) {
            if (this.mDialogIncludeRoot) {
                adapter.add("/");
            }
            adapter.add(this.mDialogLocalUrl);
            this.mLocalMountPointSpinner.setEnabled(false);
        } else {
            int i;
            this.mLocalMountPointSpinner.setEnabled(true);
            if (this.mDialogIncludeRoot) {
                adapter.add("/");
            }
            for (i = 0; i < ml.size(); ++i) {
                adapter.add(ml.get(i));
            }
            for (i = 0; i < ml.size(); ++i) {
                if (!this.mDialogLocalUrl.startsWith(ml.get(i))) {
                    continue;
                }
                a_no = i;
                break;
            }
            this.mLocalMountPointSpinner.setSelection(a_no);
        }
        LinearLayout ll_mp =
                (LinearLayout) this.mDialog.findViewById(R.id.file_select_edit_dlg_mp_view);
        if (this.mDialogHideMp) {
            ll_mp.setVisibility(8);
        } else {
            ll_mp.setVisibility(0);
        }
        this.mTreeFileListView =
                (ListView) this.mDialog.findViewById(R.id.file_select_edit_dlg_listview);
        final CustomTextView dir_name =
                (CustomTextView) this.mDialog.findViewById(R.id.file_select_edit_dlg_dir_name);
        final EditText file_name =
                (EditText) this.mDialog.findViewById(R.id.file_select_edit_dlg_file_name);
        if (!this.mDialogSingleSelect) {
            file_name.setVisibility(8);
        } else {
            file_name.setVisibility(0);
        }
        if (this.mDialogFileOnly) {
            file_name.setVisibility(0);
            file_name.setEnabled(true);
            dir_name.setVisibility(0);
        } else if (this.mDialogDirectoryOnly) {
            file_name.setVisibility(8);
            file_name.setEnabled(false);
            dir_name.setVisibility(0);
            btnHome.setVisibility(0);
        } else {
            file_name.setVisibility(0);
            file_name.setEnabled(true);
            dir_name.setVisibility(0);
            btnHome.setVisibility(0);
        }
        file_name.setOnKeyListener(new View.OnKeyListener() {
            public boolean onKey(View arg0, int keyCode, KeyEvent event) {
                return keyCode == 66;
            }
        });
        this.mTreeFilelistAdapter =
                new TreeFilelistAdapter(context, this.mDialogSingleSelect, true);
        this.mTreeFileListView.setAdapter(this.mTreeFilelistAdapter);
        if (this.mDialogLocalUrl.equals("")) {
            this.mDialogLocalUrl = ml.get(0);
        }
        if ((tfl = this.createLocalFilelist(this.mDialogFileOnly, this.mDialogLocalUrl, ""))
                .size() == 0) {
            tfl.add(new TreeFilelistItem(
                    context.getString(R.string.msgs_file_select_edit_dir_empty)));
        } else {
            this.mTreeFilelistAdapter.setDataList(tfl);
            if (!this.mDialogLocalDir.equals("")) {
                String sel_dir = this.mDialogLocalDir;
                String n_dir = "";
                String e_dir = "";
                n_dir = sel_dir.startsWith("/") ? sel_dir.substring(1) : sel_dir;
                e_dir = n_dir.endsWith("/") ? n_dir.substring(0, n_dir.length() - 1) : n_dir;
                this.selectLocalDirTree(e_dir);
            }
            if (!this.mDialogFileName.equals("")) {
                this.selectLocalDirTreeFile(this.mDialogFileName);
            }
        }
        this.mTreeFileListView.setScrollingCacheEnabled(false);
        this.mTreeFileListView.setScrollbarFadingEnabled(false);
        if (this.mSavedViewContentsValue != null
                && this.mSavedViewContentsValue.mainDialogFilename != null) {
            file_name.setText(this.mSavedViewContentsValue.mainDialogFilename);
            file_name.setSelection(this.mSavedViewContentsValue.mainDialogFilenameSelStart,
                    this.mSavedViewContentsValue.mainDialogFilenameTextSelEnd);
            dir_name.setText(this.mSavedViewContentsValue.mainDialogDirName);
        } else {
            String d_name = this.mDialogLocalDir.equals("")
                    ? this.mDialogLocalUrl + "/"
                    : this.mDialogLocalUrl + this.mDialogLocalDir + "/";
            dir_name.setText(d_name);
            file_name.setText(this.mDialogFileName);
        }
        if (!this.mDialogSingleSelect) {
            btnOk.setEnabled(false);
        }
        NotifyEvent cb_ntfy = new NotifyEvent(context);
        cb_ntfy.setListener(new NotifyEvent.NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                int p = (Integer) o[0];
                boolean p_chk = (Boolean) o[1];
                String turl =
                        (String) FileSelectDialogFragment.this.mLocalMountPointSpinner
                                .getSelectedItem();
                if (FileSelectDialogFragment.this.mDialogSingleSelect) {
                    if (FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(p)
                            .isChecked() && !p_chk && p != -1
                            && FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItem(p).isChecked()) {
                        if (FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(p)
                                .isDir()) {
                            dir_name.setText(turl
                                    + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                            .getDataItem(p).getPath()
                                    + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                            .getDataItem(p).getName() + "/");
                        } else {
                            dir_name.setText(turl
                                    + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                            .getDataItem(p).getPath());
                            file_name.setText(FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItem(p).getName());
                        }
                    }
                    if (FileSelectDialogFragment.this.mDialogFileOnly) {
                        if (file_name.getText().length() > 0) {
                            btnOk.setEnabled(true);
                            FileSelectDialogFragment.this.putDlgMsg(dlg_msg, "");
                        } else {
                            btnOk.setEnabled(false);
                            FileSelectDialogFragment.this.putDlgMsg(dlg_msg,
                                    c.getString(
                                            R.string.msgs_file_select_edit_dlg_filename_not_specified));
                        }
                    } else if (FileSelectDialogFragment.this.mTreeFilelistAdapter
                            .isDataItemIsSelected() || file_name.getText().length() > 0) {
                        btnOk.setEnabled(true);
                        FileSelectDialogFragment.this.putDlgMsg(dlg_msg, "");
                    } else {
                        FileSelectDialogFragment.this.putDlgMsg(dlg_msg,
                                c.getString(
                                        R.string.msgs_file_select_edit_dlg_directory_not_selected));
                        btnOk.setEnabled(false);
                    }
                } else {
                    if (FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(p)
                            .isDir()) {
                        dir_name.setText(turl
                                + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .getDataItem(p).getPath()
                                + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .getDataItem(p).getName() + "/");
                    } else {
                        dir_name.setText(turl
                                + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .getDataItem(p).getPath());
                        file_name.setText(FileSelectDialogFragment.this.mTreeFilelistAdapter
                                .getDataItem(p).getName());
                    }
                    FileSelectDialogFragment.this.putDlgMsg(dlg_msg, "");
                    btnOk.setEnabled(true);
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                boolean checked = false;
                boolean p_chk = (Boolean) o[1];
                if (FileSelectDialogFragment.this.mDialogSingleSelect) {
                    if (p_chk) {
                        for (int i = 0;
                                i < FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .getDataItemCount(); ++i) {
                            if (!FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItem(i).isChecked()) {
                                continue;
                            }
                            checked = true;
                            break;
                        }
                        if (checked) {
                            btnOk.setEnabled(true);
                        } else {
                            btnOk.setEnabled(false);
                        }
                    }
                } else {
                    btnOk.setEnabled(false);
                    for (int i = 0;
                            i < FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItemCount(); ++i) {
                        if (!FileSelectDialogFragment.this.mTreeFilelistAdapter
                                .getDataItem(i).isChecked()) {
                            continue;
                        }
                        btnOk.setEnabled(true);
                        break;
                    }
                }
            }
        });
        this.mTreeFilelistAdapter.setCbCheckListener(cb_ntfy);
        if (this.mDialogLocalUrl.equals(file_name.getText().toString())) {
            btnOk.setEnabled(false);
        }
        if (this.mDialogFileOnly && this.mDialogFileName.equals("")) {
            btnOk.setEnabled(false);
            this.putDlgMsg(dlg_msg,
                    context.getString(R.string.msgs_file_select_edit_dlg_filename_not_specified));
        }
        file_name.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) {
                if (FileSelectDialogFragment.this.mDialogSingleSelect) {
                    if (s.length() != 0) {
                        btnOk.setEnabled(true);
                        FileSelectDialogFragment.this.putDlgMsg(dlg_msg, "");
                    } else {
                        btnOk.setEnabled(false);
                        FileSelectDialogFragment.this.putDlgMsg(dlg_msg,
                                context.getString(
                                        R.string.msgs_file_select_edit_dlg_filename_not_specified));
                    }
                }
            }

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        });
        NotifyEvent ntfy_expand_close = new NotifyEvent(context);
        ntfy_expand_close.setListener(new NotifyEvent.NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                int idx = (Integer) o[0];
                int pos = FileSelectDialogFragment.this.mTreeFilelistAdapter.getItem(idx);
                TreeFilelistItem tfi =
                        FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(pos);
                if (tfi.getName().startsWith("---")) {
                    return;
                }
                String turl =
                        (String) FileSelectDialogFragment.this.mLocalMountPointSpinner
                                .getSelectedItem();
                if (tfi.isDir()) {
                    FileSelectDialogFragment.this.processLocalDirTree(
                            FileSelectDialogFragment.this.mDialogFileOnly, turl, pos, tfi,
                            FileSelectDialogFragment.this.mTreeFilelistAdapter);
                } else {
                    FileSelectDialogFragment.this.mTreeFilelistAdapter
                            .setDataItemIsSelected(pos);
                    dir_name.setText(turl
                            + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItem(pos).getPath());
                    file_name.setText(FileSelectDialogFragment.this.mTreeFilelistAdapter
                            .getDataItem(pos).getName());
                    if (FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(pos)
                            .isDir() && FileSelectDialogFragment.this.mDialogFileOnly) {
                        btnOk.setEnabled(false);
                    } else {
                        btnOk.setEnabled(true);
                    }
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        this.mTreeFilelistAdapter.setExpandCloseListener(ntfy_expand_close);
        this.mTreeFileListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> items, View view, int idx, long id2) {
                int pos = FileSelectDialogFragment.this.mTreeFilelistAdapter.getItem(idx);
                TreeFilelistItem tfi =
                        FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(pos);
                if (tfi.getName().startsWith("---")) {
                    return;
                }
                String turl =
                        (String) FileSelectDialogFragment.this.mLocalMountPointSpinner
                                .getSelectedItem();
                if (tfi.isDir()) {
                    FileSelectDialogFragment.this.processLocalDirTree(
                            FileSelectDialogFragment.this.mDialogFileOnly, turl, pos, tfi,
                            FileSelectDialogFragment.this.mTreeFilelistAdapter);
                } else {
                    FileSelectDialogFragment.this.mTreeFilelistAdapter
                            .setDataItemIsSelected(pos);
                    dir_name.setText(turl
                            + FileSelectDialogFragment.this.mTreeFilelistAdapter
                                    .getDataItem(pos).getPath());
                    file_name.setText(FileSelectDialogFragment.this.mTreeFilelistAdapter
                            .getDataItem(pos).getName());
                    if (FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataItem(pos)
                            .isDir() && FileSelectDialogFragment.this.mDialogFileOnly) {
                        btnOk.setEnabled(false);
                    } else {
                        btnOk.setEnabled(true);
                    }
                }
            }
        });
        this.mTreeFileListView.setOnItemLongClickListener(
                new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> arg0, View arg1, int position,
                    long arg3) {
                return true;
            }
        });
        btnHome.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (FileSelectDialogFragment.this.mLocalMountPointSpinner != null
                        && FileSelectDialogFragment.this.mLocalMountPointSpinner
                                .getSelectedItem() != null) {
                    dir_name.setText(FileSelectDialogFragment.this.mLocalMountPointSpinner
                            .getSelectedItem().toString() + "/");
                }
            }
        });
        final Context contextFinal = context;
        btnCreate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                NotifyEvent ntfy = new NotifyEvent(contextFinal);
                ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                FileSelectDialogFragment.this.fileSelectEditDialogCreateBtn(
                        FileSelectDialogFragment.this.getActivity(), contextFinal,
                        dir_name.getText().toString().substring(0,
                                dir_name.getText().length() - 1),
                        "",
                        FileSelectDialogFragment.this.mLocalMountPointSpinner.getSelectedItem()
                                .toString(),
                        FileSelectDialogFragment.this.mTreeFilelistAdapter, ntfy,
                        FileSelectDialogFragment.this.mTreeFileListView);
            }
        });
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mp = FileSelectDialogFragment.this.mLocalMountPointSpinner
                        .getSelectedItem().toString();
                ArrayList<TreeFilelistItem> tfl2 = FileSelectDialogFragment.this
                        .createLocalFilelist(FileSelectDialogFragment.this.mDialogFileOnly,
                                mp, "");
                if (tfl2.size() < 1) {
                    tfl2.add(new TreeFilelistItem(
                            context.getString(R.string.msgs_file_select_edit_dir_empty)));
                }
                FileSelectDialogFragment.this.mTreeFilelistAdapter.setDataList(tfl2);
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (FileSelectDialogFragment.this.mDialogSingleSelect) {
                    Object[] sl_array = new String[]{
                            dir_name.getText() + file_name.getText().toString()};
                    if (FileSelectDialogFragment.this.mNotifyEvent != null) {
                        FileSelectDialogFragment.this.mNotifyEvent.notifyToListener(true,
                                sl_array);
                    }
                } else {
                    ArrayList<String> sl = new ArrayList<String>();
                    ArrayList<TreeFilelistItem> tfl2 =
                            FileSelectDialogFragment.this.mTreeFilelistAdapter.getDataList();
                    for (TreeFilelistItem li : tfl2) {
                        if (!li.isChecked()) {
                            continue;
                        }
                        // the aar shipped a dead both-arms isDir branch
                        // here (both arms add path+name identically) —
                        // kept verbatim per the port doctrine.
                        if (li.isDir()) {
                            sl.add(li.getPath() + li.getName());
                            continue;
                        }
                        sl.add(li.getPath() + li.getName());
                    }
                    Object[] sl_array = new String[sl.size()];
                    String mp = FileSelectDialogFragment.this.mLocalMountPointSpinner
                            .getSelectedItem().toString();
                    for (int i = 0; i < sl.size(); ++i) {
                        sl_array[i] =
                                FileSelectDialogFragment.this.mDialogSelectedFilePathWithMountPoint
                                        ? mp + sl.get(i) : sl.get(i);
                    }
                    if (FileSelectDialogFragment.this.mNotifyEvent != null) {
                        FileSelectDialogFragment.this.mNotifyEvent.notifyToListener(true,
                                sl_array);
                    }
                }
                FileSelectDialogFragment.this.mFragment.dismiss();
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                FileSelectDialogFragment.this.mFragment.dismiss();
                if (FileSelectDialogFragment.this.mNotifyEvent != null) {
                    FileSelectDialogFragment.this.mNotifyEvent.notifyToListener(false, null);
                }
            }
        });
        Handler hndl = new Handler();
        hndl.postDelayed(new Runnable() {
            @Override
            public void run() {
                FileSelectDialogFragment.this.mLocalMountPointSpinner
                        .setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                            public void onItemSelected(AdapterView<?> parent, View view,
                                    int position, long id2) {
                                Spinner spinner = (Spinner) parent;
                                String turl = (String) spinner.getSelectedItem();
                                ArrayList<TreeFilelistItem> tfl2 =
                                        FileSelectDialogFragment.this.createLocalFilelist(
                                                FileSelectDialogFragment.this.mDialogFileOnly,
                                                turl, "");
                                if (tfl2.size() < 1) {
                                    tfl2.add(new TreeFilelistItem(context.getString(
                                            R.string.msgs_file_select_edit_dir_empty)));
                                }
                                FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .setDataList(tfl2);
                                FileSelectDialogFragment.this.mTreeFilelistAdapter
                                        .notifyDataSetChanged();
                                if (turl.startsWith(
                                        FileSelectDialogFragment.this.mSafFileMgr
                                                .getSdcardRootPath())) {
                                    if (FileSelectDialogFragment.this.mSafFileMgr
                                            .getSdcardRootSafFile() == null) {
                                        btnCreate.setEnabled(false);
                                    } else {
                                        btnCreate.setEnabled(true);
                                    }
                                } else {
                                    btnCreate.setEnabled(true);
                                }
                                dir_name.setText(turl + "/");
                                Handler hndl_sel = new Handler();
                                hndl_sel.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        FileSelectDialogFragment.this.mTreeFileListView
                                                .setSelection(0);
                                    }
                                });
                            }

                            public void onNothingSelected(AdapterView<?> arg0) {
                            }
                        });
            }
        }, 100L);
    }

    // WrongConstant: raw visibility ints inside are the verbatim aar
    // bytecode-literals (0=VISIBLE etc.), family-wide in this port —
    // see the initViewWidget rationale above.
    @SuppressLint("WrongConstant")
    private void putDlgMsg(TextView msg, String txt) {
        if (txt.equals("")) {
            msg.setVisibility(8);
            msg.setText("");
        } else {
            msg.setVisibility(0);
            msg.setText(txt);
        }
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy) {
        if (this.mDebugEnable) {
            Log.v(APPLICATION_TAG, "showDialog");
        }
        this.mTerminateRequired = false;
        this.mNotifyEvent = ntfy;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }

    private void selectLocalDirTree(String sel_dir) {
        String[] a_dir = sel_dir.split("/");
        String turl = (String) this.mLocalMountPointSpinner.getSelectedItem();
        for (int i = 0; i < this.mTreeFilelistAdapter.getDataItemCount(); ++i) {
            TreeFilelistItem tfi = this.mTreeFilelistAdapter.getDataItem(i);
            if (a_dir == null || !tfi.getName().equals(a_dir[0])) {
                continue;
            }
            if (a_dir.length > 1) {
                this.processLocalDirTree(this.mDialogFileOnly, turl, i, tfi,
                        this.mTreeFilelistAdapter);
                this.selectLocalDirTree(sel_dir.replace(a_dir[0] + "/", ""));
                break;
            }
            this.processLocalDirTree(this.mDialogFileOnly, turl, i, tfi,
                    this.mTreeFilelistAdapter);
            this.mTreeFileListView.setSelection(i);
            this.mTreeFilelistAdapter.setDataItemIsSelected(i);
            break;
        }
    }

    private void selectLocalDirTreeFile(String sel_file) {
        for (int i = 0; i < this.mTreeFilelistAdapter.getDataItemCount(); ++i) {
            TreeFilelistItem tfi = this.mTreeFilelistAdapter.getDataItem(i);
            if (!tfi.getName().equals(sel_file)) {
                continue;
            }
            this.mTreeFileListView.setSelection(i);
            this.mTreeFilelistAdapter.setDataItemIsSelected(i);
            break;
        }
    }

    private void processLocalDirTree(boolean fileOnly, String lclurl, int pos,
            TreeFilelistItem tfi, TreeFilelistAdapter tfa) {
        if (tfi.getSubDirItemCount() == 0) {
            return;
        }
        if (tfi.isChildListExpanded()) {
            tfa.hideChildItem(tfi, pos);
        } else if (tfi.isSubDirLoaded()) {
            tfa.reshowChildItem(tfi, pos);
        } else {
            ArrayList<TreeFilelistItem> ntfl =
                    this.createLocalFilelist(fileOnly, lclurl, tfi.getPath() + tfi.getName());
            tfa.addChildItem(tfi, ntfl, pos);
        }
    }

    private ArrayList<TreeFilelistItem> createLocalFilelist(boolean fileOnly, String url,
            String dir) {
        String fp;
        String tdir;
        ArrayList<TreeFilelistItem> tfl = new ArrayList<TreeFilelistItem>();
        if (dir.equals("")) {
            tdir = "/";
            fp = "/";
        } else {
            tdir = dir;
            fp = dir + "/";
        }
        File lf = new File(url + tdir);
        File[] ff = lf.listFiles();
        TreeFilelistItem tfi = null;
        if (ff != null) {
            for (int i = 0; i < ff.length; ++i) {
                File tlf;
                File[] lfl;
                if (ff[i].isHidden() && (!ff[i].isHidden() || this.mDialogHideHiddenDirsFiles)
                        || !ff[i].canRead()) {
                    continue;
                }
                int dirct = 0;
                if (ff[i].isDirectory()
                        && (lfl = (tlf = new File(url + tdir + "/" + ff[i].getName()))
                                .listFiles()) != null) {
                    for (int j = 0; j < lfl.length; ++j) {
                        if (!fileOnly) {
                            if (!lfl[j].isDirectory()) {
                                continue;
                            }
                            ++dirct;
                            continue;
                        }
                        ++dirct;
                    }
                }
                tfi = this.buildTreeFileListItem(ff[i], fp);
                tfi.setSubDirItemCount(dirct);
                if (!fileOnly) {
                    if (!ff[i].isDirectory()) {
                        continue;
                    }
                    tfl.add(tfi);
                    continue;
                }
                tfl.add(tfi);
            }
            Collections.sort(tfl);
        }
        return tfl;
    }

    private TreeFilelistItem buildTreeFileListItem(File fl, String fp) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault());
        String tfs = MiscUtil.convertFileSize(fl.length());
        TreeFilelistItem tfi = null;
        tfi = fl.isDirectory()
                ? new TreeFilelistItem(fl.getName(), sdf.format(fl.lastModified()) + ", ",
                        true, 0L, 0L, false, fl.canRead(), fl.canWrite(), fl.isHidden(), fp, 0)
                : new TreeFilelistItem(fl.getName(),
                        sdf.format(fl.lastModified()) + "," + tfs, false, fl.length(),
                        fl.lastModified(), false, fl.canRead(), fl.canWrite(), fl.isHidden(),
                        fp, 0);
        return tfi;
    }

    private void fileSelectEditDialogCreateBtn(Activity activity, final Context context,
            final String c_dir, String n_dir, final String mp, final TreeFilelistAdapter tfa,
            final NotifyEvent p_ntfy, final ListView lv) {
        this.mCreateDirDialog = new Dialog(activity);
        this.mCreateDirDialog.requestWindowFeature(1);
        this.mCreateDirDialog.setContentView(R.layout.single_item_input_dlg);
        TextView dlg_title =
                (TextView) this.mCreateDirDialog.findViewById(R.id.single_item_input_title);
        dlg_title.setText(context.getString(R.string.msgs_file_select_edit_dlg_create));
        final TextView dlg_msg =
                (TextView) this.mCreateDirDialog.findViewById(R.id.single_item_input_msg);
        TextView dlg_cmp =
                (TextView) this.mCreateDirDialog.findViewById(R.id.single_item_input_name);
        final Button btnOk =
                (Button) this.mCreateDirDialog.findViewById(R.id.single_item_input_ok_btn);
        Button btnCancel =
                (Button) this.mCreateDirDialog.findViewById(R.id.single_item_input_cancel_btn);
        final EditText etDir =
                (EditText) this.mCreateDirDialog.findViewById(R.id.single_item_input_dir);
        dlg_cmp.setText(context
                .getString(R.string.msgs_file_select_edit_parent_directory) + ":" + c_dir);
        CommonDialog.setDlgBoxSizeCompact(this.mCreateDirDialog);
        etDir.setText(n_dir.replaceAll(c_dir, ""));
        btnOk.setEnabled(false);
        etDir.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                if (s.length() > 0) {
                    File lf = new File(c_dir + "/" + s.toString());
                    if (lf.exists()) {
                        btnOk.setEnabled(false);
                        dlg_msg.setText(
                                context.getString(
                                        R.string.msgs_single_item_input_dlg_duplicate_dir));
                    } else {
                        btnOk.setEnabled(true);
                        dlg_msg.setText("");
                    }
                }
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String creat_dir = etDir.getText().toString();
                final String n_path = c_dir + "/" + creat_dir;
                NotifyEvent ntfy = new NotifyEvent(context);
                ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        File lf = new File(n_path);
                        boolean rc_create = false;
                        if (c_dir.startsWith(
                                FileSelectDialogFragment.this.mSafFileMgr
                                        .getSdcardRootPath())) {
                            SafFile sf = FileSelectDialogFragment.this.mSafFileMgr
                                    .createSdcardItem(n_path, true);
                            rc_create = sf.exists();
                        } else {
                            rc_create = lf.mkdirs();
                        }
                        if (!rc_create) {
                            dlg_msg.setText(String.format(
                                    context.getString(
                                            R.string.msgs_file_select_edit_dlg_dir_not_created),
                                    etDir.getText()));
                            return;
                        }
                        String t_path = n_path.replace(mp, "");
                        String[] a_dir = t_path.startsWith("/")
                                ? t_path.substring(1).split("/") : t_path.split("/");
                        String p_dir = "/";
                        String sep = "";
                        for (int i = 0; i < a_dir.length; ++i) {
                            if (a_dir[i] == null || a_dir[i].equals("")) {
                                continue;
                            }
                            FileSelectDialogFragment.this.updateTreeFileList(p_dir,
                                    a_dir[i], mp, tfa, lv);
                            p_dir = p_dir + sep + a_dir[i];
                            sep = "/";
                        }
                        FileSelectDialogFragment.this.mCreateDirDialog.dismiss();
                        FileSelectDialogFragment.this.mCreateDirDialog = null;
                        p_ntfy.notifyToListener(true, new Object[]{etDir.getText().toString()});
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                CommonDialog cd = new CommonDialog(context,
                        FileSelectDialogFragment.this.getFragmentManager());
                cd.showCommonDialog(true, "W",
                        context.getString(
                                R.string.msgs_file_select_edit_confirm_create_directory),
                        n_path, ntfy);
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                FileSelectDialogFragment.this.mCreateDirDialog.dismiss();
                FileSelectDialogFragment.this.mCreateDirDialog = null;
                p_ntfy.notifyToListener(false, null);
            }
        });
        this.mCreateDirDialog.show();
    }

    private void updateTreeFileList(String p_dir, String creat_dir, String r_dir,
            TreeFilelistAdapter tfa, ListView lv) {
        File lf = new File(r_dir + p_dir + creat_dir);
        if (!p_dir.equals("/")) {
            for (int i = tfa.getDataItemCount() - 1; i >= 0; --i) {
                String fp;
                TreeFilelistItem tfi = tfa.getDataItem(i);
                if (!tfi.isDir() || !(fp = tfi.getPath() + tfi.getName())
                        .equalsIgnoreCase(p_dir)) {
                    continue;
                }
                if (tfi.isSubDirLoaded()) {
                    tfa.removeChildItem(tfi, i);
                }
                int sdc = tfa.getDataItem(i).getSubDirItemCount();
                tfa.getDataItem(i).setSubDirItemCount(++sdc);
                this.processLocalDirTree(this.mDialogFileOnly, r_dir, i, tfi, tfa);
                lv.setSelection(i);
            }
        } else {
            if (this.findDirEntry(tfa, "/", creat_dir) >= 0) {
                return;
            }
            boolean found = false;
            for (int i = tfa.getDataItemCount() - 1; i >= 0; --i) {
                TreeFilelistItem tfi = tfa.getDataItem(i);
                String fp = tfi.getPath() + tfi.getName();
                if (!tfi.isDir() || fp.compareToIgnoreCase(p_dir + creat_dir) >= 0) {
                    continue;
                }
                found = true;
                tfi = this.buildTreeFileListItem(lf, "/");
                tfi.setSubDirItemCount(0);
                if (i + 1 > tfa.getDataItemCount()) {
                    tfa.addDataItem(tfi);
                } else {
                    int ip = this.findNextDirEntry(tfa, i + 1);
                    if (ip >= 0) {
                        tfa.insertDataItem(ip, tfi);
                    } else {
                        ip = this.findLastDirEntry(tfa);
                        if (ip >= 0) {
                            tfa.insertDataItem(ip + 1, tfi);
                        } else {
                            tfa.insertDataItem(0, tfi);
                        }
                    }
                }
                tfa.createShowList();
                break;
            }
            if (!found) {
                TreeFilelistItem tfi = this.buildTreeFileListItem(lf, "/");
                tfa.insertDataItem(0, tfi);
            }
        }
    }

    private int findDirEntry(TreeFilelistAdapter tfa, String path, String dir) {
        for (int i = 0; i < tfa.getDataItemCount(); ++i) {
            String sfp;
            String lfp;
            if (!tfa.getDataItem(i).isDir()
                    || !(lfp = tfa.getDataItem(i).getPath() + tfa.getDataItem(i).getName())
                            .equalsIgnoreCase(sfp = path + dir)) {
                continue;
            }
            return i;
        }
        return -1;
    }

    private int findNextDirEntry(TreeFilelistAdapter tfa, int sp) {
        for (int j = sp; j < tfa.getDataItemCount(); ++j) {
            if (!tfa.getDataItem(j).isDir()) {
                continue;
            }
            return j;
        }
        return -1;
    }

    private int findLastDirEntry(TreeFilelistAdapter tfa) {
        for (int j = tfa.getDataItemCount() - 1; j >= 0; --j) {
            if (!tfa.getDataItem(j).isDir()) {
                continue;
            }
            return j;
        }
        return -1;
    }

    class SavedViewContentsValue {
        public String createDialogEditText = null;
        public int createDialogEditTextSelStart = 0;
        public int createDialogEditTextSelEnd = 0;
        public String mainDialogFilename = null;
        public String mainDialogDirName = null;
        public int mainDialogFilenameSelStart = 0;
        public int mainDialogFilenameTextSelEnd = 0;
        public int mainDialogDirNameSelStart = 0;
        public int mainDialogDirNameTextSelEnd = 0;
        public int[] mainDailogListViewPos = new int[]{-1, -1};
        public ArrayList<TreeFilelistItem> mainDailogListItems = null;
        public int mainDialogSpinnerPos = -1;

        SavedViewContentsValue() {
        }
    }
}
