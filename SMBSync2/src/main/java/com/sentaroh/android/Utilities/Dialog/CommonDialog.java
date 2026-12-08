package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.ThemeUtil;

/**
 * Source port of the Utilities-1.0.19 aar's CommonDialog (phase20
 * Stage D dialog cluster): the ~341-app-site static dialog/toast/
 * sizing helper family + the instance message/file-selector facade.
 * Recovered from the pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md). The support-era
 * FragmentManager surface becomes androidx.fragment.app per the
 * phase20 standing rule (aar survivors' references are jetifier-
 * rewritten to match).
 *
 * Resources (custom_toast_view, progress_spin_indicator_dlg) live in
 * app res since phase19 under the same names — accessed through the
 * app R table since phase24 (the aar-namespace transitive table this
 * class read through phase23 died with the Utilities aar's deletion;
 * the app copy of progress_spin_indicator_dlg.xml wins the
 * merger overlay, phase19-census).
 *
 * Upstream quirks FROZEN verbatim (bytecode-verified, census quirks
 * 8/9/10):
 * - showPopupDropDownMessage: up-direction math is
 *   -(anchor height + height/2 + yOffset) - spacer; the delayed
 *   dismissal posts on the ANCHOR (not the popup); the touch
 *   interceptor dismisses on ACTION_OUTSIDE (raw 4) and returns
 *   false; setWindowLayoutMode(-2,-2) == WRAP_CONTENT raw ints.
 * - setDefaultDlgBoxSizeCompact's nested ternary yields width -1
 *   (MATCH_PARENT) whenever the window is not wide (portrait) — kept.
 * - showProgressSpinIndicator builds a theme-agnostic framework
 *   Dialog with the raw style int 16973839 (= android.R.style
 *   .Theme_DeviceDefault_Dialog_NoTitle, the bytecode-literal the aar
 *   shipped) — raw-int fidelity per the phase18
 *   AndroidResourceConstantEquivalenceTest precedent (resource-id
 *   equality is unverifiable on the JVM; the named constant is a
 *   documentation comment, not a substitution).
 * - the deprecated Display.getWidth/getHeight calls and the unused
 *   `include_root` locals in the fileSelector facade are shipped
 *   behaviour, kept byte-faithful (minimal-diff doctrine).
 */
public class CommonDialog {
    private FragmentManager mFragMgr = null;
    private static final int TOAST_MESSAGE_FG_COLOR = 0xFF000000;
    private static final int TOAST_MESSAGE_FG_COLOR_LIGHT = 0xFFFFFFFF;
    private static final int TOAST_MESSAGE_BG_COLOR = 0xFFDCDCDC;
    private static final int TOAST_MESSAGE_BG_COLOR_LIGHT = 0xFF666666;
    private static final float TOAST_MESSAGE_OPACITY_100 = 1.0f;
    private static final float TOAST_MESSAGE_OPACITY_90 = 0.9f;

    public CommonDialog(Context c, FragmentManager fm) {
        this.mFragMgr = fm;
    }

    public void showCommonDialog(boolean negative, String type,
            String title, String msgtext, NotifyEvent ntfy) {
        MessageDialogFragment cdf = MessageDialogFragment.newInstance(
                negative, type, title, msgtext);
        cdf.showDialog(this.mFragMgr, cdf, ntfy);
    }

    public static Toast getToastShort(Activity a, String msg) {
        return CommonDialog.showToast(a, msg, 0);
    }

    public static Toast getToastLong(Activity a, String msg) {
        return CommonDialog.showToast(a, msg, 1);
    }

    private static int getColorWithAlpha(int color, float ratio) {
        int newColor = 0;
        int alpha = Math.round((float) Color.alpha(color) * ratio);
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        newColor = Color.argb(alpha, r, g, b);
        return newColor;
    }

    private static Toast showToast(Activity a, String msg, int duration) {
        Toast toast = Toast.makeText(a, msg, duration);
        LayoutInflater inflater = a.getLayoutInflater();
        LinearLayout custom_toast_view =
                (LinearLayout) inflater.inflate(R.layout.custom_toast_view, null);
        TextView toast_message =
                (TextView) custom_toast_view.findViewById(R.id.custom_toast_message);
        toast_message.setText(msg);
        CommonDialog.setToastMessageView(a, custom_toast_view, toast_message);
        toast.setView(custom_toast_view);
        return toast;
    }

    public static void showPopupMessageAsUpAnchorView(Activity a, View anchor,
            String msg, int duration) {
        CommonDialog.showPopupDropDownMessage(false, a, anchor, msg, duration, 0);
    }

    public static void showPopupMessageAsUpAnchorView(Activity a, View anchor,
            String msg, int duration, int yOffset) {
        CommonDialog.showPopupDropDownMessage(false, a, anchor, msg, duration, -yOffset);
    }

    public static void showPopupMessageAsDownAnchorView(Activity a, View anchor,
            String msg, int duration) {
        CommonDialog.showPopupDropDownMessage(true, a, anchor, msg, duration, 0);
    }

