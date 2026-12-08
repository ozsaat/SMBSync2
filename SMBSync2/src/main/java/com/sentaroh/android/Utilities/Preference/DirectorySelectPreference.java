package com.sentaroh.android.Utilities.Preference;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcel;
import android.os.Parcelable;
import android.preference.DialogPreference;
import android.preference.Preference;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;

import com.sentaroh.android.Utilities.Dialog.CommonDialog;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistAdapter;
import com.sentaroh.android.Utilities.TreeFilelist.TreeFilelistItem;
import com.sentaroh.android.Utilities.Widget.CustomSpinnerAdapter;

/**
 * Source port of the Utilities-1.0.19 aar's DirectorySelectPreference
 * (phase18 Stage B SAF cluster): the framework-preference directory
 * picker dialog (extends android.preference.DialogPreference — the
 * FRAMEWORK parent stays until phase32's androidx-preference
 * migration, per the phase18 standing rule). Recovered from the
 * pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase18-census.md).
 *
 * Aar-resident collaborators were resolvable from app-source at dex
 * time (TreeFilelist{Adapter,Item}, Widget.CustomSpinnerAdapter,
 * Dialog.CommonDialog — the phase17 ThemeUtil→aar-R precedent) until
 * phase22 ported them all and phase24 deleted the aar outright; the
 * com.sentaroh.android.Utilities.R resource jar it names died with
 * the aar (this class imports the app R since phase24).
 *
 * Upstream quirks FROZEN verbatim (bytecode-verified):
 * - initViewWidget's writable-mountpoint probe DISCARDS createNewFile's
 *   result (pop); the gate is lf.exists() afterwards; delete happens in
 *   finally AFTER the conditional add — add-then-delete order (census
 *   quirk 4).
 * - MySavedState(Parcel) calls source.readByteArray(null) — a latent
 *   upstream bug (framework Parcel.readByteArray writes into the
 *   caller-supplied buffer; null buffer → runtime "bad array lengths"
 *   on restore of a non-empty list). Ported VERBATIM per minimal-diff
 *   doctrine: view-state code path never reached with a non-null list
 *   in the app's current UI flow; flagged here, fix deferred to
 *   phase32 where the saved-state machinery is rewritten wholesale
 *   (census quirk 5).
 * - The double isSubDirLoaded()/reshowChildItem branch in
 *   processLocalDirTree is a genuine duplicated bytecode branch — kept.
 * - The duplicated "---" guard in $3.onItemClick is likewise kept.
 */
public class DirectorySelectPreference extends DialogPreference {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "DirectorySelectPreference";
    private boolean showMountpointSelector = false;
    private boolean showMountpointWritable = false;
    private boolean showRootDirectory = false;
    private boolean showReadOnlyMountPoint = false;
    private ListView mTreeFileListView = null;
    private int mTreeFileListViewPos = 0;
    private TreeFilelistAdapter mTreeFilelistAdapter = null;
    private Spinner mLocalMountPointSpinner = null;
    private int mLocalMountPointSpinnerSelectedPos = 0;
    private ArrayList<TreeFilelistItem> mTreeFilelistArrayList = null;
    private View mDirectoryListView = null;
    private String mDialogDirName = "";

    public void setShowMountpointSelector(boolean show) {
        showMountpointSelector = show;
    }

    public boolean isShowMountpointSelector() {
        return showMountpointSelector;
    }

    public void setShowMountpointWritable(boolean show) {
        showMountpointWritable = show;
    }

    public boolean isShowMountpointWritable() {
        return showMountpointWritable;
    }

    public void setShowRootDirectory(boolean show) {
        showRootDirectory = show;
    }

    public boolean isShowRootDirectory() {
        return showRootDirectory;
    }

    public void setShowReadOnlyMountPoint(boolean show) {
        showReadOnlyMountPoint = show;
    }

    public boolean isShowReadOnlyMountPoint() {
        return showReadOnlyMountPoint;
    }

    public DirectorySelectPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DirectorySelectPreference(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    @Override
    protected Object onGetDefaultValue(TypedArray a, int index) {
        return a.getString(index);
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);
    }

