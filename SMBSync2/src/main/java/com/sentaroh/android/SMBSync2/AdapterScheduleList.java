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
package com.sentaroh.android.SMBSync2;

import android.content.Context;
import android.widget.ArrayAdapter;

import java.util.ArrayList;
import java.util.Comparator;

class AdapterScheduleList extends ArrayAdapter<ScheduleItem> {
    private ArrayList<ScheduleItem> mScheduleList = null;

    public AdapterScheduleList(Context c, ArrayList<ScheduleItem> sl) {
        super(c, 0, sl);
        mScheduleList = sl;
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

    public void sort() {
        sort(new Comparator<ScheduleItem>() {
            @Override
            public int compare(ScheduleItem lhs, ScheduleItem rhs) {
                return lhs.scheduleName.compareToIgnoreCase(rhs.scheduleName);
            }
        });
        notifyDataSetChanged();
    }

    public void selectAll() {
        for (ScheduleItem si : mScheduleList) si.isChecked = true;
        notifyDataSetChanged();
    }

    public void unselectAll() {
        for (ScheduleItem si : mScheduleList) {
            si.isChecked = false;
        }
        notifyDataSetChanged();
    }

    private boolean mSelectMode = false;

    public void setSelectMode(boolean select_mode) {
        mSelectMode = select_mode;
        if (!mSelectMode) unselectAll();
        else notifyDataSetChanged();
    }

    public boolean isSelectMode() {
        return mSelectMode;
    }

    public int getSelectedItemCount() {
        int result=0;
        for(ScheduleItem si:mScheduleList) if (si.isChecked) result++;
        return result;
    }
}
