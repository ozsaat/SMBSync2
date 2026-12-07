package com.sentaroh.android.Utilities.Widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

/**
 * Source port of the Utilities-1.0.19 aar's CustomSpinnerAdapter
 * (phase22 Stage F widget cluster). Recovered from the pre-strip aar
 * bytecode (CFR + javap -c; census at
 * .opencode/plans/v2/notes/phase22-census.md). The plain
 * spinner-row substrate the app's AdapterWifiOption subclasses
 * (SyncTaskEditor.java — getDropDownView override rides on this
 * class's ArrayAdapter parent, keep the surface).
 *
 * Upstream quirks FROZEN verbatim:
 * - hardcoded drawable int 17301506 (0x01080002 =
 *   android.R.drawable.arrow_down_float — docs-lens correction on
 *   the hex expansion; the name is verified against android.jar)
 *   — drawn on EVERY getView bind, left slot only;
 * - compound drawable padding 10 (px, not dip);
 * - the getView convertView branch REUSES the incoming view when
 *   non-null WITHOUT re-binding text — only the null-branch calls
 *   super.getView (the recycled row keeps whatever text the recycler
 *   gave it; shipped shape, ResourceTypeId lint-suppressed).
 */
public class CustomSpinnerAdapter
        extends ArrayAdapter<String> {
    private Context mContext;

    public CustomSpinnerAdapter(Context c, int textViewResourceId) {
        super(c, textViewResourceId);
        this.mContext = c;
    }

    // 17301506 = android.R.drawable.arrow_down_float — raw resource
    // id, kept verbatim (phase18 ResourceType precedent: unit-test
    // framework jars reassign resource ids, so raw ints are the
    // fidelity-preserving choice)
    @SuppressWarnings("ResourceType")
    public View getView(int position, View convertView, ViewGroup parent) {
        TextView view = convertView == null ? (TextView) super.getView(position, convertView, parent) : (TextView) convertView;
        view.setText(this.getItem(position));
        view.setCompoundDrawablePadding(10);
        view.setCompoundDrawablesWithIntrinsicBounds(this.mContext.getResources().getDrawable(17301506), null, null, null);
        return view;
    }
}
