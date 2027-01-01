package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.Utilities.ThreadCtrl;

import java.util.HashMap;
import java.util.Map;

import static com.sentaroh.android.SMBSync2.Constants.*;

/** One outstanding question per engine. Only state transitions run under this monitor. */
public final class ConfirmHandshake<C> {
    public static final class Prompt {
        public final long id;
        public final String type, path, destination;

        private Prompt(long id, String type, String path, String destination) {
            this.id = id;
            this.type = type;
            this.path = path;
            this.destination = destination;
        }
    }

    // Owned by one SyncThreadWorkArea across its queued tasks. Files and directories
    // share the upstream delete accelerator. No choice survives a new engine run.
    static final class Decisions {
        private final Map<String, Integer> sticky = new HashMap<>();
    }

    interface Effects<C> {
        void pause();
        void show(C callback) throws Exception;
        void hide(C callback) throws Exception;
        void resumeSync();
        default void failed(Exception failure) {}
    }

    private final ThreadCtrl control;
    private C callback;
    private long sequence;
    private boolean active, background, manual;
    private Prompt prompt;
    private int response;

    public ConfirmHandshake(ThreadCtrl control) {
        this.control = control;
    }

    public synchronized C callback() {
        return callback;
    }

    public synchronized void attach(C owner) {
        if (owner == null) throw new IllegalArgumentException();
        if (callback != owner && prompt != null) {
            // The new Activity reads pending() on connection. Invalidate old listeners.
            prompt = new Prompt(++sequence, prompt.type, prompt.path, prompt.destination);
        }
        callback = owner;
    }

    public synchronized void detach(C owner) {
        if (callback != owner) return;
        callback = null;
        if (prompt != null) cancel();
    }

    public synchronized void background(boolean value) {
        background = value;
        if (background && !manual && prompt != null) cancel();
    }

    public synchronized boolean active() {
        return active;
    }

    public synchronized Prompt pending(C owner) {
        return callback == owner ? prompt : null;
    }

    public synchronized boolean reply(long id, int value) {
        if (prompt == null || prompt.id != id) return false;
        if (value != SMBSYNC2_CONFIRM_RESP_YES && value != SMBSYNC2_CONFIRM_RESP_YESALL
                && value != SMBSYNC2_CONFIRM_RESP_NO && value != SMBSYNC2_CONFIRM_RESP_NOALL) {
            cancel();
        } else {
            response = value;
            prompt = null;
            notifyAll();
        }
        return true;
    }

    public synchronized void cancel() {
        control.setDisabled();
        prompt = null;
        notifyAll();
    }

    boolean ask(Decisions decisions, boolean manualRequest, String type, String path,
                String destination, Effects<C> effects) {
        String group = SMBSYNC2_CONFIRM_REQUEST_DELETE_DIR.equals(type) ? SMBSYNC2_CONFIRM_REQUEST_DELETE_FILE : type;
        synchronized (this) {
            if (!control.isEnabled()) return false;
            if (active || Thread.currentThread().isInterrupted()) {
                cancel();
                return false;
            }
            Integer sticky = decisions.sticky.get(group);
            if (sticky != null) return sticky == SMBSYNC2_CONFIRM_RESP_YESALL;
            if (callback == null || (!manualRequest && background)) {
                cancel();
                return false;
            }
            active = true;
            manual = manualRequest;
            response = SMBSYNC2_CONFIRM_RESP_CANCEL;
            prompt = new Prompt(++sequence, type, path, destination);
        }

        try {
            int result;
            try {
                effects.pause();
                C owner = callback();
                if (pending(owner) != null) effects.show(owner);
                synchronized (this) {
                    while (prompt != null) wait();
                    result = response;
                    response = SMBSYNC2_CONFIRM_RESP_CANCEL;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                cancel();
                return false;
            } finally {
                finish(effects);
            }
            synchronized (this) {
                if (Thread.currentThread().isInterrupted()) cancel();
                if (!control.isEnabled()) return false;
                if (result == SMBSYNC2_CONFIRM_RESP_YESALL || result == SMBSYNC2_CONFIRM_RESP_NOALL) {
                    decisions.sticky.put(group, result);
                }
                return SyncConflictPolicyResolver.askResponseProceeds(result);
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            cancel();
            effects.failed(e);
            return false;
        } finally {
            synchronized (this) {
                active = false;
            }
        }
    }

    private void finish(Effects<C> effects) throws Exception {
        C owner;
        synchronized (this) {
            prompt = null;
            owner = callback;
        }
        try {
            if (owner != null) effects.hide(owner);
        } finally {
            effects.resumeSync();
        }
    }
}
