package com.sentaroh.android.Utilities.TreeFilelist;

import android.util.Log;

import java.io.Serializable;

/**
 * Source port of the Utilities-1.0.19 aar's TreeFilelistItem
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md).
 *
 * The file-tree DTO serialised into the file-select dialogs'
 * SavedViewContentsValue state (ArrayList&lt;TreeFilelistItem&gt; + two
 * ints — phase18 boundary note): serialVersionUID is PINNED at 1L
 * for every in-flight dialog state.
 *
 * Upstream quirks FROZEN verbatim:
 * - dump() tags "TreeFileListItem" — the wrong-case log-tag family
 *   (class is TreeFilelistItem), plus the 12-space pad
 *   (id + "            ").substring(0, 12);
 * - setChecked(true) CLEARS triState (checking a tri-state parent
 *   collapses its indeterminate marker); unchecking leaves it;
 * - compareTo prepends "D"/"F" to the PATHS (directory-first on
 *   equal paths, case-insensitive), ties broken on fileName
 *   case-insensitively; fileName==null throws
 *   IllegalArgumentException;
 * - isEncrypted is initialised false with NO setter anywhere — a
 *   read-only false surface in this class.
 */
public class TreeFilelistItem
        implements Serializable,
        Comparable<TreeFilelistItem> {
    private static final long serialVersionUID = 1L;
    private String fileName;
    private String fileCap;
    private boolean isDir = false;
    private boolean isEncrypted = false;
    private long fileLength;
    private long lastModdate;
    private boolean isChecked = false;
    private boolean canRead = false;
    private boolean isHidden = false;
    private boolean canWrite = false;
    private String filePath;
    private boolean childListExpanded = false;
    private int listLevel = 0;
    private boolean hideListItem = false;
    private boolean subDirLoaded = false;
    private int subDirItemCount = 0;
    private boolean triState = false;
    private boolean enableItem = true;

    public void dump(String id) {
        String did = (id + "            ").substring(0, 12);
        Log.v("TreeFileListItem", did + "FileName=" + this.fileName + ", Caption=" + this.fileCap + ", filePath=" + this.filePath);
        Log.v("TreeFileListItem", did + "isDir=" + this.isDir + ", Length=" + this.fileLength + ", lastModdate=" + this.lastModdate + ", isChecked=" + this.isChecked + ", canRead=" + this.canRead + ",canWrite=" + this.canWrite + ", isHidden=" + this.isHidden);
        Log.v("TreeFileListItem", did + "childListExpanded=" + this.childListExpanded + ", listLevel==" + this.listLevel + ", hideListItem=" + this.hideListItem + ", subDirLoaded=" + this.subDirLoaded + ", subDirItemCount=" + this.subDirItemCount + ", triState=" + this.triState + ", enableItem=" + this.enableItem);
    }

    public TreeFilelistItem(String fn) {
        this.fileName = fn;
    }

    public TreeFilelistItem(String fn, String cp, boolean d, long fl, long lm, boolean ic, boolean cr, boolean cw, boolean hd, String fp, int lvl) {
        this.fileName = fn;
        this.fileLength = fl;
        this.fileCap = cp;
        this.isDir = d;
        this.lastModdate = lm;
        this.isChecked = ic;
        this.canRead = cr;
        this.canWrite = cw;
        this.isHidden = hd;
        this.filePath = fp;
        this.listLevel = lvl;
    }

    public String getName() {
        return this.fileName;
    }

    public long getLength() {
        return this.fileLength;
    }

    public String getCap() {
        return this.fileCap;
    }

    public boolean isDir() {
        return this.isDir;
    }

    public long getLastModified() {
        return this.lastModdate;
    }

    public void setLastModified(long p) {
        this.lastModdate = p;
    }

    public boolean isChecked() {
        return this.isChecked;
    }

    public void setChecked(boolean p) {
        this.isChecked = p;
        if (p) {
            this.triState = false;
        }
    }

    public boolean canRead() {
        return this.canRead;
    }

    public boolean canWrite() {
        return this.canWrite;
    }

    public boolean isHidden() {
        return this.isHidden;
    }

    public String getPath() {
        return this.filePath;
    }

    public void setChildListExpanded(boolean p) {
        this.childListExpanded = p;
    }

    public boolean isChildListExpanded() {
        return this.childListExpanded;
    }

    public void setListLevel(int p) {
        this.listLevel = p;
    }

    public int getListLevel() {
        return this.listLevel;
    }

    public boolean isHideListItem() {
        return this.hideListItem;
    }

    public void setHideListItem(boolean p) {
        this.hideListItem = p;
    }

    public void setSubDirItemCount(int p) {
        this.subDirItemCount = p;
    }

    public int getSubDirItemCount() {
        return this.subDirItemCount;
    }

    public boolean isSubDirLoaded() {
        return this.subDirLoaded;
    }

    public void setSubDirLoaded(boolean p) {
        this.subDirLoaded = p;
    }

    public void setTriState(boolean p) {
        this.triState = p;
    }

    public boolean isTriState() {
        return this.triState;
    }

    public void setEnableItem(boolean p) {
        this.enableItem = p;
    }

    public boolean isEnableItem() {
        return this.enableItem;
    }

    public boolean isEncrypted() {
        return this.isEncrypted;
    }

    @Override
    public int compareTo(TreeFilelistItem o) {
        if (this.fileName != null) {
            String cmp_c = "F";
            String cmp_n = "F";
            if (this.isDir) {
                cmp_c = "D";
            }
            if (o.isDir) {
                cmp_n = "D";
            }
            if (!(cmp_c = cmp_c + this.filePath).equals(cmp_n = cmp_n + o.getPath())) {
                return cmp_c.compareToIgnoreCase(cmp_n);
            }
            return this.fileName.compareToIgnoreCase(o.getName());
        }
        throw new IllegalArgumentException();
    }
}
