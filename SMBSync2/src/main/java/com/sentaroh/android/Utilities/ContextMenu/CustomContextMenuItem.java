package com.sentaroh.android.Utilities.ContextMenu;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;

/**
 * Source port of the Utilities-1.0.19 aar's CustomContextMenuItem
 * (phase22 Stage F). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md).
 *
 * The menu row DTO: public final text/image, mutable menu_enabled
 * (default true). Four ctor shapes (int/string text id, image id
 * optional-by -1, enabled flag optional).
 */
public class CustomContextMenuItem {
    public final CharSequence text;
    public final Drawable image;
    public boolean menu_enabled = true;

    public CustomContextMenuItem(Resources res, int textResourceId, int imageResourceId) {
        this.text = res.getString(textResourceId);
        this.image = imageResourceId != -1 ? res.getDrawable(imageResourceId) : null;
    }

    public CustomContextMenuItem(Resources res, CharSequence title, int imageResourceId) {
        this.text = title;
        this.image = imageResourceId != -1 ? res.getDrawable(imageResourceId) : null;
    }

    public CustomContextMenuItem(Resources res, int textResourceId, int imageResourceId, boolean enabled) {
        this.text = res.getString(textResourceId);
        this.image = imageResourceId != -1 ? res.getDrawable(imageResourceId) : null;
        this.menu_enabled = enabled;
    }

    public CustomContextMenuItem(Resources res, CharSequence title, int imageResourceId, boolean enabled) {
        this.text = title;
        this.image = imageResourceId != -1 ? res.getDrawable(imageResourceId) : null;
        this.menu_enabled = enabled;
    }

    public static interface CustomContextMenuOnCleanupListener {
        public void onCleanup();
    }

    public static interface CustomContextMenuOnClickListener {
        public void onClick(CharSequence var1);
    }
}
