package com.sentaroh.android.Utilities.Dialog;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.view.KeyEvent;
import android.widget.Toast;

import com.sentaroh.android.Utilities.R;

/**
 * Source port of the Utilities-1.0.19 aar's DialogBackKeyListener
 * (phase20 Stage D dialog cluster): the dialog hard-back-key guard
 * that swallows KEYCODE_BACK and shows a throttled toast instead.
 * Recovered from the pre-strip aar bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase20-census.md).
 *
 * The toast message string lives in app res since phase19 under the
 * same name (msgs_dlg_hardkey_back_button) and resolves through the
 * com.sentaroh.android.Utilities.R transitive table (phase17 ThemeUtil
 * precedent). Raw ints kept as bytecode (framework constants pinned by
 * DialogClusterConstantsTest: KEYCODE_BACK==4, ACTION_DOWN==0).
 *
 * Upstream quirks FROZEN verbatim:
 * - the 1500ms throttle constant is a bare long literal in the
 *   comparison (not a named constant);
 * - Toast.setDuration(1500) (milliseconds, not LENGTH_* semantics —
 *   framework clamps internally; shipped behaviour kept).
 */
public class DialogBackKeyListener
        implements DialogInterface.OnKeyListener {
    private Context context;
    private Toast toast = null;
    private long last_show_time = 0L;

    // WrongConstant: the raw `0` (LENGTH_SHORT — value-equal, provable
    // from the framework jar) and setDuration(1500) (milliseconds, not
    // LENGTH_* semantics; framework clamps internally) are the verbatim
    // aar bytecode-literals, family-wide in this port (phase18
    // precedent: keep the shipped shape, no constant substitutions).
    @SuppressLint("WrongConstant")
    public DialogBackKeyListener(Context c) {
        this.context = c;
        this.toast = Toast.makeText(this.context,
                c.getString(R.string.msgs_dlg_hardkey_back_button), 0);
        this.toast.setDuration(1500);
    }

    public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
        if (keyCode == 4 && event.getAction() == 0) {
            if (this.last_show_time + 1500L < System.currentTimeMillis()) {
                this.toast.show();
                this.last_show_time = System.currentTimeMillis();
            }
            return true;
        }
        return false;
    }
}
