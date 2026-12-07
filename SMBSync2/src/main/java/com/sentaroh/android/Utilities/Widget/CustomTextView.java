package com.sentaroh.android.Utilities.Widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.InputFilter;
import android.util.AttributeSet;
import android.widget.TextView;

/**
 * Source port of the Utilities-1.0.19 aar's CustomTextView (phase22
 * Stage F widget cluster). Recovered from the pre-strip aar bytecode
 * (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The
 * filter-installed non-wordwrap text sink behind the file-select
 * dialogs and common dialog message pane.
 *
 * Census correction (live-oracle discovery): the orchestrator hint
 * listed CustomTextViewFilter as a dead candidate — javap proves
 * CustomTextView.setWrapFilter INSTANTIATES it (new +
 * CustomTextViewFilter(this)); the pair is LIVE and both port.
 *
 * Upstream quirks FROZEN verbatim:
 * - getText()/length() return the ORIGINAL text (mOrgText), NOT the
 *   filtered content on screen — callers rely on the original;
 * - onLayout re-issues setText(mOrgText, mOrgBufferType) on every
 *   layout pass (the filter re-runs through setText);
 * - setWrapFilter in EVERY ctor — the XML-inflated path installs the
 *   filter at construction, before any text arrives.
 *
 * AppCompatCustomView: suppressed deliberately — reparenting to
 * androidx.appcompat.widget.AppCompatTextView would change the
 * shipped hierarchy (AppCompat tinting/auto-sizing differences,
 * instanceof surface); the aar extended the framework TextView and
 * this port keeps that parent verbatim (phase18 documented-
 * suppression precedent; NonWordwrapTextView/Button keep their
 * framework parents for the same reason).
 */
@SuppressLint("AppCompatCustomView")
public class CustomTextView
        extends TextView {
    private CharSequence mOrgText = "";
    private TextView.BufferType mOrgBufferType = TextView.BufferType.NORMAL;
    private boolean mWordWrapMode = false;

    public CustomTextView(Context context) {
        super(context);
        this.setWrapFilter();
    }

    public CustomTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.setWrapFilter();
    }

    public CustomTextView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this.setWrapFilter();
    }

    private void setWrapFilter() {
        if (this.isWordWrapMode()) {
            this.setFilters(new InputFilter[0]);
        } else {
            this.setFilters(new InputFilter[]{new CustomTextViewFilter(this)});
        }
    }

    public void setWordWrapMode(boolean word_wrap_mode) {
        this.mWordWrapMode = word_wrap_mode;
        this.setWrapFilter();
    }

    public boolean isWordWrapMode() {
        return this.mWordWrapMode;
    }

    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        this.setText(this.mOrgText, this.mOrgBufferType);
    }

    public void setText(CharSequence text, TextView.BufferType type) {
        this.mOrgText = text;
        this.mOrgBufferType = type;
        super.setText(text, type);
    }

    public CharSequence getText() {
        return this.mOrgText;
    }

    public int length() {
        return this.mOrgText.length();
    }
}
