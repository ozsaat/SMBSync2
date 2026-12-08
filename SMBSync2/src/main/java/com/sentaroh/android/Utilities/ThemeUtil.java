package com.sentaroh.android.Utilities;

import android.app.Activity;
import android.content.Context;
import android.util.TypedValue;

import com.sentaroh.android.SMBSync2.R;
import com.sentaroh.android.Utilities.ThemeColorList;

/**
 * Clean-room port of the Utilities-1.0.19 aar's ThemeUtil
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the theme
 * colour resolver. Reads the app-res (since phase19) AppUsedTheme
 * attribute; through phase24 it resolved through the AGP-generated
 * com.sentaroh.android.Utilities.R (generated for the aar's library
 * package); the aar's deletion retired that R and this class now
 * imports the app R (same merged-table ids — nonTransitiveRClass
 * stays false, so the app R table carries every library symbol it
 * reads). Maps 1=Light, 2=Black, else Default, and hands out the
 * style ids for setTheme(...) at 9 app/aar call sites.
 *
 * The three ARGB tables are frozen by ThemeUtilTest (values recovered
 * from aar bytecode ldc constants). The light theme's warning colour
 * was Color.argb(255,192,0,255) upstream — folded to the equivalent
 * literal 0xFFC000FF (same constant the compiler emits; pure-function
 * equivalence, verified by oracle).
 */
public class ThemeUtil {
    public static final int THEME_BLACK = 2;
    public static final int THEME_DEFAULT = 0;
    public static final int THEME_LIGHT = 1;
    public static final int FOREST_GREEN = 0xFF228B22;
    public static final int DKCYAN = 0xFF0088FF;

    public ThemeUtil() {
    }

    private static void setLightTheme(ThemeColorList tcd) {
        tcd.text_color_disabled = 0xFF888888;
        tcd.text_background_color = 0xFFC0C0C0;
        tcd.text_color_warning = 0xFFC000FF; // Color.argb(255,192,0,255) upstream
        tcd.text_color_error = 0xFFFF0000;
        tcd.title_text_color = 0xFFFFFFFF;
        tcd.title_background_color = 0xFF202020;
        tcd.text_color_sync_started = DKCYAN;
        tcd.text_color_sync_success = FOREST_GREEN;
        tcd.text_color_sync_cancel = tcd.text_color_warning;
        tcd.text_color_file_delete = tcd.text_color_error;
        tcd.text_color_file_replace = tcd.text_color_warning;
    }

    private static void setDefaultTheme(ThemeColorList tcd) {
        tcd.text_color_disabled = 0xFF888888;
        tcd.text_background_color = 0xFF303030;
        tcd.text_color_warning = 0xFFFFFF00;
        tcd.text_color_error = 0xFFFF0000;
        tcd.title_text_color = 0xFFFFFFFF;
        tcd.title_background_color = 0xFF202020;
        tcd.text_color_sync_started = 0xFFFFFFFF;
        tcd.text_color_sync_success = 0xFF00FF00;
        tcd.text_color_sync_cancel = tcd.text_color_warning;
        tcd.text_color_file_delete = tcd.text_color_error;
        tcd.text_color_file_replace = tcd.text_color_warning;
    }

    private static void setBlackTheme(ThemeColorList tcd) {
        tcd.text_color_disabled = 0xFF888888;
        tcd.text_background_color = 0xFF000000;
        tcd.text_color_warning = 0xFFFFFF00;
        tcd.text_color_error = 0xFFFF0000;
        tcd.title_text_color = 0xFFFFFFFF;
        tcd.title_background_color = 0xFF000000;
        tcd.text_color_sync_started = 0xFFFFFFFF;
        tcd.text_color_sync_success = 0xFF00FF00;
        tcd.text_color_sync_cancel = tcd.text_color_warning;
        tcd.text_color_file_delete = tcd.text_color_error;
        tcd.text_color_file_replace = tcd.text_color_warning;
    }

    public static ThemeColorList getThemeColorList(Context a) {
        ThemeColorList tcd = new ThemeColorList();
        TypedValue outValue = new TypedValue();
        boolean rc = a.getTheme().resolveAttribute(R.attr.AppUsedTheme, outValue, true);
        if (outValue.data == 1) {
            ThemeUtil.setLightTheme(tcd);
        } else if (outValue.data == 2) {
            ThemeUtil.setBlackTheme(tcd);
        } else {
            ThemeUtil.setDefaultTheme(tcd);
        }
        return tcd;
    }

    public static int getAppTheme(Context a) {
        TypedValue outValue = new TypedValue();
        boolean rc = a.getTheme().resolveAttribute(R.attr.AppUsedTheme, outValue, true);
        int theme = 0;
        theme = outValue.data == 1 ? R.style.MainLight
                : (outValue.data == 2 ? R.style.MainBlack : R.style.Main);
        return theme;
    }

    public static boolean isLightThemeUsed(Context a) {
        TypedValue outValue = new TypedValue();
        boolean rc = a.getTheme().resolveAttribute(R.attr.AppUsedTheme, outValue, true);
        boolean result = false;
        if (outValue.data == 1) {
            result = true;
        }
        return result;
    }

    public static boolean isLightThemeUsed(Activity a) {
        TypedValue outValue = new TypedValue();
        boolean rc = a.getTheme().resolveAttribute(R.attr.AppUsedTheme, outValue, true);
        boolean result = false;
        if (outValue.data == 1) {
            result = true;
        }
        return result;
    }
}
