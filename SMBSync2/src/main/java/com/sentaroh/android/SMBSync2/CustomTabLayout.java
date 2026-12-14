/*
The MIT License (MIT)
Copyright (c) 2020 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to
use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.tabs.TabLayout;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.LinearLayout;


/**
 * phase33b: tab-width equalisation and touch-blocking reimplemented on
 * PUBLIC MDC APIs only. The phase24-port-era code reached into
 * getChildAt(0) — the private SlidingTabIndicator — and cast its
 * children to LinearLayout, an MDC-internal shape MISSION_V2 verified
 * to break across MDC versions. The replacements:
 *
 * adjustTabWidth(): every Tab exposes its attached TabView through the
 * PUBLIC field Tab.view (TabView itself is a public final
 * androidx-stable LinearLayout since MDC 1.1). TabTextAppearance/M3
 * sizing is left to MDC; only the legacy equal-weight distribution is
 * applied, mirroring the old behaviour (weight=1, WRAP_CONTENT width —
 * MDC's SlidingTabIndicator is a horizontal LinearLayout, so weights
 * distribute the strip evenly across the three tabs).
 *
 * Touch-blocking (setEnabled(false)): the old code attached
 * consuming OnTouchListeners to the indicator's children (again via
 * getChildAt(0)). The public shape is a DISPATCH gate on the
 * TabLayout itself — ViewGroup.dispatchTouchEvent is a framework
 * public API that receives EVERY touch before any child or
 * TabView.performClick, so a disabled CustomTabLayout cannot start a
 * tab switch by touch (children never see the event). Pre-existing
 * reachability class, unchanged by the reimplementation (and shared
 * with the old child-listener shape): an accessibility
 * ACTION_CLICK still routes to performClick around the gate — no
 * caller of setEnabled(false) exists in the tree today (latent
 * parity surface; only the legacy touch path was ever blocked).
 */
public class CustomTabLayout extends TabLayout {
    private Context c=null;
    public CustomTabLayout(@NonNull Context context) {
        super(context);
        c=context;
    }

    public CustomTabLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        c=context;
    }

    public CustomTabLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        c=context;
    }

    public void addTab(String tab_name) {
        addTab(this.newTab().setText(tab_name).setTag(tab_name));
//        TextView tabOne = (TextView) LayoutInflater.from(c).inflate(R.layout.custom_tab_layout_tab_item, null);
//        tabOne.setText(tab_name);
////        tabOne.setTextSize(CommonDialog.toPixel(c.getResources(), 18));
//        this.getTabAt(this.getTabCount()-1).setCustomView(tabOne);
    }

    public void adjustTabWidth() {
        for (int i = 0; i < getTabCount(); i++) {
            Tab tab = getTabAt(i);
            if (tab == null || tab.view == null) continue;
            LinearLayout tab_view = tab.view;
            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) tab_view.getLayoutParams();
            if (lp == null) continue;
            lp.weight = 1.0f;
            lp.width = LinearLayout.LayoutParams.WRAP_CONTENT;
            tab_view.setLayoutParams(lp);
        }
    }

    public void setCurrentTabByPosition(int position) {
        getTabAt(position).select();
    }

    public void setCurrentTabByName(String tab_name) {
        for(int i=0;i<getTabCount();i++) {
            String tag=(String)getTabAt(i).getTag();
            if (tag!=null && tag.equals(tab_name)) {
                getTabAt(i).select();
                break;
            }
        }
    }

    public String getSelectedTabName() {
        String tab_name=(String)getTabAt(getSelectedTabPosition()).getTag();
        return tab_name;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        mTabInputEnabled = enabled;
    }

    // phase33b: the setEnabled(false) touch-block gate (see class doc).
    private boolean mTabInputEnabled = true;

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!mTabInputEnabled) return true;
        return super.dispatchTouchEvent(ev);
    }

}