    @Override
    public void onActivityDestroy() {
        super.onActivityDestroy();
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        final Parcelable superState = super.onSaveInstanceState();
        final MySavedState myState = new MySavedState(superState);
        if (mTreeFilelistAdapter != null) {
            myState.tree_file_list = mTreeFilelistAdapter.getDataList();
            myState.mount_point_selection = mLocalMountPointSpinner.getSelectedItemPosition();
            myState.tfl_pos = mTreeFileListView.getFirstVisiblePosition();
        }
        return myState;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (state == null) {
            super.onRestoreInstanceState(state);
            return;
        }
        MySavedState myState = (MySavedState) state;
        mLocalMountPointSpinnerSelectedPos = myState.mount_point_selection;
        mTreeFilelistArrayList = myState.tree_file_list;
        mTreeFileListViewPos = myState.tfl_pos;
        super.onRestoreInstanceState(myState.getSuperState());
    }

    @Override
    protected void onSetInitialValue(boolean restorePersistedValue, Object defaultValue) {
        if (restorePersistedValue) {
            mDialogDirName = getPersistedString(mDialogDirName);
        } else {
            mDialogDirName = (String) defaultValue;
            persistString(mDialogDirName);
        }
    }

    @Override
    protected View onCreateDialogView() {
        mDirectoryListView = initViewWidget();
        return mDirectoryListView;
    }

    @Override
    protected void onDialogClosed(boolean positiveResult) {
        if (positiveResult) {
            EditText et_dir = (EditText) mDirectoryListView.findViewById(R.id.directory_select_preference_filename);
            String lmp = mLocalMountPointSpinner.getSelectedItem().toString();
            if (showRootDirectory) {
                persistString(et_dir.getText().toString());
            } else {
                persistString(lmp + et_dir.getText().toString());
            }
        }
        super.onDialogClosed(positiveResult);
    }

    @Override
    protected void showDialog(Bundle state) {
        super.showDialog(state);
        CommonDialog.setDlgBoxSizeLimit(getDialog(), true);
    }

    public static void setSpinnerBackground(Context c, Spinner spinner, boolean theme_is_light) {
        if (theme_is_light) {
            spinner.setBackgroundDrawable(c.getResources().getDrawable(R.drawable.spinner_color_background_light));
        } else {
            spinner.setBackgroundDrawable(c.getResources().getDrawable(R.drawable.spinner_color_background));
        }
    }

