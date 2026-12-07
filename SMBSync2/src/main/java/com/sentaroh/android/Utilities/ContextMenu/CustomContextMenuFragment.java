package com.sentaroh.android.Utilities.ContextMenu;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.sentaroh.android.Utilities.Dialog.CommonDialog;

import java.util.ArrayList;

/**
 * Source port of the Utilities-1.0.19 aar's CustomContextMenuFragment
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The hand-rolled
 * retained-dialog fragment behind CustomContextMenu.
 *
 * Parent reparent: android/support/v4/app/DialogFragment becomes
 * androidx.fragment.app.DialogFragment (standing rule).
 *
 * Upstream quirks FROZEN verbatim:
 * - APPLICATION_TAG = "CustomContextMenuFragment" is the show() TAG;
 * - onSaveInstanceState seeds the "WORKAROUND_FOR_BUG_19917_KEY"
 *   boolean (put-only; upstream never reads it — Google bug 19917
 *   workaround family);
 * - setRetainInstance(true) + onDestroyView clears the dismiss
 *   message (retained-dialog teardown ritual);
 * - onCreate builds the adapter from
 *   getActivity().getApplicationContext() getSystemService
 *   ("layout_inflater" raw string), NOT the activity context;
 * - requestWindowFeature(1) (FEATURE_NO_TITLE raw 1);
 * - terminateRequired defaults TRUE — an un-shown fragment cancels
 *   its dialog onStart (the dispose-on-recreate contract);
 * - initViewWidget constructs the ENTIRE dialog view in code
 *   (LinearLayout orientation raw 1 = VERTICAL, TextView colour
 *   raw -1 white / -16777216 black, gravity raw 17 =
 *   CENTER_HORIZONTAL|CENTER_VERTICAL, divider height 0);
 * - anonymous numbering $1 = reInit handler Runnable, $2 = the
 *   ListView item click listener.
 */
