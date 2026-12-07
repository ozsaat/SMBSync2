package com.sentaroh.android.Utilities.TreeFilelist;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Source port of the Utilities-1.0.19 aar's TreeFilelistAdapter
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The expandable
 * file-tree list adapter behind the SAF/file-select dialogs.
 *
 * Upstream quirks FROZEN verbatim:
 * - the TYPO field name mPrimayTextColor survives javap — freeze;
 * - ViewHolder declares 13 fields incl. ll_view, which getView
 *   NEVER assigns — dead member kept (member-diff parity);
 * - "---"-prefixed names are separator pseudo-entries (all
 *   interactive widgets hidden, no indent, no cap split);
 * - the cap-split contract: "date,size" (comma-joined) with
 *   cap[0].substring(0,10)/substring(11) — a cap without a comma
 *   takes the AIOOBE; the legal-empty caps are "" AND " " (one
 *   space);
 * - spacer indent unit is 15 DIP per list level (toPixel);
 * - single-select getView loop clears ALL checks on every bind of
 *   a checked radio (runs every getView, shipped shape);
 * - setButton reentrancy latch enableListener + cb_ntfy payload
 *   {data_item_pos, PRE-set c_chk};
 * - anonymous numbering $1..$4: iv_expand clicker, ll_expand_view
 *   clicker, cb_cb1 checker, rb_rb1 checker (javap ctor shapes
 *   (Adapter,int)x2, (Adapter,Item,int)x2).
 */
