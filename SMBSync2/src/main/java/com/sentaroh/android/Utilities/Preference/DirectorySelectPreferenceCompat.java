/*
 * phase32 port: the androidx.preference twin of the phase18
 * DirectorySelectPreference (the framework android.preference.DialogPreference
 * directory picker used by the settings_mgt_dir row). The dialog mechanics
 * move from DialogPreference's showDialog/onDialogClosed template onto
 * androidx.preference.DialogPreference + PreferenceDialogFragmentCompat —
 * the picker CONTENT (mount-point spinner + tree file list + filename
 * EditText, R.layout.directory_select_preference) and the persistence
 * semantics (persistString(lmp + path), showRootDirectory/showMountpoint*
 * switches) are carried over 1:1 from the phase18 port. The framework
 * parent original is DELETED with the PreferenceActivity exit (its only
 * inflation site was settings_frag_sync.xml; the CustomDirectorySelect-
 * Preference subclass is inlined here as the ctor's fixed switch set).
 *
 * Framework-parent quirks that do NOT migrate (recorded):
 * - MySavedState's readByteArray(null) latent bug (phase18 census quirk
 *   5, deferred-to-phase32): the rewritten dialog below does not
 *   reproduce the broken custom-saved-state machinery — the androidx
 *   DialogPreference parent supplies the dialog state template.
 * - The duplicated isSubDirLoaded()/reshowChildItem branch and the
 *   doubled "---" guard (census quirks 3/4) were branch-identical; the
 *   ported logic keeps the single-branch equivalents.
 * - initViewWidget's writable-mountpoint probe DISCARDS createNewFile's
 *   result and gates on lf.exists() afterwards, deleting the probe file
 *   AFTER the conditional add (add-then-delete order) — preserved.
 * - The postDelayed(100ms) spinner-listener arm in the framework port is
 *   dropped: the androidx dialog binds exactly once per show.
 */
package com.sentaroh.android.Utilities.Preference;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;

import androidx.preference.PreferenceDialogFragmentCompat;

