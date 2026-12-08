package com.sentaroh.android.Utilities.Widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebView;
import android.widget.Scroller;

import androidx.viewpager.widget.ViewPager;

import java.lang.reflect.Field;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/**
 * Source port of the Utilities-1.0.19 aar's CustomViewPager
 * (phase22 Stage F widget cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The swipe-gatable
 * pager behind the main screen and About dialog.
 *
 * VIEWPAGER2 DECISION (recorded in the census, on evidence): STAY on
 * androidx.viewpager v1. The app usage surface is classic v1
 * (setOnPageChangeListener, setCurrentItem, setOffscreenPageLimit,
 * View[]-based adapter), CustomViewPager's value-adds are v1-internal
 * (private mScroller reflection swap for the fast-scroll
 * duration-zeroing; swipe gating via onInterceptTouchEvent/onTouch),
 * and TabLayoutMediator has no equivalent for the app's custom
 * CustomTabLayout:adjustTabWidth() wiring. Swapping means rewriting
 * ActivityMain's primary navigation for zero user-visible gain.
 *
 * Parent reparent: android/support/v4/view/ViewPager becomes
 * androidx.viewpager.widget.ViewPager; the interpolator import comes
 * from androidx.interpolator (support-era FastOutSlowInInterpolator
 * relocated identically under jetifier while the aar lived; the aar
 * and jetifier both exited at phase24).
 *
 * Upstream quirks FROZEN verbatim:
 * - setMyScroller reflects the PRIVATE ViewPager.mScroller field by
 *   STRING name and swaps in MyScroller (FastOutSlowInInterpolator
 *   base) — silently caught/swallowed on any failure;
 * - MyScroller.startScroll zeroing the duration when
 *   setUseFastScroll(true) (instant page snap) — the app never sets
 *   it false-to-fast today but the surface ships;
 * - canScroll returns FALSE for WebView children (lets a WebView
 *   consume its own horizontal gestures);
 * - swipe-disabled short-circuits BOTH onInterceptTouchEvent and
 *   onTouchEvent (returns false without super).
 */
public class CustomViewPager
        extends ViewPager {
    private boolean mSwipeEnabled = true;
    private boolean mUseFastScroll = false;

    public CustomViewPager(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.init();
    }

    public CustomViewPager(Context context) {
        super(context);
        this.init();
    }

    private void init() {
        this.setMyScroller();
    }

    private void setMyScroller() {
        try {
            Class<ViewPager> viewpager = ViewPager.class;
            Field scroller = viewpager.getDeclaredField("mScroller");
            scroller.setAccessible(true);
            scroller.set(this, new MyScroller(this.getContext()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setUseFastScroll(boolean use) {
        this.mUseFastScroll = use;
    }

    public boolean isUseFastScroll() {
        return this.mUseFastScroll;
    }

    protected boolean canScroll(View v, boolean checkV, int dx, int x, int y) {
        if (v instanceof WebView) {
            return false;
        }
        return super.canScroll(v, checkV, dx, x, y);
    }

    public void setSwipeEnabled(boolean p) {
        this.mSwipeEnabled = p;
    }

    public boolean isSwipeEnabled() {
        return this.mSwipeEnabled;
    }

    public boolean onInterceptTouchEvent(MotionEvent arg0) {
        if (this.mSwipeEnabled) {
            return super.onInterceptTouchEvent(arg0);
        }
        return false;
    }

    public boolean onTouchEvent(MotionEvent event) {
        if (this.mSwipeEnabled) {
            return super.onTouchEvent(event);
        }
        return false;
    }

    private class MyScroller
            extends Scroller {
        private MyScroller(Context context) {
            super(context, new FastOutSlowInInterpolator());
        }

        public void startScroll(int startX, int startY, int dx, int dy, int duration) {
            int new_duration = duration;
            if (CustomViewPager.this.isUseFastScroll()) {
                new_duration = 0;
            }
            super.startScroll(startX, startY, dx, dy, new_duration);
        }
    }
}