public class CustomContextMenuFragment
        extends DialogFragment {
    private static final boolean DEBUG_ENABLE = false;
    private static final String APPLICATION_TAG = "CustomContextMenuFragment";
    private Dialog mDialog = null;
    private CustomContextMenuFragment mFragment = null;
    private boolean terminateRequired = true;
    private String mDialogTitle = "";
    private CustomContextMenuAdapter mMenuAdapter = null;
    private ArrayList<CustomContextMenuItem> mMenuItemList = null;
    private ArrayList<CustomContextMenuItem.CustomContextMenuOnClickListener> mClickHandler = null;
    private CustomContextMenuItem.CustomContextMenuOnCleanupListener mCleanupHandler = null;

    public static CustomContextMenuFragment newInstance(String title) {
        CustomContextMenuFragment frag = new CustomContextMenuFragment();
        Bundle bundle = new Bundle();
        bundle.putString("title", title);
        frag.setArguments(bundle);
        return frag;
    }

    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (outState.isEmpty()) {
            outState.putBoolean("WORKAROUND_FOR_BUG_19917_KEY", true);
        }
    }

    public final void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        this.reInitViewWidget();
    }

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle bd = this.getArguments();
        this.setRetainInstance(true);
        this.mFragment = this;
        if (!this.terminateRequired) {
            // LAYOUT_INFLATER_SERVICE substitution inlines to the
            // identical 'layout_inflater' ldc (phase21 precedent)
            this.mMenuAdapter = new CustomContextMenuAdapter((LayoutInflater) this.getActivity().getApplicationContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE));
            this.mMenuAdapter.setMenuItemList(this.mMenuItemList);
            this.mDialogTitle = bd.getString("title");
        }
    }

    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);
        CommonDialog.setDlgBoxSizeCompact(this.mDialog);
        return view;
    }

    public final void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

    public final void onAttach(Activity activity) {
        super.onAttach(activity);
    }

    public final void onDetach() {
        super.onDetach();
    }

    public final void onStart() {
        super.onStart();
        if (this.terminateRequired) {
            this.mFragment.mDialog.cancel();
        } else {
            this.mDialog.show();
        }
    }

    public final void onStop() {
        super.onStop();
        this.mDialog.hide();
    }

    public void onDestroyView() {
        if (this.getDialog() != null && this.getRetainInstance()) {
            this.getDialog().setDismissMessage(null);
        }
        super.onDestroyView();
    }

    public void onCancel(DialogInterface di) {
        this.mFragment.dismiss();
        super.onCancel(di);
    }

    public void onDismiss(DialogInterface di) {
        if (!this.terminateRequired) {
            this.mMenuAdapter.clear();
            this.mClickHandler.clear();
            if (this.mCleanupHandler != null) {
                this.mCleanupHandler.onCleanup();
            }
        }
        super.onDismiss(di);
    }

    // raw 1 = Window.FEATURE_NO_TITLE — verbatim aar bytecode-literal
    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("WrongConstant")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        this.mDialog = new Dialog((Context) this.getActivity());
        this.mDialog.requestWindowFeature(1);
        if (!this.terminateRequired) {
            this.initViewWidget();
        }
        return this.mDialog;
    }

    private void reInitViewWidget() {
        if (!this.terminateRequired) {
            Handler hndl = new Handler();
            hndl.post(new Runnable() {
                @Override
                public void run() {
                    CustomContextMenuFragment.this.mDialog.hide();
                    if (CustomContextMenuFragment.this.mDialog.getWindow() != null && CustomContextMenuFragment.this.mDialog.getWindow().getCurrentFocus() != null) {
                        CustomContextMenuFragment.this.mDialog.getWindow().getCurrentFocus().invalidate();
                    }
                    CustomContextMenuFragment.this.initViewWidget();
                    CommonDialog.setDlgBoxSizeCompact(CustomContextMenuFragment.this.mDialog);
                    CustomContextMenuFragment.this.mDialog.show();
                }
            });
        }
    }

    // raw 1 = LinearLayout.VERTICAL, -1 white background, -16777216
    // black text, 17 = CENTER gravity, 0 divider height — verbatim
    // aar bytecode-literals (phase20 family)
    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("WrongConstant")
    private void initViewWidget() {
        LinearLayout dlg_ll = new LinearLayout((Context) this.getActivity());
        dlg_ll.setOrientation(1);
        TextView dlg_tv = new TextView((Context) this.getActivity());
        dlg_tv.setBackgroundColor(-1);
        dlg_tv.setTextColor(-16777216);
        dlg_tv.setGravity(17);
        ListView dlg_lv = new ListView((Context) this.getActivity());
        dlg_lv.setBackgroundColor(-1);
        dlg_ll.addView(dlg_tv);
        dlg_ll.addView(dlg_lv);
        this.mDialog.setContentView(dlg_ll);
        if (this.mDialogTitle.length() != 0) {
            dlg_tv.setText(this.mDialogTitle);
            dlg_tv.setVisibility(0);
        } else {
            dlg_tv.setVisibility(8);
        }
        dlg_lv.setAdapter(this.mMenuAdapter);
        dlg_lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> items, View view, int idx, long id) {
                CustomContextMenuItem item = (CustomContextMenuItem) CustomContextMenuFragment.this.mMenuAdapter.getItem(idx);
                if (item.menu_enabled) {
                    if (idx < CustomContextMenuFragment.this.mClickHandler.size()) {
                        ((CustomContextMenuItem.CustomContextMenuOnClickListener) CustomContextMenuFragment.this.mClickHandler.get(idx)).onClick(item.text);
                    }
                    CustomContextMenuFragment.this.mFragment.dismiss();
                }
            }
        });
        dlg_lv.setScrollingCacheEnabled(false);
        dlg_lv.setScrollbarFadingEnabled(false);
        dlg_lv.setDividerHeight(0);
    }

    public void showDialog(FragmentManager fm, CustomContextMenuFragment frag, ArrayList<CustomContextMenuItem> ma, ArrayList<CustomContextMenuItem.CustomContextMenuOnClickListener> ch, CustomContextMenuItem.CustomContextMenuOnCleanupListener cl) {
        this.terminateRequired = false;
        this.mMenuItemList = ma;
        this.mClickHandler = ch;
        this.mCleanupHandler = cl;
        this.show(fm, APPLICATION_TAG);
    }
}
