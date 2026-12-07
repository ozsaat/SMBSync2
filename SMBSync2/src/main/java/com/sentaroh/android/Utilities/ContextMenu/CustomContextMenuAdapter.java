package com.sentaroh.android.Utilities.ContextMenu;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.sentaroh.android.Utilities.R;

import java.util.ArrayList;

/**
 * Source port of the Utilities-1.0.19 aar's CustomContextMenuAdapter
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The plain row adapter
 * behind the menu ListView.
 *
 * Upstream quirks FROZEN verbatim:
 * - enabled text colour -16777216 (0xFF000000 black), disabled
 *   -7829368 (0xFF888888 grey) — TEXT colour ints (phase20
 *   setToastMessageView family), not window flags.
 */
public class CustomContextMenuAdapter
        extends BaseAdapter {
    private LayoutInflater mLayoutInflater = null;
    private ArrayList<CustomContextMenuItem> mItems = new ArrayList<CustomContextMenuItem>();

    public CustomContextMenuAdapter(LayoutInflater l) {
        this.mLayoutInflater = l;
    }

    public void addMenuItem(CustomContextMenuItem menuItem) {
        this.mItems.add(menuItem);
    }

    public void setMenuItemList(ArrayList<CustomContextMenuItem> mil) {
        this.mItems = mil;
    }

    public int getCount() {
        return this.mItems.size();
    }

    public void clear() {
        this.mItems.clear();
    }

    public Object getItem(int position) {
        return this.mItems.get(position);
    }

    public long getItemId(int position) {
        return position;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        CustomContextMenuItem item = (CustomContextMenuItem) this.getItem(position);
        View v = convertView;
        if (v == null) {
            v = this.mLayoutInflater.inflate(R.layout.custom_context_menu_item, null);
            holder = new ViewHolder();
            holder.iv_icon = (ImageView) v.findViewById(R.id.custom_context_menu_icon);
            holder.tv_menu = (TextView) v.findViewById(R.id.custom_context_menu_name);
            v.setTag(holder);
        } else {
            holder = (ViewHolder) v.getTag();
        }
        if (item != null) {
            holder.iv_icon.setImageDrawable(item.image);
            holder.tv_menu.setText(item.text);
            if (item.menu_enabled) {
                holder.tv_menu.setEnabled(true);
                holder.tv_menu.setTextColor(-16777216);
            } else {
                holder.tv_menu.setEnabled(false);
                holder.tv_menu.setTextColor(-7829368);
            }
        }
        return v;
    }

    static class ViewHolder {
        ImageView iv_icon;
        TextView tv_menu;

        ViewHolder() {
        }
    }
}
