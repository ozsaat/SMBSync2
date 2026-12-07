package com.sentaroh.android.Utilities.Widget;

import android.text.InputFilter;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;

/**
 * Source port of the Utilities-1.0.19 aar's CustomTextViewFilter
 * (phase22 Stage F widget cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The InputFilter
 * CustomTextView installs in every non-wordwrap ctor.
 *
 * Upstream quirks FROZEN verbatim:
 * - width &lt;= 0 returns the source UNCHANGED (pre-layout state);
 * - an explicit '\n' in the source appends the pending head WITHOUT
 *   inserting an extra "\n" — start tracks to the newline index and
 *   the NEXT iteration's cr_pos==0 path advances past it (the
 *   newline itself is never duplicated);
 * - wrap inserts "\n" via Layout.getDesiredWidth measure loop —
 *   spans (subSequence ranges) measured against the view's own
 *   TextPaint.
 */
public class CustomTextViewFilter
        implements InputFilter {
    private final CustomTextView view;

    public CustomTextViewFilter(CustomTextView view) {
        this.view = view;
    }

    public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
        int wpr;
        int wpl;
        TextPaint paint = this.view.getPaint();
        int w = this.view.getWidth();
        int width = w - (wpl = this.view.getCompoundPaddingLeft()) - (wpr = this.view.getCompoundPaddingRight());
        if (width <= 0) {
            return source;
        }
        SpannableStringBuilder result = new SpannableStringBuilder();
        for (int index = start; index < end; ++index) {
            float rts = Layout.getDesiredWidth(source, start, index + 1, paint);
            if (rts > width) {
                result.append(source.subSequence(start, index));
                result.append("\n");
                start = index;
                continue;
            }
            if (source.charAt(index) != '\n') continue;
            result.append(source.subSequence(start, index));
            start = index;
        }
        if (start < end) {
            result.append(source.subSequence(start, end));
        }
        return result;
    }
}
