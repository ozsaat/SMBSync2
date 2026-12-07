package com.sentaroh.android.Utilities.Widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Resources;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.sentaroh.android.Utilities.Slf4jCompat.Logger;
import com.sentaroh.android.Utilities.Slf4jCompat.LoggerFactory;
import com.sentaroh.android.Utilities.StringUtil;

/**
 * Source port of the Utilities-1.0.19 aar's NonWordwrapButton
 * (phase22 Stage F widget cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The
 * measure-time text-splitter that forces explicit newlines at pixel
 * boundaries so long paths never wrap mid-token.
 *
 * Upstream quirks FROZEN verbatim:
 * - onMeasure/onSizeChanged are FINAL protected overrides (app
 *   subclasses cannot interfere with the split pipeline);
 * - the word-wrap BYPASS condition is
 *   !(wordwrap || (maxLines <= 1 && maxLines >= 0)): getMaxLines()
 *   == -1 (unset) means SPLIT even in wordwrap-enabled=false state
 *   only through the first clause — the doubled maxLines check is
 *   the shipped shape;
 * - buildSplitText: breakText measures against width-1 px; a
 *   positive cr_pos branch re-measures the head; nc past the tail
 *   (nc > length-start-1) does NOT insert — start jumps past, an
 *   off-by-one family frozen (paint-breakText output drives it);
 * - the width&lt;=0 branch splits the ORIGINAL text on "\n" for the
 *   line count without inserting anything;
 * - mSpannableSplitText is reused (onLayout re-setTexts it in the
 *   mOrgBufferType, onMeasure in SPANNABLE) — buffer-type duality
 *   is shipped behaviour;
 * - toPixel raw 1 = TypedValue.COMPLEX_UNIT_DIP (phase20 precedent),
 *   private static, part of the member-diff surface though unused
 *   by the class's own bodies.
 *
 * AppCompatCustomView: suppressed deliberately — reparenting to
 * androidx.appcompat.widget.AppCompatButton would change the
 * shipped hierarchy (AppCompat tinting differences, instanceof
 * surface); the aar extended the framework Button and this port
 * keeps that parent verbatim (phase18 documented-suppression
 * precedent).
 */
