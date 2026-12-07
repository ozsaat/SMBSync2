package com.sentaroh.android.Utilities.ContextMenu;

import android.content.res.Resources;

import androidx.fragment.app.FragmentManager;

import java.util.ArrayList;

/**
 * Source port of the Utilities-1.0.19 aar's CustomContextMenu
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The fluent menu
 * builder: six addMenuItem overloads, click handlers appended to a
 * LIST (several registrations legal), four createMenu terminal
 * shapes.
 *
 * Parent reparent: the aar's android/support/v4/app/FragmentManager
 * becomes androidx.fragment.app.FragmentManager (standing rule;
 * app call sites pass getSupportFragmentManager() results).
 */
public class CustomContextMenu {
    private ArrayList<CustomContextMenuItem> mMenuList = null;
    private Resources mParentResource = null;
    private FragmentManager mFragmentManager = null;
    private ArrayList<CustomContextMenuItem.CustomContextMenuOnClickListener> mClickHandler = new ArrayList<CustomContextMenuItem.CustomContextMenuOnClickListener>();

    public CustomContextMenu(Resources r, FragmentManager fm) {
        this.mParentResource = r;
        this.mFragmentManager = fm;
        this.mMenuList = new ArrayList<CustomContextMenuItem>();
    }

    public CustomContextMenu addMenuItem(CharSequence title) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, title, -1));
        return this;
    }

    public CustomContextMenu addMenuItem(CharSequence title, int imageResourceId) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, title, imageResourceId));
        return this;
    }

    public CustomContextMenu addMenuItem(int textResourceId, int imageResourceId) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, textResourceId, imageResourceId));
        return this;
    }

    public CustomContextMenu addMenuItem(boolean enabled, CharSequence title) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, title, -1, enabled));
        return this;
    }

    public CustomContextMenu addMenuItem(boolean enabled, CharSequence title, int imageResourceId) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, title, imageResourceId, enabled));
        return this;
    }

    public CustomContextMenu addMenuItem(boolean enabled, int textResourceId, int imageResourceId) {
        this.mMenuList.add(new CustomContextMenuItem(this.mParentResource, textResourceId, imageResourceId, enabled));
        return this;
    }

    public void setOnClickListener(CustomContextMenuItem.CustomContextMenuOnClickListener listener) {
        this.mClickHandler.add(listener);
    }

    public void createMenu(String title) {
        CustomContextMenuFragment ccmf = CustomContextMenuFragment.newInstance(title);
        ccmf.showDialog(this.mFragmentManager, ccmf, this.mMenuList, this.mClickHandler, null);
    }

    public void createMenu(String title, CustomContextMenuItem.CustomContextMenuOnCleanupListener cl) {
        CustomContextMenuFragment ccmf = CustomContextMenuFragment.newInstance(title);
        ccmf.showDialog(this.mFragmentManager, ccmf, this.mMenuList, this.mClickHandler, cl);
    }

    public void createMenu() {
        this.createMenu("");
    }

    public void createMenu(CustomContextMenuItem.CustomContextMenuOnCleanupListener cl) {
        this.createMenu("", cl);
    }
}