    public static void showPopupMessageAsDownAnchorView(Activity a, View anchor,
            String msg, int duration, int yOffset) {
        CommonDialog.showPopupDropDownMessage(true, a, anchor, msg, duration, yOffset);
    }

    public static void showPopupDropDownMessage(boolean down_direction,
            Activity a, View anchor, String msg, int duration, int yOffset) {
        LayoutInflater inflater = a.getLayoutInflater();
        LinearLayout custom_toast_view =
                (LinearLayout) inflater.inflate(R.layout.custom_toast_view, null);
        TextView toast_message =
                (TextView) custom_toast_view.findViewById(R.id.custom_toast_message);
        toast_message.setText(msg);
        CommonDialog.setToastMessageView(a, custom_toast_view, toast_message);
        final PopupWindow popupWindow = new PopupWindow();
        popupWindow.setTouchInterceptor(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == 4) {
                    popupWindow.dismiss();
                    return false;
                }
                return false;
            }
        });
        popupWindow.setTouchable(true);
        popupWindow.setFocusable(false);
        popupWindow.setOutsideTouchable(true);
        popupWindow.setWindowLayoutMode(-2, -2);
        anchor.postDelayed(new Runnable() {
            @Override
            public void run() {
                popupWindow.dismiss();
            }
        }, duration * 1000);
        popupWindow.setContentView(custom_toast_view);
        int spacer = (int) CommonDialog.toPixel(a.getResources(), 10);
        if (down_direction) {
            popupWindow.showAsDropDown(anchor, 0, spacer);
        } else {
            int yOffset_base = anchor.getHeight() + anchor.getHeight() / 2 + yOffset;
            popupWindow.showAsDropDown(anchor, 0, -yOffset_base - spacer);
        }
    }

    private static void setToastMessageView(Activity a, View custom_toast_view,
            TextView toast_message) {
        int fg_color = 0xFF000000;
        int bg_color = CommonDialog.getColorWithAlpha(TOAST_MESSAGE_BG_COLOR,
                TOAST_MESSAGE_OPACITY_90);
        if (ThemeUtil.isLightThemeUsed(a)) {
            fg_color = 0xFFFFFFFF;
            bg_color = CommonDialog.getColorWithAlpha(TOAST_MESSAGE_BG_COLOR_LIGHT,
                    TOAST_MESSAGE_OPACITY_90);
        }
        toast_message.setTextColor(fg_color);
        GradientDrawable drawable2 = new GradientDrawable();
        drawable2.setStroke(3, bg_color);
        drawable2.setCornerRadius(11.0f);
        drawable2.setColor(bg_color);
        custom_toast_view.setBackground(drawable2);
    }

    // ResourceType: the 16973839 raw style int below is the verbatim
    // javap-recovered aar constant (= android.R.style
    // .Theme_DeviceDefault_Dialog_NoTitle, the bytecode-literal the aar
    // shipped). NOT substituted with the android.R name — the phase18
    // DirectorySelectPreference precedent: resource-id equality is
    // unverifiable on the JVM (the unit-test framework jar reassigns
    // resource ids sequentially), and a wrong id silently breaks the
    // spin dialog's chrome. Suppressed with this rationale.
    @SuppressLint("ResourceType")
    public static Dialog showProgressSpinIndicator(Activity a) {
        Dialog dialog = new Dialog(a, 16973839); // android.R.style.Theme_DeviceDefault_Dialog_NoTitle (bytecode-literal)
        dialog.requestWindowFeature(1);
        dialog.setContentView(R.layout.progress_spin_indicator_dlg);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }

    // WrongConstant: the raw `1` below is the verbatim javap-recovered
    // aar constant (= TypedValue.COMPLEX_UNIT_DIP — pinned value-equal
    // by the compile-time framework jar; the aar shipped the literal,
    // and the value is provably the constant, but keeping the literal
    // preserves the bytecode-faithful shape per the phase18
    // AndroidResourceConstantEquivalenceTest precedent).
    @SuppressLint("WrongConstant")
    public static final float toPixel(Resources res, int dip) {
        float px = TypedValue.applyDimension(1, (float) dip,
                (DisplayMetrics) res.getDisplayMetrics());
        return px;
    }

    public static void setDlgBoxSizeCompact(Dialog dialog) {
        if (dialog == null) {
            return;
        }
        CommonDialog.setDefaultDlgBoxSizeCompact(dialog);
        CommonDialog.setDlgBoxPosition(dialog,
                (int) CommonDialog.toPixel(dialog.getContext().getResources(), 80));
    }

    private static void setDefaultDlgBoxSizeCompact(Dialog dialog) {
        if (dialog == null) {
            return;
        }
        int w = dialog.getWindow().getWindowManager().getDefaultDisplay().getWidth();
        int h = dialog.getWindow().getWindowManager().getDefaultDisplay().getHeight();
        int nw = 0;
        nw = w > h ? (w > 800 ? (w >= 1200 ? w / 3 * 2 : 800) : -1) : -1;
        dialog.getWindow().setLayout(nw, -2);
    }

    public static void setDlgBoxSizeCompactWithInput(Dialog dialog) {
        if (dialog == null) {
            return;
        }
        CommonDialog.setDlgBoxSizeCompactWithInput(dialog,
                (int) CommonDialog.toPixel(dialog.getContext().getResources(), 80));
    }

    public static void setDlgBoxSizeCompactWithInput(Dialog dialog, int margin_pix) {
        if (dialog == null) {
            return;
        }
        CommonDialog.setDefaultDlgBoxSizeCompact(dialog);
        CommonDialog.setDlgBoxPosition(dialog, margin_pix);
    }

    // WrongConstant: the raw `48` below is the verbatim javap-recovered
    // aar constant (= Gravity.TOP — value-equal, provable from the
    // compile-time framework jar; the aar shipped the literal, and the
    // raw int keeps the bytecode-faithful shape per the phase18
    // precedent: this whole family (gravity 48, applyDimension unit 1,
    // Dialog style 16973839, setWindowLayoutMode -2/-2) is
    // bytecode-literal fidelity).
    @SuppressLint("WrongConstant")
    private static void setDlgBoxPosition(Dialog dialog, int margin_pix) {
        WindowManager.LayoutParams lp = dialog.getWindow().getAttributes();
        lp.gravity = 48;
        lp.y = margin_pix;
        dialog.getWindow().setAttributes(lp);
    }

    public static void setDlgBoxSizeLimit(Dialog dlg, boolean set_max) {
        if (dlg == null) {
            return;
        }
        if (!set_max) {
            CommonDialog.setDlgBoxSizeCompact(dlg);
        } else {
            dlg.getWindow().setLayout(-1, -1);
        }
    }

    public static void setDlgBoxSizeLimitWithInput(Dialog dlg, boolean set_max) {
        if (dlg == null) {
            return;
        }
        if (!set_max) {
            CommonDialog.setDlgBoxSizeCompactWithInput(dlg);
        } else {
            dlg.getWindow().setLayout(-1, -1);
        }
    }

    public static void setDlgBoxSizeHeightMax(Dialog dlg) {
        if (dlg == null) {
            return;
        }
        dlg.getWindow().setLayout(-2, -1);
    }

    public static void setMenuItemEnabled(Activity a, Menu menu,
            MenuItem menu_item, boolean enabled) {
        if (ThemeUtil.isLightThemeUsed(a)) {
            menu_item.setEnabled(enabled);
            SpannableString s = new SpannableString(menu_item.getTitle());
            if (enabled) {
                s.setSpan(new ForegroundColorSpan(0xFF000000), 0, s.length(), 0);
            } else {
                s.setSpan(new ForegroundColorSpan(0xFFCCCCCC), 0, s.length(), 0);
            }
            menu_item.setTitle(s);
        } else {
            menu_item.setEnabled(enabled);
        }
    }

    public static void setButtonEnabled(Activity a, Button btn, boolean enabled) {
        if (ThemeUtil.isLightThemeUsed(a)) {
            if (enabled) {
                btn.setAlpha(1.0f);
            } else {
                btn.setAlpha(0.4f);
            }
        }
        btn.setEnabled(enabled);
    }

    public static void setViewEnabled(Activity a, View v, boolean enabled) {
        if (ThemeUtil.isLightThemeUsed(a)) {
            if (enabled) {
                v.setAlpha(1.0f);
            } else {
                v.setAlpha(0.4f);
            }
        }
        v.setEnabled(enabled);
    }

    public void fileSelectorFileOnly(boolean inc_mp, String mount_point,
            String dir_name, String file_name, String title, NotifyEvent ntfy) {
        boolean include_root = false;
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, false, false, 2, true, inc_mp, mount_point,
                dir_name, file_name, title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorFileOnlyWithCreate(boolean inc_mp, String mount_point,
            String dir_name, String file_name, String title, NotifyEvent ntfy) {
        boolean include_root = false;
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, true, false, 2, true, inc_mp, mount_point,
                dir_name, file_name, title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorDirOnly(Boolean inc_mp, String mount_point,
            String dir_name, String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, false, false, 1, true, inc_mp, mount_point,
                dir_name, "", title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorDirOnlyWithCreate(Boolean inc_mp, String mount_point,
            String dir_name, String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, true, false, 1, true, inc_mp, mount_point,
                dir_name, "", title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorFileOnlyHideMP(Boolean inc_mp, String mount_point,
            String dir_name, String file_name, String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, false, true, 2, true, inc_mp, mount_point,
                dir_name, file_name, title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorFileOnlyWithCreateHideMP(boolean inc_mp,
            String mount_point, String dir_name, String file_name,
            String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, true, true, 2, true, inc_mp, mount_point,
                dir_name, file_name, title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorDirOnlyHideMP(boolean inc_mp, String mount_point,
            String dir_name, String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, false, true, 1, true, inc_mp, mount_point,
                dir_name, "", title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }

    public void fileSelectorDirOnlyWithCreateHideMP(boolean inc_mp,
            String mount_point, String dir_name, String title, NotifyEvent ntfy) {
        CommonFileSelector fsdf = CommonFileSelector.newInstance(
                false, true, true, 1, true, inc_mp, mount_point,
                dir_name, "", title);
        fsdf.showDialog(this.mFragMgr, fsdf, ntfy);
    }
}