@SuppressLint("AppCompatCustomView")
public class NonWordwrapButton
        extends Button {
    private static Logger log = LoggerFactory.getLogger(NonWordwrapButton.class);
    private CharSequence mOrgText = "";
    private TextView.BufferType mOrgBufferType = TextView.BufferType.NORMAL;
    private int mSplitTextLineCount = 0;
    private SpannableStringBuilder mSpannableSplitText = null;
    private boolean mWordWrapMode = false;
    private boolean mDebugEnabled = false;

    public NonWordwrapButton(Context context) {
        super(context);
        if (this.mDebugEnabled) {
            log.info("constructor 1");
        }
    }

    public NonWordwrapButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        if (this.mDebugEnabled) {
            log.info("constructor 2");
        }
    }

    public NonWordwrapButton(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        if (this.mDebugEnabled) {
            log.info("constructor 3");
        }
    }

    public NonWordwrapButton(Context context, AttributeSet attrs, int defStyle, int defStyleRes) {
        super(context, attrs, defStyle, defStyleRes);
        if (this.mDebugEnabled) {
            log.info("constructor 4");
        }
    }

    public void setDebugEnable(boolean enabled) {
        this.mDebugEnabled = enabled;
    }

    public void setWordWrapEnabled(boolean word_wrap_enabled) {
        this.mWordWrapMode = word_wrap_enabled;
    }

    public boolean isWordWrapEnabled() {
        return this.mWordWrapMode;
    }

    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (this.mDebugEnabled) {
            log.info("onLayout changed=" + changed + ", left=" + left + ", top=" + top + ", right=" + right + ", bottom=" + bottom);
        }
        if (!(this.isWordWrapEnabled() || this.getMaxLines() <= 1 && this.getMaxLines() >= 0)) {
            super.setText(this.mSpannableSplitText, this.mOrgBufferType);
            if (this.mDebugEnabled) {
                log.info("onLayout setText issued, length=" + this.mSpannableSplitText.length());
            }
        }
    }

    protected final void onMeasure(int w, int h) {
        // the aar computes paint FIRST — a live getPaint() invoke in
        // the onMeasure multiset (unused local; keep verbatim)
        TextPaint paint = this.getPaint();
        if (this.mDebugEnabled) {
            log.info("onMeasure w=" + View.MeasureSpec.getSize(w) + ", h=" + View.MeasureSpec.getSize(h));
        }
        if (!(this.isWordWrapEnabled() || this.getMaxLines() <= 1 && this.getMaxLines() >= 0)) {
            this.mSpannableSplitText = this.buildSplitText(View.MeasureSpec.getSize(w), View.MeasureSpec.getSize(h));
            super.setText(this.mSpannableSplitText, TextView.BufferType.SPANNABLE);
            if (this.mDebugEnabled) {
                log.info("onMeasure setText issued, length=" + this.mSpannableSplitText.length());
            }
            super.onMeasure(w, h);
        } else {
            super.onMeasure(w, h);
        }
    }

    protected final void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (this.mDebugEnabled) {
            log.info("onSizeChanged w=" + w + ", h=" + h + ", oldw=" + oldw + ", oldh=" + oldh);
        }
    }

    public void setText(CharSequence text, TextView.BufferType type) {
        this.mOrgText = text;
        this.mOrgBufferType = type;
        super.setText(text, type);
        if (this.mDebugEnabled) {
            log.info("setText length=" + text.length() + ", type=" + type.toString() + ", text=" + text);
        }
    }

    public CharSequence getOriginalText() {
        return this.mOrgText;
    }

    public int length() {
        return this.mOrgText.length();
    }

    public SpannableStringBuilder buildSplitText(int w, int h) {
        TextPaint paint = this.getPaint();
        int wpl = this.getCompoundPaddingLeft();
        int wpr = this.getCompoundPaddingRight();
        int width = w - wpl - wpr;
        if (this.mDebugEnabled) {
            log.info("buildSplitText width=" + width + ", w=" + w + ", wpl=" + wpl + ", wpr=" + wpr + ", h=" + h + ", length=" + this.mOrgText.length() + ", Text=" + this.mOrgText.toString());
        }
        SpannableStringBuilder output = null;
        boolean add_cr_cnt = false;
        if (width <= 0) {
            output = new SpannableStringBuilder(this.mOrgText);
            this.mSplitTextLineCount = this.mOrgText.toString().split("\n").length;
        } else {
            output = new SpannableStringBuilder(this.mOrgText);
            int start = 0;
            if (this.mDebugEnabled) {
                log.info("buildSplitText input length=" + output.length());
                log.info("buildSplitText input  hex =" + StringUtil.getDumpFormatHexString(this.mOrgText.toString().getBytes(), 0, this.mOrgText.toString().getBytes().length));
            }
            if (output.length() > 1) {
                while (start < output.length()) {
                    int nc;
                    String in_text = output.subSequence(start, output.length()).toString();
                    int cr_pos = in_text.indexOf("\n");
                    if (cr_pos > 0) {
                        in_text = output.subSequence(start, start + cr_pos).toString();
                        nc = paint.breakText(in_text, true, width - 1, null);
                        if (output.charAt(start + nc) != '\n') {
                            output.insert(start + nc, "\n");
                        }
                        start = start + nc + 1;
                        continue;
                    }
                    if (cr_pos == 0) {
                        ++start;
                        continue;
                    }
                    nc = paint.breakText(in_text, true, width - 1, null);
                    if (nc <= output.length() - start - 1) {
                        output.insert(start + nc, "\n");
                        start = start + nc + 1;
                        continue;
                    }
                    start = start + nc + 1;
                }
            }
            this.mSplitTextLineCount = output.toString().split("\n").length;
        }
        if (this.mDebugEnabled) {
            log.info("buildSplitText Number of Lines=" + this.mSplitTextLineCount);
            log.info("buildSplitText output char=" + output.toString());
            log.info("buildSplitText output hex =" + StringUtil.getDumpFormatHexString(output.toString().getBytes(), 0, output.toString().getBytes().length));
        }
        return output;
    }

    // applyDimension unit 1 = TypedValue.COMPLEX_UNIT_DIP — pinned
    // value-equal on the JVM (phase20 CommonDialog.toPixel precedent)
    @SuppressLint("WrongConstant")
    private static final float toPixel(Resources res, int dp) {
        float px = TypedValue.applyDimension(1, dp, res.getDisplayMetrics());
        return px;
    }
}
