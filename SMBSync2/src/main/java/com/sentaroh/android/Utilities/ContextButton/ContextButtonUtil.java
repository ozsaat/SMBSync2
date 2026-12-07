package com.sentaroh.android.Utilities.ContextButton;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.Toast;

import com.sentaroh.android.Utilities.Dialog.CommonDialog;

/**
 * Source port of the Utilities-1.0.19 aar's ContextButtonUtil
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at .opencode/plans/v2/notes/phase22-census.md).
 *
 * The toolbar-button label helpers: long-press a context button and
 * it shows a toast (Context variant) or the CommonDialog popup
 * anchored above the button (Activity variant); positionToast is
 * the popup-anchoring arithmetic.
 *
 * Upstream quirks FROZEN verbatim:
 * - gravity literals are raw ints: 80 (Gravity.BOTTOM), 83
 *   (BOTTOM|LEFT — docs-lens correction: NOT BOTTOM|CENTER_HORIZONTAL,
 *   which is 81) with the 100-px y-offset in setGravity(80, 0, 100)
 *   — Toast.setGravity offsets are PIXELS (docs-lens correction: not
 *   dips); the label toast anchors bottom-left 100 px below;
 * - the showPopupMessageAsUpAnchorView position argument is the raw
 *   int 2 (WrongConstant-suppressed shape);
 * - positionToast computes viewHeight * 2 as the Y base — the
 *   doubled-height heuristic is the shipped behaviour;
 * - toPixel applies TypedValue.COMPLEX_UNIT_DIP (raw 1) via
 *   applyDimension — the util is UNUSED by this class's own bodies
 */
public class ContextButtonUtil {
    public ContextButtonUtil() {
    }

    public static void setButtonLabelListener(final Context c, ImageButton ib, final String label) {
        ib.setOnLongClickListener(new View.OnLongClickListener() {
            // WrongConstant: raw 0 = Toast.LENGTH_SHORT — verbatim
            // aar bytecode-literal (phase18/20 family)
            @SuppressLint("WrongConstant")
            @Override
            public boolean onLongClick(View v) {
                Toast toast = Toast.makeText(c, label, 0);
                toast.setGravity(80, 0, 100);
                toast.show();
                return true;
            }
        });
    }

    // applyDimension unit 1 = TypedValue.COMPLEX_UNIT_DIP — pinned
    // value-equal on the JVM (phase20 CommonDialog.toPixel precedent)
    @SuppressLint("WrongConstant")
    private static final float toPixel(Resources res, int dip) {
        float px = TypedValue.applyDimension(1, dip, res.getDisplayMetrics());
        return px;
    }

    public static void setButtonLabelListener(final Activity a, final ImageButton ib, final String label) {
        ib.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                CommonDialog.showPopupMessageAsUpAnchorView(a, ib, label, 2);
                return true;
            }
        });
    }

    // raw 0s = MeasureSpec.UNSPECIFIED for both axes + gravity ints
    // 80/83 (BOTTOM / BOTTOM|LEFT) — verbatim aar bytecode-literals
    // (phase20 family)
    @SuppressLint("WrongConstant")
    public static void positionToast(Toast toast, View view, Window window, int offsetX, int offsetY) {
        Rect rect = new Rect();
        window.getDecorView().getWindowVisibleDisplayFrame(rect);
        int[] viewLocation = new int[2];
        view.getLocationInWindow(viewLocation);
        int viewLeft = viewLocation[0] - rect.left;
        int viewTop = viewLocation[1] - rect.top;
        DisplayMetrics metrics = new DisplayMetrics();
        window.getWindowManager().getDefaultDisplay().getMetrics(metrics);
        // raw 0s = MeasureSpec.UNSPECIFIED for both axes — verbatim
        // aar bytecode-literals
        int widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, 0);
        int heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, 0);
        toast.getView().measure(widthMeasureSpec, heightMeasureSpec);
        int toastWidth = toast.getView().getMeasuredWidth();
        int toastX = viewLeft + (view.getWidth() - toastWidth) / 2 + offsetX;
        int toastY = view.getHeight() * 2;
        toast.setGravity(83, toastX, toastY);
    }
}
