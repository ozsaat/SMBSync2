package com.sentaroh.android.SMBSync2;

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of 
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to 
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or 
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, 
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR 
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE 
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, 
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.content.Context;
import android.widget.ArrayAdapter;

import java.util.ArrayList;

/**
 * phase38c: history-tab list seam. The row renderer moved to the Compose
 * screen (HistoryTabScreen); this adapter remains the list mutation seam
 * that ActivityMain/SyncThread call into, and every
 * notifyDataSetChanged() notifies the registered state callback so the
 * Compose snapshot is republished (same pattern as AdapterSyncTask from
 * phase38b / AdapterScheduleList from phase38a).
 */
public class AdapterSyncHistory extends ArrayAdapter<SyncHistoryItem> {
    private ArrayList<SyncHistoryItem> items = null;

    public AdapterSyncHistory(Context c, ArrayList<SyncHistoryItem> hl) {
        super(c, 0, hl);
        items = hl;
    }

    private Runnable mStateChangedCallback = null;

    public void setStateChangedCallback(Runnable r) {
        mStateChangedCallback = r;
    }

    @Override
    public void notifyDataSetChanged() {
        super.notifyDataSetChanged();
        if (mStateChangedCallback != null) mStateChangedCallback.run();
    }

    @Override
    public SyncHistoryItem getItem(int i) {
        return items.get(i);
    }

    @Override
    public int getCount() {
        return items.size();
    }

    public void remove(int pos) {
        items.remove(pos);
    }

    @Override
    public void remove(SyncHistoryItem p) {
        items.remove(p);
    }

    public ArrayList<SyncHistoryItem> getSyncHistoryList() {
        return items;
    }

    public void setSyncHistoryList(ArrayList<SyncHistoryItem> p) {
        items = p;
    }

    private boolean isShowCheckBox = false;

    public void setShowCheckBox(boolean p) {
        isShowCheckBox = p;
    }

    public boolean isShowCheckBox() {
        return isShowCheckBox;
    }

    public void setAllItemChecked(boolean p) {
        if (items != null) {
            for (int i = 0; i < items.size(); i++) items.get(i).isChecked = p;
        }
    }

    public boolean isAnyItemSelected() {
        boolean result = false;
        for (int i = 0; i < items.size(); i++)
            if (items.get(i).isChecked) {
                result = true;
                break;
            }
        return result;
    }

    public int getItemSelectedCount() {
        int result = 0;
        for (int i = 0; i < items.size(); i++)
            if (items.get(i).isChecked) {
                result++;
            }
        return result;
    }

    public boolean isEmptyAdapter() {
        boolean result = false;
        if (items != null) {
            if (items.size() == 0 || items.get(0).sync_prof.equals("")) result = true;
        } else {
            result = true;
        }
        return result;
    }

}