public class TreeFilelistAdapter
        extends BaseAdapter {
    private Context mContext;
    private ArrayList<Integer> mShowItems = new ArrayList<Integer>();
    private ArrayList<TreeFilelistItem> mDataItems = null;
    private boolean mSingleSelectMode = false;
    private boolean mShowLastModified = true;
    private boolean mSetColor = true;
    private boolean mSelectableDirectory = true;
    private boolean mSelectableFile = true;
    private int[] mIconImage = new int[]{R.drawable.cc_expanded, R.drawable.cc_collapsed, R.drawable.cc_folder, R.drawable.cc_sheet, R.drawable.cc_blank};
    private boolean mSelectable = true;
    private ThemeColorList mThemeColorList;
    private NotifyEvent mNotifyExpand = null;
    private NotifyEvent cb_ntfy = null;
    private boolean enableListener = true;
    private ColorStateList mPrimayTextColor = null;

    public TreeFilelistAdapter(Context c) {
        this.mContext = c;
        this.mDataItems = new ArrayList<TreeFilelistItem>();
        this.initTextColor();
    }

    public TreeFilelistAdapter(Context c, boolean singleSelectMode, boolean showLastModified) {
        this.mContext = c;
        this.mSingleSelectMode = singleSelectMode;
        this.mShowLastModified = showLastModified;
        this.mDataItems = new ArrayList<TreeFilelistItem>();
        this.initTextColor();
    }

    public TreeFilelistAdapter(Context c, boolean singleSelectMode, boolean showLastModified, boolean set_color) {
        this.mContext = c;
        this.mSingleSelectMode = singleSelectMode;
        this.mShowLastModified = showLastModified;
        this.mDataItems = new ArrayList<TreeFilelistItem>();
        this.mSetColor = set_color;
        this.initTextColor();
    }

    private void initTextColor() {
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.mContext);
        if (ThemeUtil.isLightThemeUsed(this.mContext)) {
            this.mIconImage[0] = R.drawable.cc_expanded_dark;
            this.mIconImage[1] = R.drawable.cc_collapsed_dark;
        }
    }

    public void setDirectorySelectable(boolean p) {
        this.mSelectableDirectory = p;
    }

    public boolean isDirectorySelectable() {
        return this.mSelectableDirectory;
    }

    public void setFileSelectable(boolean p) {
        this.mSelectableFile = p;
    }

    public boolean isFileSelectable() {
        return this.mSelectableFile;
    }

    public int getCount() {
        return this.mShowItems.size();
    }

    public Integer getItem(int arg0) {
        return this.mShowItems.get(arg0);
    }

    public long getItemId(int arg0) {
        return this.mShowItems.get(arg0).intValue();
    }

    public ArrayList<TreeFilelistItem> getDataList() {
        return this.mDataItems;
    }

    public void setSelectable(boolean selectable) {
        this.mSelectable = selectable;
    }

    public boolean isSelectable() {
        return this.mSelectable;
    }

    public void setDataList(ArrayList<TreeFilelistItem> fl) {
        this.mDataItems = fl;
        this.createShowList();
    }

    public void setShowLastModified(boolean p) {
        this.mShowLastModified = p;
    }

    public void setSingleSelectMode(boolean p) {
        this.mSingleSelectMode = p;
    }

    public void setDataItemIsSelected(int pos) {
        if (this.mSingleSelectMode) {
            this.setAllItemUnchecked();
            this.mDataItems.get(pos).setChecked(true);
        } else {
            this.mDataItems.get(pos).setChecked(!this.mDataItems.get(pos).isChecked());
        }
        this.createShowList();
    }

    public void setDataItemIsUnselected(int pos) {
        this.mDataItems.get(pos).setChecked(false);
        this.createShowList();
    }

    public boolean isDataItemIsSelected() {
        boolean result = false;
        for (int i = 0; i < this.mDataItems.size(); ++i) {
            if (!this.mDataItems.get(i).isChecked()) continue;
            result = true;
            break;
        }
        return result;
    }

    public void setAllItemUnchecked() {
        for (int i = 0; i < this.mDataItems.size(); ++i) {
            this.mDataItems.get(i).setChecked(false);
        }
    }

    public boolean isSingleSelectMode() {
        return this.mSingleSelectMode;
    }

    public void removeDataItem(int dc) {
        this.mDataItems.remove(dc);
        this.createShowList();
        this.notifyDataSetChanged();
    }

    public void removeDataItem(TreeFilelistItem fi) {
        this.mDataItems.remove(fi);
        this.createShowList();
        this.notifyDataSetChanged();
    }

    public void replaceDataItem(int i, TreeFilelistItem fi) {
        this.mDataItems.set(i, fi);
        this.notifyDataSetChanged();
    }

    public int getDataItemCount() {
        return this.mDataItems.size();
    }

    public void addDataItem(TreeFilelistItem fi) {
        this.mDataItems.add(fi);
        this.notifyDataSetChanged();
    }

    public void insertDataItem(int i, TreeFilelistItem fi) {
        this.mDataItems.add(i, fi);
        this.notifyDataSetChanged();
    }

    public TreeFilelistItem getDataItem(int i) {
        return this.mDataItems.get(i);
    }

    public void createShowList() {
        this.mShowItems.clear();
        if (this.mDataItems != null) {
            for (int i = 0; i < this.mDataItems.size(); ++i) {
                if (this.mDataItems.get(i).isHideListItem()) continue;
                this.mShowItems.add(i);
            }
        }
        this.notifyDataSetChanged();
    }

    public void hideChildItem(TreeFilelistItem pfi, int cp) {
        TreeFilelistItem tfi;
        int sn = pfi.getListLevel() + 1;
        for (int i = cp + 1; i < this.getDataItemCount() && (tfi = this.getDataItem(i)).getListLevel() >= sn; ++i) {
            tfi.setHideListItem(true);
        }
        pfi.setChildListExpanded(false);
        this.createShowList();
    }

    public void removeChildItem(TreeFilelistItem pfi, int cp) {
        int i;
        int sn = pfi.getListLevel() + 1;
        // List-typed (not ArrayList): the aar's ECJ emitted
        // invokeinterface java/util/List.* here — instruction shape
        // preserved by typing the local as the interface
        List<Integer> dl = new ArrayList<Integer>();
        for (i = cp + 1; i < this.getDataItemCount() && this.getDataItem(i).getListLevel() >= sn; ++i) {
            dl.add(i);
        }
        pfi.setChildListExpanded(false);
        pfi.setSubDirLoaded(false);
        for (i = dl.size() - 1; i >= 0; --i) {
            this.removeDataItem(dl.get(i));
        }
        this.createShowList();
    }

    public void addChildItem(TreeFilelistItem pfi, TreeFilelistAdapter afa, int cp) {
        if (afa.getCount() != 0) {
            for (int i = 0; i < afa.getDataItemCount(); ++i) {
                TreeFilelistItem tfi = afa.getDataItem(i);
                tfi.setListLevel(pfi.getListLevel() + 1);
                this.insertDataItem(cp + i + 1, tfi);
            }
            pfi.setChildListExpanded(true);
            pfi.setSubDirLoaded(true);
        }
        this.createShowList();
    }

    public void addChildItem(TreeFilelistItem pfi, ArrayList<TreeFilelistItem> afa, int cp) {
        if (afa.size() != 0) {
            for (int i = 0; i < afa.size(); ++i) {
                TreeFilelistItem tfi = afa.get(i);
                tfi.setListLevel(pfi.getListLevel() + 1);
                this.insertDataItem(cp + i + 1, tfi);
            }
            pfi.setChildListExpanded(true);
            pfi.setSubDirLoaded(true);
        }
        this.createShowList();
    }

    public void reshowChildItem(TreeFilelistItem fi, int cp) {
        fi.setChildListExpanded(true);
        if (fi.isDir()) {
            if (fi.isChildListExpanded()) {
                fi.setHideListItem(false);
                int litem_pos = 0;
                int lvl = fi.getListLevel();
                int d_lvl = lvl + 1;
                int i = cp + 1;
                while (i < this.getDataItemCount() && lvl < this.getDataItem(i).getListLevel()) {
                    litem_pos = i++;
                }
                for (i = cp + 1; i <= litem_pos; ++i) {
                    if (this.getDataItem(i).getListLevel() != d_lvl) continue;
                    this.reshowChildByParent(this.getDataItem(i), i, this.getDataItem(i).getListLevel() + 1);
                }
            } else {
                fi.setHideListItem(false);
            }
        } else {
            fi.setHideListItem(false);
        }
        this.createShowList();
    }

    private void reshowChildByParent(TreeFilelistItem fi, int cp, int p_lvl) {
        if (fi.isDir()) {
            if (fi.isChildListExpanded()) {
                fi.setHideListItem(false);
                int litem_pos = 0;
                int lvl = fi.getListLevel();
                int i = cp + 1;
                while (i < this.getDataItemCount() && lvl < this.getDataItem(i).getListLevel()) {
                    litem_pos = i++;
                }
                for (i = cp + 1; i <= litem_pos; ++i) {
                    this.reshowChildByParent(this.getDataItem(i), i, this.getDataItem(i).getListLevel() + 1);
                }
            } else {
                fi.setHideListItem(false);
            }
        } else {
            boolean processed = false;
            for (int i = cp - 1; i >= 0; --i) {
                if (!this.getDataItem(i).isDir() || this.getDataItem(i).getListLevel() != this.getDataItem(cp).getListLevel() - 1) continue;
                processed = true;
                if (!this.getDataItem(i).isChildListExpanded()) {
                    fi.setHideListItem(true);
                    break;
                }
                fi.setHideListItem(false);
                break;
            }
            if (!processed) {
                fi.setHideListItem(false);
            }
        }
    }

    public void dumpDataItemList() {
        for (int i = 0; i < this.mDataItems.size(); ++i) {
            Log.v("TreeFilelist", " pos=" + i + ", path=" + this.mDataItems.get(i).getPath() + ", name=" + this.mDataItems.get(i).getName() + ", cap=" + this.mDataItems.get(i).getCap() + ", level=" + this.mDataItems.get(i).getListLevel() + ", hide=" + this.mDataItems.get(i).isHideListItem() + ", expand=" + this.mDataItems.get(i).isChildListExpanded() + ", loaded=" + this.mDataItems.get(i).isSubDirLoaded());
        }
    }

    public void setTriState(TreeFilelistItem fi, int cp) {
        TreeFilelistItem tfi;
        int i;
        boolean chk_found = false;
        boolean unchk_found = false;
        if (fi.isChecked()) {
            chk_found = true;
        } else {
            unchk_found = true;
        }
        int ll = fi.getListLevel() + 1;
        for (i = cp + 1; i < this.getDataItemCount() && ll <= (tfi = this.getDataItem(i)).getListLevel(); ++i) {
            if (tfi.isChecked()) {
                chk_found = true;
                continue;
            }
            unchk_found = true;
        }
        for (i = cp - 1; i > 0 && ll >= (tfi = this.getDataItem(i)).getListLevel(); --i) {
            if (tfi.isChecked()) {
                chk_found = true;
                continue;
            }
            unchk_found = true;
        }
        if (chk_found && unchk_found) {
            Log.v("", "tri state found");
            for (i = cp - 1; i > 0; --i) {
                tfi = this.getDataItem(i);
                if (ll >= tfi.getListLevel()) continue;
                tfi.setTriState(true);
                this.createShowList();
                break;
            }
        }
    }

    public void sort() {
        Collections.sort(this.mDataItems);
        this.createShowList();
    }

    public void setCbCheckListener(NotifyEvent ntfy) {
        this.cb_ntfy = ntfy;
    }

    public void unsetCbCheckListener() {
        this.cb_ntfy = null;
    }

    public void setExpandCloseListener(NotifyEvent p) {
        this.mNotifyExpand = p;
    }

    public void unsetExpandCloseListener() {
        this.mNotifyExpand = null;
    }

    public boolean isEnabled(int p) {
        if (this.mDataItems.size() > p) {
            return this.getDataItem(p).isEnableItem();
        }
        return false;
    }

    // raw 0/4/8 = View.VISIBLE/INVISIBLE/GONE + LAYOUT_INFLATER_SERVICE
    // substitution (inlines to the identical ldc) — phase21 adapter
    // precedent, member-diff re-verified
    @SuppressLint("WrongConstant")
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        View v = convertView;
        if (v == null) {
            LayoutInflater vi = (LayoutInflater) this.mContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            v = vi.inflate(R.layout.tree_file_list_item, null);
            holder = new ViewHolder();
            holder.cb_cb1 = (CheckBox) v.findViewById(R.id.tree_file_list_checkbox);
            holder.rb_rb1 = (RadioButton) v.findViewById(R.id.tree_file_list_radiobtn);
            holder.ll_expand_view = (LinearLayout) v.findViewById(R.id.tree_file_list_expand_view);
            holder.tv_spacer = (TextView) v.findViewById(R.id.tree_file_list_spacer);
            holder.iv_expand = (ImageView) v.findViewById(R.id.tree_file_list_expand);
            holder.iv_image1 = (ImageView) v.findViewById(R.id.tree_file_list_icon);
            holder.tv_name = (TextView) v.findViewById(R.id.tree_file_list_name);
            holder.tv_size = (TextView) v.findViewById(R.id.tree_file_list_size);
            holder.tv_moddate = (TextView) v.findViewById(R.id.tree_file_list_date);
            holder.tv_modtime = (TextView) v.findViewById(R.id.tree_file_list_time);
            holder.ll_select_view = (LinearLayout) v.findViewById(R.id.tree_file_list_select_view);
            holder.ll_date_time_view = (LinearLayout) v.findViewById(R.id.tree_file_list_date_time_view);
            if (this.mPrimayTextColor == null) {
                this.mPrimayTextColor = holder.tv_name.getTextColors();
            }
            v.setTag(holder);
        } else {
            holder = (ViewHolder) v.getTag();
        }
        v.setEnabled(true);
        final int data_item_pos = this.mShowItems.get(position);
        final TreeFilelistItem o = this.mDataItems.get(data_item_pos);
        if (o != null) {
            if (o.isEnableItem()) {
                holder.cb_cb1.setEnabled(true);
                holder.rb_rb1.setEnabled(true);
                holder.tv_spacer.setEnabled(true);
                holder.iv_expand.setEnabled(true);
                holder.iv_image1.setEnabled(true);
                holder.tv_name.setEnabled(true);
                holder.tv_size.setEnabled(true);
            } else {
                holder.cb_cb1.setEnabled(false);
                holder.rb_rb1.setEnabled(true);
                holder.tv_spacer.setEnabled(false);
                holder.iv_expand.setEnabled(false);
                holder.iv_image1.setEnabled(false);
                holder.tv_name.setEnabled(false);
                holder.tv_size.setEnabled(false);
            }
            if (this.isSelectable()) {
                if (this.mSingleSelectMode) {
                    holder.cb_cb1.setVisibility(8);
                    holder.rb_rb1.setVisibility(0);
                } else {
                    holder.cb_cb1.setVisibility(0);
                    holder.rb_rb1.setVisibility(8);
                }
            } else {
                holder.cb_cb1.setVisibility(8);
                holder.rb_rb1.setVisibility(8);
            }
            if (o.getName().startsWith("---")) {
                holder.cb_cb1.setVisibility(8);
                holder.rb_rb1.setVisibility(8);
                holder.iv_expand.setVisibility(8);
                holder.iv_image1.setVisibility(8);
                holder.tv_name.setText(o.getName());
            } else {
                holder.tv_spacer.setWidth((int) this.toPixel(o.getListLevel() * 15));
                holder.tv_name.setText(o.getName());
                if (this.mShowLastModified) {
                    if (!o.getCap().equals("") && !o.getCap().equals(" ")) {
                        String[] cap1 = o.getCap().split(",");
                        holder.tv_size.setText(cap1[1]);
                        holder.tv_moddate.setText(cap1[0].substring(0, 10));
                        holder.tv_modtime.setText(cap1[0].substring(11));
                    } else {
                        holder.tv_size.setText("");
                        holder.tv_moddate.setText("");
                        holder.tv_modtime.setText("");
                    }
                } else {
                    holder.tv_size.setVisibility(8);
                    holder.tv_moddate.setVisibility(8);
                    holder.tv_modtime.setVisibility(8);
                }
                if (!o.isHidden()) {
                    if (o.isEnableItem()) {
                        if (o.isEncrypted()) {
                            holder.tv_name.setTextColor(this.mThemeColorList.text_color_warning);
                            holder.tv_size.setTextColor(this.mThemeColorList.text_color_warning);
                            holder.tv_moddate.setTextColor(this.mThemeColorList.text_color_warning);
                            holder.tv_modtime.setTextColor(this.mThemeColorList.text_color_warning);
                        } else {
                            holder.tv_name.setTextColor(this.mPrimayTextColor);
                            holder.tv_size.setTextColor(this.mPrimayTextColor);
                            holder.tv_moddate.setTextColor(this.mPrimayTextColor);
                            holder.tv_modtime.setTextColor(this.mPrimayTextColor);
                        }
                    } else {
                        holder.tv_name.setTextColor(this.mThemeColorList.text_color_disabled);
                        holder.tv_size.setTextColor(this.mThemeColorList.text_color_disabled);
                        holder.tv_moddate.setTextColor(this.mThemeColorList.text_color_disabled);
                        holder.tv_modtime.setTextColor(this.mThemeColorList.text_color_disabled);
                    }
                } else {
                    holder.tv_name.setTextColor(this.mThemeColorList.text_color_disabled);
                    holder.tv_size.setTextColor(this.mThemeColorList.text_color_disabled);
                    holder.tv_moddate.setTextColor(this.mThemeColorList.text_color_disabled);
                    holder.tv_modtime.setTextColor(this.mThemeColorList.text_color_disabled);
                }
                if (o.isDir()) {
                    if (o.getSubDirItemCount() > 0) {
                        if (o.isEnableItem()) {
                            if (o.isChildListExpanded()) {
                                holder.iv_expand.setImageResource(this.mIconImage[0]);
                            } else {
                                holder.iv_expand.setImageResource(this.mIconImage[1]);
                            }
                        } else {
                            holder.iv_expand.setImageResource(this.mIconImage[4]);
                        }
                    } else {
                        holder.iv_expand.setImageResource(this.mIconImage[4]);
                    }
                    holder.iv_image1.setImageResource(this.mIconImage[2]);
                    holder.cb_cb1.setEnabled(this.isDirectorySelectable());
                    holder.rb_rb1.setEnabled(this.isDirectorySelectable());
                } else {
                    holder.iv_image1.setImageResource(this.mIconImage[3]);
                    holder.iv_expand.setImageResource(this.mIconImage[4]);
                    holder.cb_cb1.setEnabled(this.isFileSelectable());
                    holder.rb_rb1.setEnabled(this.isFileSelectable());
                }
            }
            final int p = position;
            if (this.mNotifyExpand != null) {
                holder.iv_expand.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        TreeFilelistAdapter.this.mNotifyExpand.notifyToListener(true, new Object[]{p});
                    }
                });
                holder.ll_expand_view.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        TreeFilelistAdapter.this.mNotifyExpand.notifyToListener(true, new Object[]{p});
                    }
                });
            }
            holder.cb_cb1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    TreeFilelistAdapter.this.setButton(o, data_item_pos, isChecked);
                    TreeFilelistAdapter.this.notifyDataSetChanged();
                }
            });
            holder.rb_rb1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    TreeFilelistAdapter.this.setButton(o, data_item_pos, isChecked);
                    TreeFilelistAdapter.this.notifyDataSetChanged();
                }
            });
            if (this.mSingleSelectMode) {
                if (o.isChecked()) {
                    for (int i = 0; i < this.mDataItems.size(); ++i) {
                        TreeFilelistItem fi = this.mDataItems.get(i);
                        fi.setChecked(false);
                    }
                    o.setChecked(true);
                }
                holder.rb_rb1.setChecked(o.isChecked());
            } else {
                holder.cb_cb1.setChecked(this.mDataItems.get(this.mShowItems.get(position)).isChecked());
            }
        }
        return v;
    }

    private void setButton(TreeFilelistItem o, int data_item_pos, boolean isChecked) {
        if (this.enableListener) {
            this.enableListener = false;
            if (this.mSingleSelectMode && isChecked) {
                for (int i = 0; i < this.mDataItems.size(); ++i) {
                    TreeFilelistItem fi = this.mDataItems.get(i);
                    if (!fi.isChecked() || data_item_pos == i) continue;
                    fi.setChecked(false);
                }
            }
            this.enableListener = true;
        }
        boolean c_chk = o.isChecked();
        o.setChecked(isChecked);
        if (this.cb_ntfy != null) {
            this.cb_ntfy.notifyToListener(isChecked, new Object[]{data_item_pos, c_chk});
        }
    }

    // applyDimension unit 1 = TypedValue.COMPLEX_UNIT_DIP — pinned
    // value-equal on the JVM (phase20 CommonDialog.toPixel precedent)
    @SuppressLint("WrongConstant")
    private float toPixel(int dip) {
        float px = TypedValue.applyDimension(1, dip, this.mContext.getResources().getDisplayMetrics());
        return px;
    }

    private void processParentEntry(TreeFilelistItem cfi, int cp, boolean isChecked) {
        for (int i = cp - 1; i >= 0; --i) {
            if (this.mDataItems.get(i).getListLevel() != cfi.getListLevel() - 1) continue;
            TreeFilelistItem tfi = this.mDataItems.get(i);
            tfi.setChecked(false);
            this.mDataItems.set(i, tfi);
            this.notifyDataSetChanged();
            break;
        }
    }

    private void processChildEntry(TreeFilelistItem cfi, int cp, boolean isChecked) {
        int cl = cfi.getListLevel();
        for (int i = cp + 1; i < this.mDataItems.size() && cl < this.mDataItems.get(i).getListLevel(); ++i) {
            TreeFilelistItem tfi = this.mDataItems.get(i);
            tfi.setChecked(isChecked);
            this.mDataItems.set(i, tfi);
            this.notifyDataSetChanged();
        }
    }

    static class ViewHolder {
        TextView tv_name;
        TextView tv_moddate;
        TextView tv_modtime;
        TextView tv_size;
        TextView tv_spacer;
        ImageView iv_image1;
        ImageView iv_expand;
        LinearLayout ll_view;
        LinearLayout ll_date_time_view;
        LinearLayout ll_expand_view;
        LinearLayout ll_select_view;
        CheckBox cb_cb1;
        RadioButton rb_rb1;

        ViewHolder() {
        }
    }
}
