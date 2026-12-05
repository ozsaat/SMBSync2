package com.sentaroh.android.Utilities;

import android.content.Context;

import java.util.EventListener;

/**
 * Clean-room port of the Utilities-1.0.19 aar's NotifyEvent
 * (bytecode-recovered semantics, phase17 Stage A' leaf). Same FQCN,
 * same members: 43 aar-internal setListener/notifyToListener sites
 * (19+24, measured post-strip) and 149 app ctor sites resolve against
 * this class after the strip.
 *
 * The Context ctor parameter is stored and handed back to the listener
 * — never dereferenced by this class's own logic — so JVM tests can
 * pass null (phase17 oracle contract).
 *
 * Quirk ledger: notifyToListener DEREFERENCES the listener
 * unconditionally — after removeListener() (or before setListener)
 * a notify throws NPE, never a silent no-op nor a stale dispatch. Do
 * NOT "fix" (NotifyEventTest pins it; the aar behaved identically).
 */
public class NotifyEvent {
    private NotifyEventListener listener = null;
    private Context context;

    public NotifyEvent(Context c) {
        this.context = c;
    }

    public void notifyToListener(boolean isPositive, Object[] o) {
        if (isPositive) {
            this.listener.positiveResponse(this.context, o);
        } else {
            this.listener.negativeResponse(this.context, o);
        }
    }

    public void setListener(NotifyEventListener listener) {
        this.listener = listener;
    }

    public void removeListener() {
        this.listener = null;
    }

    public static interface NotifyEventListener
            extends EventListener {
        public void positiveResponse(Context var1, Object[] var2);

        public void negativeResponse(Context var1, Object[] var2);
    }
}