    // ResourceType: the 17367048/17367058 raw layout ints below are the
    // verbatim javap-recovered aar constants (= android.R.layout
    // .simple_spinner_item / simple_spinner_dropdown_item, phase18
    // census); NOT substituted with android.R names — resource-id
    // equality is unverifiable on the JVM (the unit-test framework jar
    // reassigns resource ids sequentially), and a wrong id silently
    // breaks spinner rendering. Suppressed with this rationale.
    @SuppressLint({"InflateParams", "ResourceType"})
    private View initViewWidget() {
        final Context context = getContext();
        mDialogDirName = getPersistedString(mDialogDirName);
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View file_select_view = inflater.inflate(R.layout.directory_select_preference, null);
        mDirectoryListView = file_select_view;
        @SuppressWarnings("unused")
        ThemeColorList tcl = ThemeUtil.getThemeColorList(context);
        mLocalMountPointSpinner = (Spinner) file_select_view.findViewById(R.id.directory_select_preference_rdir);
        setSpinnerBackground(context, mLocalMountPointSpinner, ThemeUtil.isLightThemeUsed(context));
        mLocalMountPointSpinner.setVisibility(View.VISIBLE);
        // raw layout ids — see the ResourceType rationale at the
        // CustomSpinnerAdapter construction below
        CustomSpinnerAdapter adapter = new CustomSpinnerAdapter(context, 17367048);
        adapter.setDropDownViewResource(17367058);
        mLocalMountPointSpinner.setPrompt(context.getString(R.string.msgs_file_select_edit_local_mount_point));
        mLocalMountPointSpinner.setAdapter(adapter);
        mLocalMountPointSpinner.setOnItemSelectedListener(null);
        File[] ext_dirs = context.getExternalFilesDirs(null);
        @SuppressWarnings("unused")
        boolean sel_no = false;
        if (ext_dirs == null) {
            adapter.add("/mnt/sdcard");
            mLocalMountPointSpinner.setEnabled(false);
        } else {
            for (File item : ext_dirs) {
                if (item == null) continue;
                String path = item.getPath().substring(0, item.getPath().indexOf("/Android/data/"));
                if (showMountpointWritable) {
                    File lf = new File(path + "/work_temp.tmp");
                    try {
                        lf.createNewFile();
                        if (lf.exists()) {
                            adapter.add(path);
                        }
                    } catch (IOException e) {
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
        mLocalMountPointSpinner.setOnItemSelectedListener(null);
        mLocalMountPointSpinner.setSelection(mLocalMountPointSpinnerSelectedPos);
        if (showMountpointSelector) {
            mLocalMountPointSpinner.setVisibility(View.VISIBLE);
        } else {
            mLocalMountPointSpinner.setVisibility(View.GONE);
        }
        mTreeFileListView = (ListView) file_select_view.findViewById(R.id.file_select_edit_dlg_listview);
        final EditText filename = (EditText) file_select_view.findViewById(R.id.directory_select_preference_filename);
        mTreeFilelistAdapter = new TreeFilelistAdapter(context, true, true, false);
        mTreeFileListView.setAdapter(mTreeFilelistAdapter);
        String lmp = mLocalMountPointSpinner.getSelectedItem().toString();
        if (mTreeFilelistArrayList == null) {
            mTreeFilelistArrayList = createLocalFilelist(true, lmp, "");
        }
        if (mTreeFilelistArrayList.size() == 0) {
            mTreeFilelistArrayList.add(new TreeFilelistItem(context.getString(R.string.msgs_file_select_edit_dir_empty)));
        } else {
            mTreeFilelistAdapter.setDataList(mTreeFilelistArrayList);
            mTreeFilelistArrayList = null;
            String sel_dir = mDialogDirName.replace(lmp, "");
            String n_dir = "";
            String e_dir = "";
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
            Log.v("", "mp=" + lmp + ", dir=" + mDialogDirName + ", sel=" + e_dir);
            selectLocalDirTree(e_dir);
        }
        mTreeFileListView.setScrollingCacheEnabled(false);
        mTreeFileListView.setScrollbarFadingEnabled(false);
        mTreeFileListView.setSelection(mTreeFileListViewPos);
        if (showRootDirectory) {
            filename.setText(mDialogDirName);
        } else {
            filename.setText(mDialogDirName.replace(lmp, ""));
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
                        if (mTreeFilelistAdapter.getDataItem(p).isChecked()) {
                            if (showRootDirectory) {
                                filename.setText((turl + mTreeFilelistAdapter.getDataItem(p).getPath() +
                                        mTreeFilelistAdapter.getDataItem(p).getName()).replaceAll("//", "/"));
                            } else {
                                filename.setText((mTreeFilelistAdapter.getDataItem(p).getPath() +
                                        mTreeFilelistAdapter.getDataItem(p).getName()).replaceAll("//", "/"));
                            }
                            filename.setSelection(filename.getText().toString().length());
                        }
                    } else {
                        if (showRootDirectory) {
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
                processLocalDirTree(true, turl, pos, tfi, mTreeFilelistAdapter);
            }

            @Override
            public void negativeResponse(Context c, Object[] o) {
            }
        });
        mTreeFilelistAdapter.setExpandCloseListener(ntfy_expand_close);
        mTreeFileListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> items, View view, int idx, long id) {
                int pos = mTreeFilelistAdapter.getItem(idx);
                TreeFilelistItem tfi = mTreeFilelistAdapter.getDataItem(pos);
                if (tfi.getName().startsWith("---")) {
                    return;
                }
                if (tfi.getName().startsWith("---")) {
                    return;
                }
                String turl = (String) mLocalMountPointSpinner.getSelectedItem();
                processLocalDirTree(true, turl, pos, tfi, mTreeFilelistAdapter);
            }
        });
        mTreeFileListView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> arg0, View arg1, int position, long arg3) {
                return true;
            }
        });
        Handler hndl = new Handler();
        hndl.postDelayed(new Runnable() {
            @Override
            public void run() {
                mLocalMountPointSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        Log.v("", "item selected=" + position);
                        Spinner spinner = (Spinner) parent;
                        String turl = (String) spinner.getSelectedItem();
                        ArrayList<TreeFilelistItem> tfl = createLocalFilelist(true, turl, "");
                        if (tfl.size() < 1) {
                            tfl.add(new TreeFilelistItem(context.getString(R.string.msgs_file_select_edit_dir_empty)));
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
        }, 100);
        return file_select_view;
    }

    private void selectLocalDirTree(String sel_dir) {
        String[] a_dir = sel_dir.split("/");
        for (int i = 0; i < mTreeFilelistAdapter.getDataItemCount(); i++) {
            TreeFilelistItem tfi = mTreeFilelistAdapter.getDataItem(i);
            if (a_dir == null || !tfi.getName().equals(a_dir[0])) continue;
            if (a_dir.length > 1) {
                String turl = (String) mLocalMountPointSpinner.getSelectedItem();
                processLocalDirTree(true, turl, i, tfi, mTreeFilelistAdapter);
                selectLocalDirTree(sel_dir.replace(a_dir[0] + "/", ""));
                break;
            }
            mTreeFileListViewPos = i;
            mTreeFilelistAdapter.setDataItemIsSelected(i);
            break;
        }
    }

    private void processLocalDirTree(boolean dironly, String lclurl, int pos, TreeFilelistItem tfi, TreeFilelistAdapter tfa) {
        if (tfi.getSubDirItemCount() == 0) {
            return;
        }
        if (tfi.isChildListExpanded()) {
            tfa.hideChildItem(tfi, pos);
        } else if (tfi.isSubDirLoaded()) {
            tfa.reshowChildItem(tfi, pos);
        } else if (tfi.isSubDirLoaded()) {
            tfa.reshowChildItem(tfi, pos);
        } else {
            ArrayList<TreeFilelistItem> ntfl = createLocalFilelist(dironly, lclurl, tfi.getPath() + tfi.getName());
            tfa.addChildItem(tfi, ntfl, pos);
        }
    }

    private ArrayList<TreeFilelistItem> createLocalFilelist(boolean dironly, String url, String dir) {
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
        TreeFilelistItem tfi = null;
        if (fl.isDirectory()) {
            tfi = new TreeFilelistItem(fl.getName(), sdf.format(fl.lastModified()) + ", ", true, 0, 0, false,
                    fl.canRead(), fl.canWrite(), fl.isHidden(), fp, 0);
        } else {
            tfi = new TreeFilelistItem(fl.getName(), sdf.format(fl.lastModified()) + "," + tfs, false, fl.length(),
                    fl.lastModified(), false, fl.canRead(), fl.canWrite(), fl.isHidden(), fp, 0);
        }
        return tfi;
    }

    private static class MySavedState extends Preference.BaseSavedState {
        public ArrayList<TreeFilelistItem> tree_file_list = null;
        public int mount_point_selection = 0;
        public int tfl_pos = 0;
        public static final Parcelable.Creator<MySavedState> CREATOR = new Parcelable.Creator<MySavedState>() {
            @Override
            public MySavedState createFromParcel(Parcel in) {
                return new MySavedState(in);
            }

            @Override
            public MySavedState[] newArray(int size) {
                return new MySavedState[size];
            }
        };

        public MySavedState(Parcel source) {
            super(source);
            try {
                byte[] buf = null;
                // readByteArray(null) — latent upstream bug frozen verbatim
                // (see class KDoc; framework Parcel.readByteArray writes
                // into the caller-supplied buffer).
                source.readByteArray(buf);
                ByteArrayInputStream bis = new ByteArrayInputStream(buf);
                ObjectInputStream ois = new ObjectInputStream(bis);
                tree_file_list = (ArrayList) ois.readObject();
                mount_point_selection = source.readInt();
                tfl_pos = source.readInt();
            } catch (StreamCorruptedException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            super.writeToParcel(dest, flags);
            ByteArrayOutputStream bos = new ByteArrayOutputStream(100000);
            try {
                ObjectOutputStream oos = new ObjectOutputStream(bos);
                oos.writeObject(tree_file_list);
                oos.close();
                byte[] buf = bos.toByteArray();
                dest.writeByteArray(buf);
                dest.writeInt(mount_point_selection);
                dest.writeInt(tfl_pos);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public MySavedState(Parcelable superState) {
            super(superState);
        }
    }
}
