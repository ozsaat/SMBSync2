package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.ColorFilter;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuff;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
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

import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.SafFile;
import com.sentaroh.android.Utilities.SafManager;
import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;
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
 * Source port of the Utilities-1.0.19 aar's CommonFileSelector
 * (phase20 Stage D dialog cluster): the modern file/directory
 * selector behind CommonDialog's fileSelector* facade (6 live app
 * sites via mCommonDlg) — the ONLY live consumer. Recovered from the
 * pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md — the boundary decision
 * that pulled it into phase20 lives there). Support-era parents
 * become androidx.fragment.app per the phase20 standing rule.
 *
 * The aar binary's org.slf4j references were ASM-remapped to the
 * in-repo Slf4jCompat package by the phase06 repack; the port writes
 * against Slf4jCompat DIRECTLY (same funnel the app's other ported
 * classes use — SafManager precedent).
 *
 * Aar-resident collaborators (TreeFilelist{Adapter,Item},
 * Widget.{CustomSpinnerAdapter,CustomTextView}) remain aar bytecode
 * until phase22 and are resolvable from app-source at dex time — the
 * phase17 ThemeUtil→aar-R precedent inverted.
 *
 * Upstream quirks FROZEN verbatim (census quirk list):
 * - APPLICATION_TAG is the WRONG class name ("FileSelectDialog
 *   Fragment" — copy-paste across the aar's sibling twins); kept;
 * - the custom spinner raw layout ints 17367048/17367058 (phase18
 *   raw-int fidelity precedent);
 * - the empty-if selectCat block; the dead `a_no < 0 && a_no + 1 >
 *   adapter.getCount()` clamp that never fires (a_no starts 0); the
 *   btnCreate null-check list uses setEnabled (not setButtonEnabled)
 *   for the SD/USB guard arms — shipped shape kept;
 * - createLocalFilelist(fileOnly...) spawns a worker THREAD + spin
 *   dialog (CommonDialog.showProgressSpinIndicator) on EVERY dir
 *   navigation — the exact T3-observable surface the device gate
     exercises;
 * - fileSelectEditDialogCreateBtn's SAF create paths guard on
   Build.VERSION.SDK_INT <= 29 (era-consistent with targetSdk 29);
 *   the misspelled log strings ("cretae") kept byte-faithful;
 * - putDlgMsg does NOT toggle visibility (unlike the FileSelect
 *   twin) — sibling divergence frozen per-class;
 * - the SavedViewContentsValue misspelled mainDailog* fields +
 *   okButtonEnabled (shape pinned by DialogClusterConstantsTest).
 */
public class CommonFileSelector extends DialogFragment {
    private boolean mDebugEnable = false;
    private static final String APPLICATION_TAG = "FileSelectDialogFragment";
    private Dialog mDialog = null;
    private boolean mTerminateRequired = true;
    private Dialog mCreateDirDialog = null;
    private MessageDialogFragment mCreateConfirmation;
    private final ArrayList<Dialog> mListingProgress = new ArrayList<>();
    private CommonFileSelector mFragment = null;
    private String mDialogTitle = "";
    private String mDialogLocalMP = "";
    private String mDialogLocalDir = "";
    private String mDialogFileName = "";
    private boolean mDialogEnableCreate = true;
    public static final int DIALOG_SELECT_CATEGORY_UNSPECIFIED = 0;
    public static final int DIALOG_SELECT_CATEGORY_DIRECTORY = 1;
    public static final int DIALOG_SELECT_CATEGORY_FILE = 2;
    private int mDialogSelectCat = 0;
    private boolean mDialogHideMp = false;
    private boolean mDialogIncludeMp = false;
    private boolean mDialogSingleSelect = true;
    private boolean mDialogSelectedFilePathWithMountPoint = false;
    private boolean mDialogHideHiddenDirsFiles = false;
    private NotifyEvent mNotifyEvent = null;
    private SafManager mSafFileMgr = null;
    private int mRestartStatus = 0;
    private Handler mUiHandler = null;
    private static Logger log = LoggerFactory.getLogger(CommonFileSelector.class);
    private ThemeColorList mThemeColorList = null;
    private SavedViewContentsValue mSavedViewContentsValue = null;
    private ListView mTreeFileListView = null;
    private TreeFilelistAdapter mTreeFilelistAdapter = null;
    private Spinner mLocalMountPointSpinner = null;

    public static CommonFileSelector newInstance(boolean debug, boolean enableCreate,
            boolean hideMp, int selectCat, boolean singleSelect, boolean include_mp,
            String lmp, String ldir, String file_name, String title) {
        log.info("newInstance debug=" + debug + ", enableCreate=" + enableCreate
                + ", title=" + title + ", lmp=" + lmp + ", ldir=" + ldir + ", filename="
                + file_name + ", singleSelect=" + singleSelect + ", include_mp=" + include_mp);
        CommonFileSelector frag = new CommonFileSelector();
        Bundle bundle = new Bundle();
        bundle.putBoolean("debug", debug);
        bundle.putString("title", title);
        bundle.putString("filename", file_name);
        bundle.putString("lmp", lmp);
        bundle.putString("ldir", ldir);
        bundle.putBoolean("enableCreate", enableCreate);
        bundle.putInt("selectCat", selectCat);
        bundle.putBoolean("hideMp", hideMp);
        bundle.putBoolean("singleSelect", singleSelect);
        bundle.putBoolean("includeMp", include_mp);
        bundle.putBoolean("selectedFilePathWithMountPoint", false);
        bundle.putBoolean("hideHiddenDirsFiles", false);
        frag.setArguments(bundle);
        return frag;
    }

    public void setNotifyEvent(NotifyEvent ntfy) {
        this.mNotifyEvent = ntfy;
    }

    public CommonFileSelector() {
        log.info("Constructor(Default)");
    }

    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        log.info("onSaveInstanceState");
        if (outState.isEmpty()) {
            outState.putBoolean("WORKAROUND_FOR_BUG_19917_KEY", true);
        }
        if (!mTerminateRequired) this.saveViewContents();
    }

    public final void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        log.info("onConfigurationChanged");
        this.reInitViewWidget();
    }

    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        log.info("onCreateView");
        View view = super.onCreateView(inflater, container, savedInstanceState);
        CommonDialog.setDlgBoxSizeLimit(this.mDialog, true);
        return view;
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.mUiHandler = new Handler();
        Bundle bd = this.getArguments();
        this.mDebugEnable = bd.getBoolean("debug");
        this.mDialogTitle = bd.getString("title");
        String w_fn = bd.getString("filename");
        this.mDialogFileName = w_fn.startsWith("/") ? w_fn.substring(1) : w_fn;
        this.mDialogLocalMP = bd.getString("lmp");
        this.mDialogLocalDir = bd.getString("ldir");
        this.mDialogEnableCreate = bd.getBoolean("enableCreate");
        this.mDialogSelectCat = bd.getInt("selectCat");
        this.mDialogHideMp = bd.getBoolean("hideMp");
        this.mDialogSingleSelect = bd.getBoolean("singleSelect");
        this.mDialogIncludeMp = bd.getBoolean("includeMp");
        this.mDialogSelectedFilePathWithMountPoint =
                bd.getBoolean("selectedFilePathWithMountPoint");
        this.mDialogHideHiddenDirsFiles = bd.getBoolean("hideHiddenDirsFiles");
        log.info("onCreate");
        if (savedInstanceState != null) {
            this.mRestartStatus = 2;
        }
        this.mSafFileMgr = new SafManager(this.getActivity().getApplicationContext(),
                this.mDebugEnable);
        this.mFragment = this;
        if (!this.mTerminateRequired) {
            log.info("Create=" + this.mDialogEnableCreate + ", SelectCat="
                    + this.mDialogSelectCat + ", SingleSelect=" + this.mDialogSingleSelect
                    + ", Title=" + this.mDialogTitle + ", lurl=" + this.mDialogLocalMP
                    + ", ldir=" + this.mDialogLocalDir + ", file name=" + this.mDialogFileName);
        }
    }

    public final void onResume() {
        super.onResume();
        log.info("onResume restart=" + this.mRestartStatus);
        if (this.mRestartStatus == 1) {
            // empty if block (upstream)
        }
        this.mRestartStatus = 1;
    }

    public final void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        log.info("onActivityCreated");
    }

    public final void onAttach(Activity activity) {
        super.onAttach(activity);
        log.info("onAttach");
    }

    public final void onDetach() {
        super.onDetach();
        log.info("onDetach");
    }

    public final void onStart() {
        super.onStart();
        log.info("onStart");
        if (this.mTerminateRequired) {
            this.mDialog.cancel();
        }
    }

    public final void onStop() {
        super.onStop();
        log.info("onStop");
    }

    public void onDestroyView() {
        log.info("onDestroyView");
        // The selector terminates on recreation. A retained create prompt
        // must not keep its input window or call mkdirs on the old path.
        if (mCreateConfirmation != null) {
            mCreateConfirmation.setNotifyEvent(null);
            mCreateConfirmation = null;
        }
        if (mCreateDirDialog != null) {
            mCreateDirDialog.dismiss();
            mCreateDirDialog = null;
        }
        mUiHandler.removeCallbacksAndMessages(null);
        for (Dialog progress : mListingProgress) progress.dismiss();
        mListingProgress.clear();
        if (this.getDialog() != null && this.getRetainInstance()) {
            this.getDialog().setDismissMessage(null);
        }
        super.onDestroyView();
    }

    public void onCancel(DialogInterface di) {
        log.info("onCancel");
        if (!this.mTerminateRequired) {
            Button btnCancel =
                    (Button) this.mDialog.findViewById(R.id.common_file_selector_btn_cancel);
            btnCancel.performClick();
        }
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        log.info("onDismiss");
        super.onDismiss(di);
    }

    public Dialog onCreateDialog(Bundle savedInstanceState) {
        log.info("onCreateDialog");
        this.mDialog = new Dialog(this.getActivity(),
                ThemeUtil.getAppTheme(this.getActivity()));
        this.mDialog.setCanceledOnTouchOutside(false);
        this.mDialog.requestWindowFeature(1);
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.getActivity());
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
        log.info("saveViewContents");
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
                (EditText) this.mDialog.findViewById(R.id.common_file_selector_file_name);
        this.mSavedViewContentsValue.mainDialogFilename = file_name.getText().toString();
        this.mSavedViewContentsValue.mainDialogFilenameSelStart = file_name.getSelectionStart();
        this.mSavedViewContentsValue.mainDialogFilenameTextSelEnd = file_name.getSelectionEnd();
        CustomTextView dir_name =
                (CustomTextView) this.mDialog.findViewById(R.id.common_file_selector_filepath);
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
        Button btnOk = (Button) this.mDialog.findViewById(R.id.common_file_selector_btn_ok);
        this.mSavedViewContentsValue.okButtonEnabled = btnOk.isEnabled();
    }

    private void restoreViewContents() {
        log.info("restoreViewContents mSavedViewContentsValue=" + this.mSavedViewContentsValue);
        if (this.mSavedViewContentsValue == null) {
            return;
        }
        final SavedViewContentsValue sv = this.mSavedViewContentsValue;
        Handler hndl = mUiHandler;
        hndl.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (sv != null && CommonFileSelector.this.mCreateDirDialog != null) {
                    Button btnCreate = (Button) CommonFileSelector.this.mDialog
                            .findViewById(R.id.common_file_selector_create_btn);
                    btnCreate.performClick();
                    EditText etDir = (EditText) CommonFileSelector.this.mCreateDirDialog
                            .findViewById(R.id.single_item_input_dir);
                    etDir.setText(sv.createDialogEditText);
                    etDir.setSelection(sv.createDialogEditTextSelStart,
                            sv.createDialogEditTextSelEnd);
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
        Button btnOk = (Button) this.mDialog.findViewById(R.id.common_file_selector_btn_ok);
        if (this.mSavedViewContentsValue.okButtonEnabled) {
            CommonDialog.setViewEnabled(this.getActivity(), btnOk, true);
        }
        this.resetSavedViewContents();
    }

    private void reInitViewWidget() {
        log.info("reInitViewWidget");
        if (!this.mTerminateRequired) {
            Handler hndl = mUiHandler;
            hndl.post(new Runnable() {
                @Override
                public void run() {
                    CommonFileSelector.this.mDialog.hide();
                    CommonFileSelector.this.saveViewContents();
                    if (CommonFileSelector.this.mDialog.getWindow() != null
                            && CommonFileSelector.this.mDialog.getWindow()
                                    .getCurrentFocus() != null) {
                        CommonFileSelector.this.mDialog.getWindow()
                                .getCurrentFocus().invalidate();
                    }
                    CommonFileSelector.this.initViewWidget();
                    CommonFileSelector.this.restoreViewContents();
                    CommonDialog.setDlgBoxSizeLimit(CommonFileSelector.this.mDialog, true);
                    CommonFileSelector.this.mDialog.onContentChanged();
                    CommonFileSelector.this.mDialog.show();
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

    // ResourceType + WrongConstant: the 17367048/17367058 raw spinner
    // layout ints and the raw visibility ints below are the verbatim
    // javap-recovered aar constants (= android.R.layout
    // .simple_spinner_item / simple_spinner_dropdown_item, phase18
    // census precedent); NOT substituted — resource-id equality is
    // unverifiable on the JVM (unit-test framework jar reassigns ids
    // sequentially) and a wrong id silently breaks spinner rendering.
    // phase33c: era-safe compound-drawable tint (API 21 has no
    // android:drawableTint on Button XML). PorterDuff SRC_IN keeps the
    // glyph's alpha.
    @SuppressLint({"ResourceType", "WrongConstant"})
    private void tintCompoundDrawable(Button btn, int color) {
        android.graphics.drawable.Drawable[] cds = btn.getCompoundDrawables();
        if (cds[0] != null) {
            cds[0].mutate();
            ColorFilter cf = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
            cds[0].setColorFilter(cf);
        }
    }

    @SuppressLint({"ResourceType", "WrongConstant"})
    private void initViewWidget() {
        int i;
        log.info("initViewWidget");
        log.info("Create=" + this.mDialogEnableCreate + ", Title=" + this.mDialogTitle
                + ", lurl=" + this.mDialogLocalMP + ", ldir=" + this.mDialogLocalDir
                + ", file name=" + this.mDialogFileName);
        this.mDialog.setContentView(R.layout.common_file_selector_dlg);
        LinearLayout title_view =
                (LinearLayout) this.mDialog.findViewById(R.id.common_file_selector_dlg_title_view);
        title_view.setBackgroundColor(this.mThemeColorList.title_background_color);
        TextView title = (TextView) this.mDialog.findViewById(R.id.common_file_selector_dlg_title);
        title.setTextColor(this.mThemeColorList.title_text_color);
        title.setText(this.mDialogTitle);
        TextView dlg_msg = (TextView) this.mDialog.findViewById(R.id.common_file_selector_dlg_msg);
        Button btnCreate =
                (Button) this.mDialog.findViewById(R.id.common_file_selector_create_btn);
        Button btnOk = (Button) this.mDialog.findViewById(R.id.common_file_selector_btn_ok);
        Button btnCancel =
                (Button) this.mDialog.findViewById(R.id.common_file_selector_btn_cancel);
        Button btnRefresh =
                (Button) this.mDialog.findViewById(R.id.common_file_selector_refresh_btn);
        final TextView tv_empty =
                (TextView) this.mDialog.findViewById(R.id.common_file_selector_empty);
        Button btnTop = (Button) this.mDialog.findViewById(R.id.common_file_selector_top_btn);
        // phase33c: the legacy dark/light PNG glyph pair collapses to one
        // neutral vector — the branch now selects the TINT (era-safe on
        // API 21: setColorFilter via mutate, not android:drawableTint).
        if (ThemeUtil.isLightThemeUsed(this.getActivity())) {
            btnTop.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ms_vertical_align_top,
                    0, 0, 0);
            tintCompoundDrawable(btnTop, 0xFF404040);
        } else {
            btnTop.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ms_vertical_align_top,
                    0, 0, 0);
            tintCompoundDrawable(btnTop, 0xFFDDDDDD);
        }
        Button btnUp = (Button) this.mDialog.findViewById(R.id.common_file_selector_up_btn);
        if (ThemeUtil.isLightThemeUsed(this.getActivity())) {
            btnUp.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ms_arrow_upward,
                    0, 0, 0);
            tintCompoundDrawable(btnUp, 0xFF404040);
        } else {
            btnUp.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ms_arrow_upward,
                    0, 0, 0);
            tintCompoundDrawable(btnUp, 0xFFDDDDDD);
        }
        LinearLayout ll_dlg_view =
                (LinearLayout) this.mDialog.findViewById(R.id.common_file_selector_dlg_view);
        FragmentActivity activity = this.getActivity();
        if (this.mDialogEnableCreate) {
            btnCreate.setVisibility(0);
        } else {
            btnCreate.setVisibility(8);
        }
        this.mLocalMountPointSpinner =
                (Spinner) this.mDialog.findViewById(R.id.common_file_selector_storage_spinner);
        CommonFileSelector.setSpinnerBackground(activity, this.mLocalMountPointSpinner,
                ThemeUtil.isLightThemeUsed(this.getActivity()));
        this.mLocalMountPointSpinner.setVisibility(0);
        CustomSpinnerAdapter adapter = new CustomSpinnerAdapter(activity, 17367048);
        adapter.setDropDownViewResource(17367058);
        this.mLocalMountPointSpinner.setPrompt(
                activity.getString(R.string.msgs_file_select_edit_local_mount_point));
        this.mLocalMountPointSpinner.setAdapter(adapter);
        int a_no = 0;
        ArrayList<String> ml = new ArrayList<String>();
        SafManager sm = new SafManager(this.getActivity().getApplicationContext(), false);
        File[] fl = this.getActivity().getApplicationContext().getExternalFilesDirs(null);
        if (fl != null && fl.length >= 1) {
            for (i = 0; i < fl.length; ++i) {
                if (fl[i] == null) {
                    continue;
                }
                String fp = fl[i].getPath();
                if (fp.indexOf("/Android/") > 0) {
                    String mp = fp.substring(0, fp.indexOf("/Android/"));
                    if (mp.startsWith("/storage/emulated")) {
                        ml.add(mp);
                        continue;
                    }
                    if (this.mDialogEnableCreate) {
                        if (!mp.equals(sm.getSdcardRootPath())
                                && !mp.equals(sm.getUsbRootPath())) {
                            continue;
                        }
                        ml.add(mp);
                        continue;
                    }
                    ml.add(mp);
                    continue;
                }
                ml.add(fp);
            }
        }
        this.mLocalMountPointSpinner.setOnItemSelectedListener(null);
        if (ml.size() == 0 || this.mDialogHideMp) {
            adapter.add(this.mDialogLocalMP);
            this.mLocalMountPointSpinner.setEnabled(false);
            this.mLocalMountPointSpinner.setSelection(0);
        } else {
            this.mLocalMountPointSpinner.setEnabled(true);
            for (i = 0; i < ml.size(); ++i) {
                boolean dup = false;
                for (int j = 0; j < adapter.getCount(); ++j) {
                    if (!((String) adapter.getItem(j)).equals(ml.get(i))) {
                        continue;
                    }
                    dup = true;
                    break;
                }
                if (dup) {
                    continue;
                }
                adapter.add(ml.get(i));
                if (!this.mDialogLocalMP.equals(ml.get(i))) {
                    continue;
                }
                a_no = adapter.getCount() - 1;
            }
            if (a_no < 0 && a_no + 1 > adapter.getCount()) {
                a_no = 0;
            }
            this.mLocalMountPointSpinner.setSelection(a_no);
        }
        if (this.mDialogHideMp) {
            this.mLocalMountPointSpinner.setVisibility(8);
        } else {
            this.mLocalMountPointSpinner.setVisibility(0);
        }
        this.mTreeFileListView =
                (ListView) this.mDialog.findViewById(R.id.common_file_selector_list);
        final CustomTextView dir_path =
                (CustomTextView) this.mDialog.findViewById(R.id.common_file_selector_filepath);
        LinearLayout ll_dir_name =
                (LinearLayout) this.mDialog.findViewById(R.id.common_file_selector_dir_name_view);
        LinearLayout ll_file_name =
                (LinearLayout) this.mDialog.findViewById(R.id.common_file_selector_file_name_view);
        TextView hdr_file_name =
                (TextView) this.mDialog.findViewById(R.id.common_file_selector_hdr_file_name);
        EditText et_dir_name =
                (EditText) this.mDialog.findViewById(R.id.common_file_selector_dir_name);
        final EditText et_file_name =
                (EditText) this.mDialog.findViewById(R.id.common_file_selector_file_name);
        hdr_file_name.setVisibility(8);
        ll_dir_name.setVisibility(8);
        ll_file_name.setVisibility(0);
        if (!this.mDialogSingleSelect || this.mDialogSelectCat == 0
                || this.mDialogSelectCat == 1 || this.mDialogSelectCat == 2) {
            // empty if block (upstream)
        }
        et_file_name.setOnKeyListener(new View.OnKeyListener() {
            public boolean onKey(View arg0, int keyCode, KeyEvent event) {
                return keyCode == 66;
            }
        });
        this.mTreeFilelistAdapter =
                new TreeFilelistAdapter(activity, this.mDialogSingleSelect, true);
        this.mTreeFilelistAdapter.setDirectorySelectable(this.mDialogSelectCat != 2);
        this.mTreeFilelistAdapter.setSelectable(false);
        this.mTreeFileListView.setAdapter(this.mTreeFilelistAdapter);
        if (this.mDialogLocalMP.equals("")) {
            this.mDialogLocalMP = ml.get(0);
        }
        NotifyEvent ntfy_file_list = new NotifyEvent(activity);
        ntfy_file_list.setListener(new NotifyEvent.NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                ArrayList<TreeFilelistItem> tfl = (ArrayList<TreeFilelistItem>) o[0];
                if (tfl.size() == 0) {
                    tv_empty.setVisibility(0);
                    CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                } else {
                    tv_empty.setVisibility(8);
                    CommonFileSelector.this.mTreeFileListView.setVisibility(0);
                    CommonFileSelector.this.mTreeFilelistAdapter.setDataList(tfl);
                }
                CommonFileSelector.this.mTreeFileListView.setScrollingCacheEnabled(false);
                CommonFileSelector.this.mTreeFileListView.setScrollbarFadingEnabled(false);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                tv_empty.setVisibility(0);
                CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                CommonFileSelector.this.mTreeFileListView.setScrollingCacheEnabled(false);
                CommonFileSelector.this.mTreeFileListView.setScrollbarFadingEnabled(false);
            }
        });
        this.createLocalFilelist(this.mDialogSelectCat == 2, this.mDialogLocalMP,
                this.mDialogLocalDir, ntfy_file_list, false);
        this.mTreeFileListView.setVisibility(4);
        tv_empty.setVisibility(8);
        if (this.mDialogLocalDir.equals("")) {
            this.setTopUpButtonEnabled(false);
        } else {
            this.setTopUpButtonEnabled(true);
        }
        if (this.mSavedViewContentsValue != null
                && this.mSavedViewContentsValue.mainDialogFilename != null) {
            et_file_name.setText(this.mSavedViewContentsValue.mainDialogFilename);
            et_file_name.setSelection(this.mSavedViewContentsValue.mainDialogFilenameSelStart,
                    this.mSavedViewContentsValue.mainDialogFilenameTextSelEnd);
            dir_path.setText(this.mSavedViewContentsValue.mainDialogDirName);
        } else {
            dir_path.setText(this.mDialogLocalMP + "/");
            if (this.mDialogSelectCat == 2) {
                et_file_name.setText(this.mDialogFileName);
            } else {
                et_file_name.setVisibility(8);
                this.mTreeFilelistAdapter.setDirectorySelectable(false);
            }
        }
        if (!this.mDialogSingleSelect) {
            CommonDialog.setButtonEnabled(activity, btnOk, false);
        }
        final NotifyEvent cb_ntfy = new NotifyEvent(activity);
        cb_ntfy.setListener(new NotifyEvent.NotifyEventListener() {
            @Override
            public void positiveResponse(Context c, Object[] o) {
                int p = (Integer) o[0];
                boolean p_chk = (Boolean) o[1];
                String turl =
                        (String) CommonFileSelector.this.mLocalMountPointSpinner
                                .getSelectedItem();
                if (CommonFileSelector.this.mDialogSingleSelect) {
                    if (CommonFileSelector.this.mTreeFilelistAdapter.getDataItem(p)
                            .isChecked() && !p_chk && p != -1
                            && CommonFileSelector.this.mTreeFilelistAdapter
                                    .getDataItem(p).isChecked()) {
                        et_file_name.setText(
                                CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItem(p).getName());
                    }
                    if (CommonFileSelector.this.mDialogSelectCat == 2) {
                        if (et_file_name.getText().length() > 0) {
                            CommonDialog.setButtonEnabled(activity, btnOk, true);
                            CommonFileSelector.this.putDlgMsg(dlg_msg, "");
                        } else {
                            CommonDialog.setButtonEnabled(activity, btnOk, false);
                            CommonFileSelector.this.putDlgMsg(dlg_msg,
                                    activity.getString(
                                            R.string.msgs_file_select_edit_dlg_filename_not_specified));
                        }
                    } else if (CommonFileSelector.this.mTreeFilelistAdapter
                            .isDataItemIsSelected() || et_file_name.getText().length() > 0) {
                        CommonDialog.setButtonEnabled(activity, btnOk, true);
                        CommonFileSelector.this.putDlgMsg(dlg_msg, "");
                    } else {
                        CommonFileSelector.this.putDlgMsg(dlg_msg,
                                activity.getString(
                                        R.string.msgs_file_select_edit_dlg_directory_not_selected));
                        CommonDialog.setButtonEnabled(activity, btnOk, false);
                    }
                } else {
                    if (CommonFileSelector.this.mTreeFilelistAdapter.getDataItem(p)
                            .isDir()) {
                        dir_path.setText(turl
                                + CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItem(p).getPath()
                                + CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItem(p).getName() + "/");
                    } else {
                        dir_path.setText(turl
                                + CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItem(p).getPath());
                        et_file_name.setText(
                                CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItem(p).getName());
                    }
                    CommonFileSelector.this.putDlgMsg(dlg_msg, "");
                    CommonDialog.setButtonEnabled(activity, btnOk, true);
                }
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
                boolean checked = false;
                boolean p_chk = (Boolean) o[1];
                if (CommonFileSelector.this.mDialogSingleSelect) {
                    if (p_chk) {
                        for (int i = 0;
                                i < CommonFileSelector.this.mTreeFilelistAdapter
                                        .getDataItemCount(); ++i) {
                            if (!CommonFileSelector.this.mTreeFilelistAdapter
                                    .getDataItem(i).isChecked()) {
                                continue;
                            }
                            checked = true;
                            break;
                        }
                        if (checked) {
                            CommonDialog.setButtonEnabled(activity, btnOk, true);
                        } else {
                            CommonDialog.setButtonEnabled(activity, btnOk, false);
                        }
                    }
                } else {
                    CommonDialog.setButtonEnabled(activity, btnOk, false);
                    for (int i = 0;
                            i < CommonFileSelector.this.mTreeFilelistAdapter
                                    .getDataItemCount(); ++i) {
                        if (!CommonFileSelector.this.mTreeFilelistAdapter
                                .getDataItem(i).isChecked()) {
                            continue;
                        }
                        CommonDialog.setButtonEnabled(activity, btnOk, true);
                        break;
                    }
                }
            }
        });
        this.mTreeFilelistAdapter.setCbCheckListener(cb_ntfy);
        if (this.mDialogLocalMP.equals(et_file_name.getText().toString())) {
            CommonDialog.setButtonEnabled(activity, btnOk, false);
        }
        if (this.mDialogSelectCat == 2 && this.mDialogFileName.equals("")) {
            CommonDialog.setButtonEnabled(activity, btnOk, false);
            this.putDlgMsg(dlg_msg,
                    activity.getString(R.string.msgs_file_select_edit_dlg_filename_not_specified));
        }
        et_file_name.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) {
                if (CommonFileSelector.this.mDialogSingleSelect) {
                    if (s.length() != 0) {
                        CommonDialog.setButtonEnabled(activity, btnOk, true);
                        CommonFileSelector.this.putDlgMsg(dlg_msg, "");
                    } else {
                        CommonDialog.setButtonEnabled(activity, btnOk, false);
                        CommonFileSelector.this.putDlgMsg(dlg_msg,
                                activity.getString(
                                        R.string.msgs_file_select_edit_dlg_filename_not_specified));
                    }
                }
            }

            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }
        });
        this.mTreeFileListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> items, View view, int idx, long id2) {
                int pos = CommonFileSelector.this.mTreeFilelistAdapter.getItem(idx);
                TreeFilelistItem tfi =
                        CommonFileSelector.this.mTreeFilelistAdapter.getDataItem(pos);
                final String turl =
                        (String) CommonFileSelector.this.mLocalMountPointSpinner
                                .getSelectedItem();
                log.info("TreeFileListView clicked pos=" + pos + ", name=" + tfi.getName());
                if (tfi.isDir()) {
                    if (tfi.getSubDirItemCount() >= 0) {
                        NotifyEvent ntfy = new NotifyEvent(activity);
                        ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                            @Override
                            public void positiveResponse(Context c, Object[] o) {
                                ArrayList<TreeFilelistItem> tfl =
                                        (ArrayList<TreeFilelistItem>) o[0];
                                dir_path.setText((turl
                                        + CommonFileSelector.this.mDialogLocalDir + "/")
                                                .replaceAll("//", "/"));
                                if (tfl.size() == 0) {
                                    tv_empty.setVisibility(0);
                                    CommonFileSelector.this.mTreeFileListView
                                            .setVisibility(8);
                                } else {
                                    tv_empty.setVisibility(8);
                                    CommonFileSelector.this.mTreeFileListView
                                            .setVisibility(0);
                                    CommonFileSelector.this.mTreeFilelistAdapter
                                            .setDataList(tfl);
                                }
                                CommonFileSelector.this.setTopUpButtonEnabled(true);
                            }

                            @Override
                            public void negativeResponse(Context c, Object[] o) {
                            }
                        });
                        CommonFileSelector.this.mDialogLocalDir =
                                tfi.getPath() + tfi.getName();
                        CommonFileSelector.this.createLocalFilelist(
                                CommonFileSelector.this.mDialogSelectCat == 2, turl,
                                CommonFileSelector.this.mDialogLocalDir, ntfy, true);
                    }
                } else {
                    CommonFileSelector.this.mTreeFilelistAdapter.setDataItemIsSelected(pos);
                    et_file_name.setText(
                            CommonFileSelector.this.mTreeFilelistAdapter
                                    .getDataItem(pos).getName());
                    if (CommonFileSelector.this.mTreeFilelistAdapter.getDataItem(pos)
                            .isDir() && CommonFileSelector.this.mDialogSelectCat == 2) {
                        CommonDialog.setButtonEnabled(activity, btnOk, false);
                    } else {
                        CommonDialog.setButtonEnabled(activity, btnOk, true);
                    }
                }
            }
        });
        this.mTreeFileListView.setOnItemLongClickListener(
                new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> items, View view, int idx, long id2) {
                log.info("TreeFileListView long clicked idx=" + idx);
                if (CommonFileSelector.this.mTreeFilelistAdapter.isDirectorySelectable()) {
                    int pos = CommonFileSelector.this.mTreeFilelistAdapter.getItem(idx);
                    TreeFilelistItem tfi =
                            CommonFileSelector.this.mTreeFilelistAdapter.getDataItem(pos);
                    CommonFileSelector.this.mTreeFilelistAdapter.setAllItemUnchecked();
                    tfi.setChecked(true);
                    CommonFileSelector.this.mTreeFilelistAdapter.notifyDataSetChanged();
                    cb_ntfy.notifyToListener(tfi.isChecked(),
                            new Object[]{pos, !tfi.isChecked()});
                }
                return true;
            }
        });
        btnTop.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                log.info("TreeFileListView top button clicked");
                NotifyEvent ntfy_file_list = new NotifyEvent(activity);
                ntfy_file_list.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        ArrayList<TreeFilelistItem> tfl =
                                (ArrayList<TreeFilelistItem>) o[0];
                        CommonFileSelector.this.mDialogLocalDir = "";
                        dir_path.setText(CommonFileSelector.this.mDialogLocalMP
                                + CommonFileSelector.this.mDialogLocalDir + "/");
                        if (tfl.size() == 0) {
                            tv_empty.setVisibility(0);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        } else {
                            tv_empty.setVisibility(8);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(0);
                            CommonFileSelector.this.mTreeFilelistAdapter.setDataList(tfl);
                        }
                        CommonFileSelector.this.setTopUpButtonEnabled(false);
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        tv_empty.setVisibility(0);
                        CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollingCacheEnabled(false);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollbarFadingEnabled(false);
                    }
                });
                CommonFileSelector.this.createLocalFilelist(
                        CommonFileSelector.this.mDialogSelectCat == 2,
                        CommonFileSelector.this.mDialogLocalMP, "", ntfy_file_list, false);
            }
        });
        btnUp.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                log.info("TreeFileListView up button clicked");
                String c_dir = dir_path.getText().toString().substring(0,
                        dir_path.getText().length() - 1);
                String new_dir = c_dir.substring(0, c_dir.lastIndexOf("/"));
                CommonFileSelector.this.mDialogLocalDir =
                        new_dir.replace(CommonFileSelector.this.mDialogLocalMP, "");
                if (CommonFileSelector.this.mDialogLocalDir.equals("")) {
                    dir_path.setText(CommonFileSelector.this.mDialogLocalMP + "/");
                    CommonFileSelector.this.setTopUpButtonEnabled(false);
                } else {
                    dir_path.setText(CommonFileSelector.this.mDialogLocalMP
                            + CommonFileSelector.this.mDialogLocalDir + "/");
                    CommonFileSelector.this.setTopUpButtonEnabled(true);
                }
                NotifyEvent ntfy_file_list = new NotifyEvent(activity);
                ntfy_file_list.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        ArrayList<TreeFilelistItem> tfl =
                                (ArrayList<TreeFilelistItem>) o[0];
                        if (tfl.size() == 0) {
                            tv_empty.setVisibility(0);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        } else {
                            tv_empty.setVisibility(8);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(0);
                            CommonFileSelector.this.mTreeFilelistAdapter.setDataList(tfl);
                        }
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        tv_empty.setVisibility(0);
                        CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollingCacheEnabled(false);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollbarFadingEnabled(false);
                    }
                });
                CommonFileSelector.this.createLocalFilelist(
                        CommonFileSelector.this.mDialogSelectCat == 2,
                        CommonFileSelector.this.mDialogLocalMP,
                        CommonFileSelector.this.mDialogLocalDir, ntfy_file_list, false);
            }
        });
        btnCreate.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                log.info("TreeFileListView create button clicked");
                NotifyEvent ntfy = new NotifyEvent(activity);
                ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        btnRefresh.performClick();
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                CommonFileSelector.this.fileSelectEditDialogCreateBtn(
                        CommonFileSelector.this.getActivity(), activity,
                        dir_path.getText().toString().substring(0,
                                dir_path.getText().length() - 1),
                        "",
                        CommonFileSelector.this.mLocalMountPointSpinner.getSelectedItem()
                                .toString(),
                        CommonFileSelector.this.mTreeFilelistAdapter, ntfy,
                        CommonFileSelector.this.mTreeFileListView);
            }
        });
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                log.info("TreeFileListView refresh button clicked");
                String mp = CommonFileSelector.this.mLocalMountPointSpinner
                        .getSelectedItem().toString();
                NotifyEvent ntfy_file_list = new NotifyEvent(activity);
                ntfy_file_list.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        ArrayList<TreeFilelistItem> tfl =
                                (ArrayList<TreeFilelistItem>) o[0];
                        if (tfl.size() < 1) {
                            tv_empty.setVisibility(0);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        } else {
                            tv_empty.setVisibility(8);
                            CommonFileSelector.this.mTreeFileListView.setVisibility(0);
                        }
                        CommonFileSelector.this.mTreeFilelistAdapter.setDataList(tfl);
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                        tv_empty.setVisibility(0);
                        CommonFileSelector.this.mTreeFileListView.setVisibility(8);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollingCacheEnabled(false);
                        CommonFileSelector.this.mTreeFileListView
                                .setScrollbarFadingEnabled(false);
                    }
                });
                CommonFileSelector.this.createLocalFilelist(
                        CommonFileSelector.this.mDialogSelectCat == 2, mp,
                        CommonFileSelector.this.mDialogLocalDir, ntfy_file_list, false);
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String mp = CommonFileSelector.this.mLocalMountPointSpinner
                        .getSelectedItem().toString();
                if (CommonFileSelector.this.mDialogSingleSelect) {
                    Object[] sl_array = new String[]{mp,
                            CommonFileSelector.this.mDialogLocalDir,
                            CommonFileSelector.this.mDialogSelectCat == 1
                                    ? "" : et_file_name.getText().toString()};
                    log.info("TreeFileListView ok button clicked, name="
                            + CommonFileSelector.this.mDialogLocalDir + "/" + sl_array[2]);
                    if (CommonFileSelector.this.mNotifyEvent != null) {
                        CommonFileSelector.this.mNotifyEvent.notifyToListener(true, sl_array);
                    }
                } else {
                    log.info("TreeFileListView ok button clicked");
                }
                CommonFileSelector.this.mFragment.dismiss();
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                log.info("TreeFileListView cancel button clicked");
                CommonFileSelector.this.mFragment.dismiss();
                if (CommonFileSelector.this.mNotifyEvent != null) {
                    CommonFileSelector.this.mNotifyEvent.notifyToListener(false, null);
                }
            }
        });
        Handler hndl = mUiHandler;
        hndl.postDelayed(new Runnable() {
            @Override
            public void run() {
                CommonFileSelector.this.mLocalMountPointSpinner
                        .setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                            public void onItemSelected(AdapterView<?> parent, View view,
                                    int position, long id2) {
                                Spinner spinner = (Spinner) parent;
                                String turl = (String) spinner.getSelectedItem();
                                ArrayList<TreeFilelistItem> tfl =
                                        CommonFileSelector.this.createLocalFilelist(
                                                CommonFileSelector.this.mDialogSelectCat == 2,
                                                turl, "");
                                if (tfl.size() < 1) {
                                    tfl.add(new TreeFilelistItem(activity.getString(
                                            R.string.msgs_file_select_edit_dir_empty)));
                                }
                                CommonFileSelector.this.mTreeFilelistAdapter
                                        .setDataList(tfl);
                                CommonFileSelector.this.mTreeFilelistAdapter
                                        .notifyDataSetChanged();
                                if (turl.startsWith(
                                        CommonFileSelector.this.mSafFileMgr
                                                .getSdcardRootPath())) {
                                    if (CommonFileSelector.this.mSafFileMgr
                                            .getSdcardRootSafFile() == null
                                            || CommonFileSelector.this.mSafFileMgr
                                                    .getSdcardRootPath()
                                                    .equals("/sdcard_unknown")) {
                                        btnCreate.setEnabled(false);
                                    } else {
                                        btnCreate.setEnabled(true);
                                    }
                                } else if (turl.startsWith(
                                        CommonFileSelector.this.mSafFileMgr
                                                .getUsbRootPath())) {
                                    if (CommonFileSelector.this.mSafFileMgr
                                            .getUsbRootSafFile() == null
                                            || CommonFileSelector.this.mSafFileMgr
                                                    .getUsbRootPath()
                                                    .equals("/unknown_usb")) {
                                        btnCreate.setEnabled(false);
                                    } else {
                                        btnCreate.setEnabled(true);
                                    }
                                } else {
                                    btnCreate.setEnabled(true);
                                }
                                dir_path.setText(turl + "/");
                                Handler hndl_sel = mUiHandler;
                                hndl_sel.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        CommonFileSelector.this.mTreeFileListView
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

    private void setTopUpButtonEnabled(boolean p) {
        Button btnTop = (Button) this.mDialog.findViewById(R.id.common_file_selector_top_btn);
        Button btnUp = (Button) this.mDialog.findViewById(R.id.common_file_selector_up_btn);
        btnUp.setEnabled(p);
        btnTop.setEnabled(p);
        if (p) {
            btnUp.setAlpha(1.0f);
            btnTop.setAlpha(1.0f);
        } else {
            btnUp.setAlpha(0.4f);
            btnTop.setAlpha(0.4f);
        }
    }

    private void putDlgMsg(TextView msg, String txt) {
        if (txt.equals("")) {
            msg.setText("");
        } else {
            msg.setText(txt);
        }
    }

    public void showDialog(FragmentManager fm, Fragment frag, NotifyEvent ntfy) {
        log.info("showDialog");
        this.mTerminateRequired = false;
        this.mNotifyEvent = ntfy;
        FragmentTransaction ft = fm.beginTransaction();
        ft.add(frag, null);
        ft.commitAllowingStateLoss();
    }

    private void createLocalFilelist(final boolean fileOnly, final String url,
            final String dir, final NotifyEvent ntfy, boolean show_pd_circle_delay) {
        final Dialog pd = CommonDialog.showProgressSpinIndicator(this.getActivity());
        mListingProgress.add(pd);
        if (show_pd_circle_delay) {
            this.mUiHandler.post(new Runnable() {
                @Override
                public void run() {
                    pd.show();
                }
            });
        } else {
            pd.show();
        }
        Thread th = new Thread() {
            @Override
            public void run() {
                log.info("createLocalFilelist Thread started");
                final ArrayList<TreeFilelistItem> tfl =
                        CommonFileSelector.this.createLocalFilelist(fileOnly, url, dir);
                log.info("createLocalFilelist Thread ended");
                CommonFileSelector.this.mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!mListingProgress.remove(pd)) return;
                        pd.dismiss();
                        ntfy.notifyToListener(true, new Object[]{tfl});
                    }
                });
            }
        };
        th.start();
    }

    private ArrayList<TreeFilelistItem> createLocalFilelist(boolean fileOnly, String url,
            String dir) {
        String fp;
        String tdir;
        log.info("createLocalFilelist entered, url=" + url + ", dir=" + dir);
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
        if (ff != null) {
            log.info("createLocalFilelist list file size=" + ff.length);
            for (int i = 0; i < ff.length; ++i) {
                File tlf;
                File[] lfl;
                if (ff[i].isHidden() && (!ff[i].isHidden() || this.mDialogHideHiddenDirsFiles)
                        || !ff[i].canRead()) {
                    continue;
                }
                int dirct = 0;
                if (ff[i].isDirectory()
                        && (lfl = (tlf = new File(lf.getPath() + "/" + ff[i].getName()))
                                .listFiles()) != null) {
                    log.info("createLocalFilelist sub dir=" + tlf.getPath()
                            + ", count=" + lfl.length);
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
                TreeFilelistItem tfi = this.buildTreeFileListItem(ff[i], fp);
                tfi.setSubDirItemCount(dirct);
                if (ff[i].isDirectory()) {
                    tfl.add(tfi);
                    continue;
                }
                if (!fileOnly) {
                    tfi.setEnableItem(false);
                }
                tfl.add(tfi);
            }
            Collections.sort(tfl);
        }
        log.info("createLocalFilelist ended, file list size=" + tfl.size());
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

    @SuppressLint("WrongConstant")
    private void fileSelectEditDialogCreateBtn(final Activity activity, final Context context,
            final String c_dir, String n_dir, final String mp, TreeFilelistAdapter tfa,
            final NotifyEvent p_ntfy, ListView lv) {
        this.mCreateDirDialog = new Dialog(activity);
        this.mCreateDirDialog.requestWindowFeature(1);
        this.mCreateDirDialog.setContentView(R.layout.single_item_input_dlg);
        TextView dlg_title =
                (TextView) this.mCreateDirDialog.findViewById(R.id.single_item_input_title);
        dlg_title.setText(context.getString(R.string.msgs_file_select_edit_dlg_create));
        final TextView dlg_msg =
                (TextView) this.mCreateDirDialog.findViewById(R.id.single_item_input_msg);
        // WrongConstant: raw visibility ints (0=VISIBLE etc.) are the
        // verbatim aar bytecode-literals, family-wide in this port —
        // see the initViewWidget rationale above.
        dlg_msg.setVisibility(0);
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
        CommonDialog.setButtonEnabled(activity, btnOk, false);
        etDir.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(Editable s) {
                if (s.length() > 0) {
                    File lf = new File(c_dir + "/" + s.toString());
                    if (lf.exists()) {
                        CommonDialog.setButtonEnabled(activity, btnOk, false);
                        dlg_msg.setText(
                                context.getString(
                                        R.string.msgs_single_item_input_dlg_duplicate_dir));
                    } else {
                        CommonDialog.setButtonEnabled(activity, btnOk, true);
                        dlg_msg.setText("");
                    }
                }
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String creat_dir = etDir.getText().toString();
                final String n_path = c_dir + "/" + creat_dir;
                NotifyEvent ntfy = new NotifyEvent(null);
                ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                    @Override
                    public void positiveResponse(Context c, Object[] o) {
                        SafFile sf;
                        File lf = new File(n_path);
                        boolean rc_create = false;
                        if (c_dir.startsWith(
                                CommonFileSelector.this.mSafFileMgr.getSdcardRootPath())
                                && Build.VERSION.SDK_INT <= 29) {
                            sf = CommonFileSelector.this.mSafFileMgr
                                    .createSdcardItem(n_path, true);
                            if (sf == null) {
                                CommonDialog cd = new CommonDialog(context,
                                        CommonFileSelector.this.getFragmentManager());
                                String error_msg =
                                        "SafRoot=" + CommonFileSelector.this.mSafFileMgr
                                                .getSdcardRootSafFile() + "\n"
                                                + CommonFileSelector.this.mSafFileMgr
                                                        .getLastErrorMessage();
                                cd.showCommonDialog(false, "W",
                                        "SdcardSafFile cretae error", error_msg, null);
                                dlg_msg.setText("SafFile create Error");
                                log.info("fileSelectEditDialogCreateBtn SdcardSafFile"
                                        + " cretae error+\n" + error_msg);
                                return;
                            }
                            rc_create = sf.exists();
                        } else if (c_dir.startsWith(
                                CommonFileSelector.this.mSafFileMgr.getUsbRootPath())
                                && Build.VERSION.SDK_INT <= 29) {
                            sf = CommonFileSelector.this.mSafFileMgr
                                    .createUsbItem(n_path, true);
                            if (sf == null) {
                                CommonDialog cd = new CommonDialog(context,
                                        CommonFileSelector.this.getFragmentManager());
                                String error_msg =
                                        "SafRoot=" + CommonFileSelector.this.mSafFileMgr
                                                .getUsbRootSafFile() + "\n"
                                                + CommonFileSelector.this.mSafFileMgr
                                                        .getLastErrorMessage();
                                cd.showCommonDialog(false, "W",
                                        "UsbSafFile cretae error", error_msg, null);
                                dlg_msg.setText("SafFile create Error");
                                log.info("fileSelectEditDialogCreateBtn UsbSafFile"
                                        + " cretae error+\n" + error_msg);
                                return;
                            }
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
                            p_dir = p_dir + sep + a_dir[i];
                            sep = "/";
                        }
                        log.info("fileSelectEditDialogCreateBtn Directory cretaed name="
                                + n_path);
                        CommonFileSelector.this.mCreateDirDialog.dismiss();
                        p_ntfy.notifyToListener(true, new Object[]{etDir.getText().toString()});
                    }

                    @Override
                    public void negativeResponse(Context c, Object[] o) {
                    }
                });
                mCreateConfirmation = MessageDialogFragment.newInstance(true, "W",
                        context.getString(R.string.msgs_file_select_edit_confirm_create_directory),
                        n_path);
                mCreateConfirmation.showDialog(getChildFragmentManager(), mCreateConfirmation, ntfy);
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                CommonFileSelector.this.mCreateDirDialog.dismiss();
                p_ntfy.notifyToListener(false, null);
            }
        });
        this.mCreateDirDialog.show();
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
        public boolean okButtonEnabled = false;

        SavedViewContentsValue() {
        }
    }
}