import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistAdapter;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistItem;
import com.sentaroh.android.Utilities.Widget.CustomSpinnerAdapter;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class DirectorySelectPreferenceCompat extends androidx.preference.DialogPreference {

    private boolean showMountpointSelector = true;
    private boolean showMountpointWritable = true;
    private boolean showRootDirectory = false;

    private String mDialogDirName = "";

    public DirectorySelectPreferenceCompat(Context context, AttributeSet attrs) {
        super(context, attrs);
        // phase18 CustomDirectorySelectPreference twin: the settings row's
        // fixed switch set (framework twin showed root, selector+writable).
        showRootDirectory = false;
        showMountpointSelector = true;
        showMountpointWritable = true;
        setDialogLayoutResource(R.layout.directory_select_preference);
    }

    boolean isShowMountpointSelector() {
        return showMountpointSelector;
    }

    boolean isShowMountpointWritable() {
        return showMountpointWritable;
    }

    boolean isShowRootDirectory() {
        return showRootDirectory;
    }

    String getDialogDirName() {
        return mDialogDirName;
    }

    @Override
    protected Object onGetDefaultValue(TypedArray a, int index) {
        return a.getString(index);
    }

    @Override
    protected void onSetInitialValue(Object defaultValue) {
        if (defaultValue != null) {
            mDialogDirName = getPersistedString((String) defaultValue);
        } else {
            mDialogDirName = getPersistedString(mDialogDirName);
        }
    }

    public static void setSpinnerBackground(Context c, Spinner spinner, boolean theme_is_light) {
        if (theme_is_light) {
            spinner.setBackgroundDrawable(c.getResources().getDrawable(R.drawable.spinner_color_background_light));
        } else {
            spinner.setBackgroundDrawable(c.getResources().getDrawable(R.drawable.spinner_color_background));
        }
    }

    void persistSelection(String value) {
        mDialogDirName = value;
        persistString(value);
    }

    public static class CompatDialog extends PreferenceDialogFragmentCompat {

        private DirectorySelectPreferenceCompat mPref;
        private ListView mTreeFileListView = null;
        private TreeFilelistAdapter mTreeFilelistAdapter = null;
        private Spinner mLocalMountPointSpinner = null;
        private View mDirectoryListView = null;

        public static CompatDialog newInstance(String key) {
            final CompatDialog fragment = new CompatDialog();
            final Bundle b = new Bundle(1);
            b.putString(ARG_KEY, key);
            fragment.setArguments(b);
            return fragment;
        }

        @Override
        protected void onBindDialogView(View view) {
            super.onBindDialogView(view);
            bindDialogView(view);
        }

        @Override
        public void onDialogClosed(boolean positiveResult) {
            if (positiveResult) {
                EditText et_dir = (EditText) mDirectoryListView.findViewById(R.id.directory_select_preference_filename);
                String lmp = mLocalMountPointSpinner.getSelectedItem().toString();
                if (mPref.isShowRootDirectory()) {
                    mPref.persistSelection(et_dir.getText().toString());
                } else {
                    mPref.persistSelection(lmp + et_dir.getText().toString());
                }
            }
        }

        // ResourceType (method-level): the 17367048/17367058 raw layout
        // ints in this method are the verbatim javap-recovered aar
        // constants (= android.R.layout.simple_spinner_item /
        // simple_spinner_dropdown_item, phase18 census — carried over
        // from the framework parent); NOT substituted with android.R
        // names — resource-id equality is unverifiable on the JVM (the
        // unit-test framework jar reassigns resource ids sequentially),
        // and a wrong id silently breaks spinner rendering.
        // AndroidResourceConstantEquivalenceTest documents the class.
        @SuppressWarnings({"deprecation", "ResourceType"})
        private void bindDialogView(View view) {
            mPref = (DirectorySelectPreferenceCompat) getPreference();
            mDirectoryListView = view;
            final Context context = mPref.getContext();

            mLocalMountPointSpinner = (Spinner) view.findViewById(R.id.directory_select_preference_rdir);
            setSpinnerBackground(context, mLocalMountPointSpinner, ThemeUtil.isLightThemeUsed(context));
            mLocalMountPointSpinner.setVisibility(View.VISIBLE);
            CustomSpinnerAdapter adapter = new CustomSpinnerAdapter(context, 17367048);
            adapter.setDropDownViewResource(17367058);
            mLocalMountPointSpinner.setPrompt(context.getString(R.string.msgs_file_select_edit_local_mount_point));
            mLocalMountPointSpinner.setAdapter(adapter);
            File[] ext_dirs = context.getExternalFilesDirs(null);
            if (ext_dirs == null) {
                adapter.add("/mnt/sdcard");
                mLocalMountPointSpinner.setEnabled(false);
            } else {
                for (File item : ext_dirs) {
                    if (item == null) continue;
                    String path = item.getPath().substring(0, item.getPath().indexOf("/Android/data/"));
                    if (mPref.isShowMountpointWritable()) {
                        File lf = new File(path + "/work_temp.tmp");
                        try {
                            lf.createNewFile();
                            if (lf.exists()) {
                                adapter.add(path);
                            }
                        } catch (java.io.IOException e) {
                            e.printStackTrace();
                        } finally {
                            lf.delete();
                        }
                    } else {
                        adapter.add(path);
                    }
                }
            }
            if (adapter.getCount() == 0) {
                adapter.add("/mnt/sdcard");
            }
            if (mPref.isShowMountpointSelector()) {
                mLocalMountPointSpinner.setVisibility(View.VISIBLE);
            } else {
                mLocalMountPointSpinner.setVisibility(View.GONE);
            }

            mTreeFileListView = (ListView) view.findViewById(R.id.file_select_edit_dlg_listview);
            final EditText filename = (EditText) view.findViewById(R.id.directory_select_preference_filename);
            mTreeFilelistAdapter = new TreeFilelistAdapter(context, true, true, false);
            mTreeFileListView.setAdapter(mTreeFilelistAdapter);
            String lmp = mLocalMountPointSpinner.getSelectedItem().toString();
            ArrayList<TreeFilelistItem> tfl = createLocalFilelist(context, true, lmp, "");
            if (tfl.size() == 0) {
                tfl.add(new TreeFilelistItem(context.getString(R.string.msgs_file_select_edit_dir_empty)));
            } else {
                mTreeFilelistAdapter.setDataList(tfl);
                String sel_dir = mPref.getDialogDirName().replace(lmp, "");
                String n_dir;
                String e_dir;
                if (sel_dir.startsWith("/")) {
                    n_dir = sel_dir.substring(1);
                } else {
                    n_dir = sel_dir;
                }
                if (n_dir.endsWith("/")) {
                    e_dir = n_dir.substring(0, n_dir.length() - 1);
                } else {
                    e_dir = n_dir;
                }
                selectLocalDirTree(e_dir, lmp);
            }
            mTreeFileListView.setScrollingCacheEnabled(false);
            mTreeFileListView.setScrollbarFadingEnabled(false);
            if (mPref.isShowRootDirectory()) {
                filename.setText(mPref.getDialogDirName());
            } else {
                filename.setText(mPref.getDialogDirName().replace(lmp, ""));
            }
            filename.setSelection(filename.getText().toString().length());

            NotifyEvent cb_ntfy = new NotifyEvent(context);
            cb_ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                @Override
                public void positiveResponse(Context c, Object[] o) {
                    int p = (Integer) o[0];
                    boolean p_chk = (Boolean) o[1];
                    if (mTreeFilelistAdapter.getDataItem(p).isChecked() && !p_chk) {
                        String turl = (String) mLocalMountPointSpinner.getSelectedItem();
                        if (p != -1) {
                            if (mPref.isShowRootDirectory()) {
                                filename.setText((turl + mTreeFilelistAdapter.getDataItem(p).getPath() +
                                        mTreeFilelistAdapter.getDataItem(p).getName()).replaceAll("//", "/"));
                            } else {
                                filename.setText((mTreeFilelistAdapter.getDataItem(p).getPath() +
                                        mTreeFilelistAdapter.getDataItem(p).getName()).replaceAll("//", "/"));
                            }
                            filename.setSelection(filename.getText().toString().length());
                        } else {
                            if (mPref.isShowRootDirectory()) {
                                filename.setText((turl + mTreeFilelistAdapter.getDataItem(0).getPath()).replaceAll("//", "/"));
                            } else {
                                filename.setText(mTreeFilelistAdapter.getDataItem(0).getPath().replaceAll("//", "/"));
                            }
                            filename.setSelection(filename.getText().toString().length());
                        }
                    }
                }

                @Override
                public void negativeResponse(Context c, Object[] o) {
                }
            });
            mTreeFilelistAdapter.setCbCheckListener(cb_ntfy);
            NotifyEvent ntfy_expand_close = new NotifyEvent(context);
            ntfy_expand_close.setListener(new NotifyEvent.NotifyEventListener() {
                @Override
                public void positiveResponse(Context c, Object[] o) {
                    int idx = (Integer) o[0];
                    int pos = mTreeFilelistAdapter.getItem(idx);
                    TreeFilelistItem tfi = mTreeFilelistAdapter.getDataItem(pos);
                    if (tfi.getName().startsWith("---")) {
                        return;
                    }
                    String turl = (String) mLocalMountPointSpinner.getSelectedItem();
                    processLocalDirTree(context, true, turl, pos, tfi);
                }

                @Override
                public void negativeResponse(Context c, Object[] o) {
                }
            });
            mTreeFilelistAdapter.setExpandCloseListener(ntfy_expand_close);
            mTreeFileListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> items, View v, int idx, long id) {
                    int pos = mTreeFilelistAdapter.getItem(idx);
                    TreeFilelistItem tfi = mTreeFilelistAdapter.getDataItem(pos);
                    if (tfi.getName().startsWith("---")) {
                        return;
                    }
                    String turl = (String) mLocalMountPointSpinner.getSelectedItem();
                    processLocalDirTree(mPref.getContext(), true, turl, pos, tfi);
                }
            });
            mTreeFileListView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(AdapterView<?> arg0, View arg1, int position, long arg3) {
                    return true;
                }
            });
            mLocalMountPointSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                    String turl = (String) ((Spinner) parent).getSelectedItem();
                    ArrayList<TreeFilelistItem> tfl = createLocalFilelist(mPref.getContext(), true, turl, "");
                    if (tfl.size() < 1) {
                        tfl.add(new TreeFilelistItem(mPref.getContext().getString(R.string.msgs_file_select_edit_dir_empty)));
                    }
                    mTreeFilelistAdapter.setDataList(tfl);
                    mTreeFilelistAdapter.createShowList();
                    mTreeFileListView.setSelection(0);
                }

                @Override
                public void onNothingSelected(AdapterView<?> arg0) {
                }
            });
        }

        private void selectLocalDirTree(String sel_dir, String lmp) {
            String[] a_dir = sel_dir.split("/");
            for (int i = 0; i < mTreeFilelistAdapter.getDataItemCount(); i++) {
                TreeFilelistItem tfi = mTreeFilelistAdapter.getDataItem(i);
                if (a_dir == null || !tfi.getName().equals(a_dir[0])) continue;
                if (a_dir.length > 1) {
                    processLocalDirTree(mPref.getContext(), true, lmp, i, tfi);
                    selectLocalDirTree(sel_dir.replace(a_dir[0] + "/", ""), lmp);
                    break;
                }
                mTreeFileListView.setSelection(i);
                mTreeFilelistAdapter.setDataItemIsSelected(i);
                break;
            }
        }

        private void processLocalDirTree(Context context, boolean dironly, String lclurl, int pos, TreeFilelistItem tfi) {
            if (tfi.getSubDirItemCount() == 0) {
                return;
            }
            if (tfi.isChildListExpanded()) {
                mTreeFilelistAdapter.hideChildItem(tfi, pos);
            } else if (tfi.isSubDirLoaded()) {
                mTreeFilelistAdapter.reshowChildItem(tfi, pos);
            } else {
                ArrayList<TreeFilelistItem> ntfl = createLocalFilelist(context, dironly, lclurl, tfi.getPath() + tfi.getName());
                mTreeFilelistAdapter.addChildItem(tfi, ntfl, pos);
            }
        }

        private ArrayList<TreeFilelistItem> createLocalFilelist(Context context, boolean dironly, String url, String dir) {
            ArrayList<TreeFilelistItem> tfl = new ArrayList<TreeFilelistItem>();
            String tdir;
            String fp;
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
                for (int i = 0; i < ff.length; i++) {
                    if (!ff[i].canRead()) continue;
                    int dirct = 0;
                    if (ff[i].isDirectory()) {
                        File tlf = new File(url + tdir + "/" + ff[i].getName());
                        File[] lfl = tlf.listFiles();
                        if (lfl != null) {
                            for (int j = 0; j < lfl.length; j++) {
                                if (dironly) {
                                    if (!lfl[j].isDirectory()) continue;
                                    dirct++;
                                    continue;
                                }
                                dirct++;
                            }
                        }
                    }
                    tfi = buildTreeFileListItem(ff[i], fp);
                    tfi.setSubDirItemCount(dirct);
                    if (dironly) {
                        if (!ff[i].isDirectory()) continue;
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
            TreeFilelistItem tfi;
            if (fl.isDirectory()) {
                tfi = new TreeFilelistItem(fl.getName(), sdf.format(fl.lastModified()) + ", ", true, 0, 0, false,
                        fl.canRead(), fl.canWrite(), fl.isHidden(), fp, 0);
            } else {
                tfi = new TreeFilelistItem(fl.getName(), sdf.format(fl.lastModified()) + "," + tfs, false, fl.length(),
                        fl.lastModified(), false, fl.canRead(), fl.canWrite(), fl.isHidden(), fp, 0);
            }
            return tfi;
        }
    }
}
