package com.sentaroh.android.Utilities;

/**
 * Clean-room port of the Utilities-1.0.19 aar's ThemeColorList
 * (bytecode-recovered semantics, phase17 Stage A' leaf). Same FQCN,
 * same public int fields (ARGB, default white): ~120 app field-read
 * sites across 11 app files and the
 * surviving aar dialogs read them by field access — descriptor pinned.
 */
public class ThemeColorList {
    public int text_background_color = -1;
    public int text_color_disabled = -1;
    public int text_color_error = -1;
    public int text_color_warning = -1;
    public int title_background_color = -1;
    public int title_text_color = -1;
    public int text_color_sync_started = -1;
    public int text_color_sync_success = -1;
    public int text_color_sync_cancel = -1;
    public int text_color_file_delete = -1;
    public int text_color_file_replace = -1;
}
