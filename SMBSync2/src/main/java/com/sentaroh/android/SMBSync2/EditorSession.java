package com.sentaroh.android.SMBSync2;

import com.sentaroh.android.Utilities.NotifyEvent;

/** Main-thread ownership of modal replies. The retained draft outlives these requests. */
final class EditorSession {
    private boolean active;
    private NotifyEvent pending;
    private boolean confirmation;

    void startView() {
        if (active) cancelRequest();
        active = true;
    }

    void endView(boolean recreating) {
        active = false;
        // MessageDialogFragment retains the question across recreation.
        // Only its draft-level answer can follow the editor to a new host.
        if (!recreating || !confirmation) cancelRequest();
    }

    void cancelRequest() {
        if (pending != null) pending.removeListener();
        pending = null;
    }

    NotifyEvent newPicker() {
        return newRequest(false);
    }

    NotifyEvent newConfirmation() {
        return newRequest(true);
    }

    private NotifyEvent newRequest(boolean retainQuestion) {
        if (!active) throw new IllegalStateException("No editor view");
        cancelRequest();
        confirmation = retainQuestion;
        // None of the editor listeners need a Context argument. A retained
        // dialog can hold this event even after its original window is gone.
        pending = new NotifyEvent(null) {
            @Override public void notifyToListener(boolean positive, Object[] values) {
                if (!active || pending != this) return;
                pending = null;
                try {
                    super.notifyToListener(positive, values);
                } finally {
                    removeListener();
                }
            }
        };
        return pending;
    }
}
