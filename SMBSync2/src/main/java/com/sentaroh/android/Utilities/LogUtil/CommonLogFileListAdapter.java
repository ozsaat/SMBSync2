package com.sentaroh.android.Utilities.LogUtil;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.Utilities.R;
import com.sentaroh.android.Utilities.ThemeColorList;
import com.sentaroh.android.Utilities.ThemeUtil;

import java.util.ArrayList;

public class CommonLogFileListAdapter
        extends BaseAdapter {
    private ArrayList<CommonLogFileListItem> log_list = null;
    private int textViewResourceId = 0;
    private Context c;
    private NotifyEvent mCheckBoxClickListener = null;
    private ThemeColorList mThemeColorList = null;
    private boolean mShowCheckBox = false;

    public CommonLogFileListAdapter(Context context, int textViewResourceId, ArrayList<CommonLogFileListItem> objects, NotifyEvent ntfy) {
        this.c = context;
        this.log_list = objects;
        this.mCheckBoxClickListener = ntfy;
        this.textViewResourceId = textViewResourceId;
        this.mThemeColorList = ThemeUtil.getThemeColorList(this.c);
    }

    public void replaceDataList(ArrayList<CommonLogFileListItem> dl) {
        this.log_list = dl;
        this.notifyDataSetChanged();
    }

    public int getCount() {
        return this.log_list.size();
    }

    public CommonLogFileListItem getItem(int pos) {
        return this.log_list.get(pos);
    }

    public long getItemId(int arg0) {
        return arg0;
    }

    public void setShowCheckBox(boolean p) {
        this.mShowCheckBox = p;
    }

    public boolean isShowCheckBox() {
        return this.mShowCheckBox;
    }

    public boolean isEmptyAdapter() {
        boolean result = true;
        if (this.log_list != null && this.log_list.size() > 0 && this.log_list.get((int) 0).log_file_name != null) {
            result = false;
        }
        return result;
    }

    public boolean isAnyItemSelected() {
        boolean result = false;
        if (this.log_list != null) {
            for (int i = 0; i < this.log_list.size(); ++i) {
                if (!this.log_list.get((int) i).isChecked) continue;
                result = true;
                break;
            }
        }
        return result;
    }

    public int getItemSelectedCount() {
        int result = 0;
        if (this.log_list != null) {
            for (int i = 0; i < this.log_list.size(); ++i) {
                if (!this.log_list.get((int) i).isChecked) continue;
                ++result;
            }
        }
        return result;
    }

    public void setAllItemChecked(boolean p) {
        if (this.log_list != null) {
            for (int i = 0; i < this.log_list.size(); ++i) {
                this.log_list.get((int) i).isChecked = p;
            }
        }
        this.notifyDataSetChanged();
    }

    @SuppressLint("WrongConstant")
    public final View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        View v = convertView;
        if (v == null) {
            LayoutInflater vi = (LayoutInflater) this.c.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            v = vi.inflate(this.textViewResourceId, null);
            holder = new ViewHolder();
            holder.cb_select = (CheckBox) v.findViewById(R.id.log_file_list_item_checkbox);
            holder.tv_log_file_name = (TextView) v.findViewById(R.id.log_file_list_item_log_name);
            holder.tv_log_file_size = (TextView) v.findViewById(R.id.log_file_list_item_log_size);
            holder.tv_log_file_date = (TextView) v.findViewById(R.id.log_file_list_item_log_last_modified_date);
            holder.tv_log_file_time = (TextView) v.findViewById(R.id.log_file_list_item_log_last_modified_time);
            v.setTag(holder);
        } else {
            holder = (ViewHolder) v.getTag();
        }
        final CommonLogFileListItem o = this.getItem(position);
        if (o.log_file_name != null) {
            holder.tv_log_file_size.setVisibility(0);
            holder.tv_log_file_date.setVisibility(0);
            holder.tv_log_file_time.setVisibility(0);
            holder.tv_log_file_name.setText(o.log_file_name);
            holder.tv_log_file_size.setText(o.log_file_size);
            holder.tv_log_file_date.setText(o.log_file_last_modified_date);
            holder.tv_log_file_time.setText(o.log_file_last_modified_time);
            if (this.mShowCheckBox) {
                holder.cb_select.setVisibility(0);
            } else {
                holder.cb_select.setVisibility(4);
            }
            holder.cb_select.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {

                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    o.isChecked = isChecked;
                    if (CommonLogFileListAdapter.this.mCheckBoxClickListener != null && CommonLogFileListAdapter.this.mShowCheckBox) {
                        CommonLogFileListAdapter.this.mCheckBoxClickListener.notifyToListener(true, new Object[]{isChecked});
                    }
                }
            });
            holder.cb_select.setChecked(this.getItem((int) position).isChecked);
        } else {
            holder.tv_log_file_name.setText(this.c.getString(R.string.msgs_log_file_list_no_log_files));
            holder.cb_select.setVisibility(8);
            holder.tv_log_file_size.setVisibility(8);
            holder.tv_log_file_date.setVisibility(8);
            holder.tv_log_file_time.setVisibility(8);
        }
        return v;
    }

    static class ViewHolder {
        CheckBox cb_select;
        TextView tv_log_file_name;
        TextView tv_log_file_size;
        TextView tv_log_file_date;
        TextView tv_log_file_time;

        ViewHolder() {
        }
    }
}
