package com.sentaroh.android.Utilities.Widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

/**
 * Source port of the Utilities-1.0.19 aar's CustomViewPagerAdapter
 * (phase22 Stage F widget cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The plain View[]
 * pager adapter (main screen tabs + About dialog pages).
 *
 * Parent reparent: android/support/v4/view/PagerAdapter becomes
 * androidx.viewpager.widget.PagerAdapter (standing rule; the
 * container casts in instantiateItem/destroyItem go through
 * androidx.viewpager.widget.ViewPager accordingly).
 */
public class CustomViewPagerAdapter
        extends PagerAdapter {
    private Context mContext;
    private View[] mViewList;

    public CustomViewPagerAdapter(Context context, View[] vl) {
        this.mContext = context;
        this.mViewList = vl;
    }

    public Object instantiateItem(ViewGroup container, int position) {
        ((ViewPager) container).addView(this.mViewList[position]);
        return this.mViewList[position];
    }

    public void destroyItem(ViewGroup container, int position, Object object) {
        ((ViewPager) container).removeView((View) object);
    }

    public int getCount() {
        return this.mViewList.length;
    }

    public boolean isViewFromObject(View view, Object object) {
        return view == (View) object;
    }
}
