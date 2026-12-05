package com.sentaroh.android.Utilities;

/**
 * Clean-room port of the Utilities-1.0.19 aar's ThreadCtrl
 * (bytecode-recovered semantics, phase17 Stage A' leaf): the engine's
 * cancellation/status token — SyncService, the SyncThread workers and
 * GlobalParameters share instances and the monitor-based engine
 * handshake (wait/notify on these objects) depends on the transition
 * semantics frozen by ThreadCtrlTest.
 *
 * Upstream locking preserved verbatim: monitor blocks synchronize on
 * the FIELD'S CURRENT STRING VALUE (a quirk — the lock object changes
 * when the field is reassigned, and "0"/"1" interned constants are
 * process-wide monitors). Do not "fix" this into a dedicated lock: the
 * engine's wait/notify cadence rides on it (minimal-diff doctrine).
 */
public class ThreadCtrl {
    private static final boolean DEBUG = false;
    public static final String THREAD_ENABLED = "1";
    public static final String THREAD_DISABLED = "0";
    private String threadEnable = "1";
    private String threadMessage = "";
    public static final String THREAD_RESULT_SUCCESS = "0";
    public static final String THREAD_RESULT_CANCELLED = "C";
    public static final String THREAD_RESULT_ERROR = "E";
    private String threadStatus = "0";
    private boolean threadActive = false;
    private boolean activityForeGround = true;
    private int extra_id = 0;
    private Object[] extra_object = null;

    public final String toString() {
        return "threadEnabled=" + this.threadEnable + ",threadStatus=" + this.threadStatus
                + ", threadMessage=" + this.threadMessage;
    }

    public final void setThreadActive(boolean p) {
        this.threadActive = p;
    }

    public final boolean isThreadActive() {
        return this.threadActive;
    }

    public final void setActivityForeGround(boolean p) {
        this.activityForeGround = p;
    }

    public final boolean isActivityForeGround() {
        return this.activityForeGround;
    }

    public final boolean setThreadMessage(String msg) {
        String string = this.threadMessage;
        synchronized (string) {
            if (msg != null) {
                this.threadMessage = msg;
            }
        }
        return true;
    }

    public final String getThreadMessage() {
        String msg = "";
        String string = this.threadMessage;
        synchronized (string) {
            msg = this.threadMessage;
        }
        return msg;
    }

    public final boolean setThreadResultSuccess() {
        String string = this.threadStatus;
        synchronized (string) {
            this.threadStatus = "0";
        }
        return true;
    }

    public final boolean isThreadResultSuccess() {
        boolean rc = false;
        String string = this.threadStatus;
        synchronized (string) {
            rc = this.threadStatus.equals("0");
        }
        return rc;
    }

    public final boolean setThreadResultError() {
        String string = this.threadStatus;
        synchronized (string) {
            this.threadStatus = THREAD_RESULT_ERROR;
        }
        return true;
    }

    public final boolean isThreadResultError() {
        boolean rc = false;
        String string = this.threadStatus;
        synchronized (string) {
            rc = this.threadStatus.equals(THREAD_RESULT_ERROR);
        }
        return rc;
    }

    public final boolean setThreadResultCancelled() {
        String string = this.threadStatus;
        synchronized (string) {
            this.threadStatus = THREAD_RESULT_CANCELLED;
        }
        return true;
    }

    public final boolean isThreadResultCancelled() {
        boolean rc = false;
        String string = this.threadStatus;
        synchronized (string) {
            rc = this.threadStatus.equals(THREAD_RESULT_CANCELLED);
        }
        return rc;
    }

    public final String getThreadResult() {
        String rc = "";
        String string = this.threadStatus;
        synchronized (string) {
            rc = this.threadStatus;
        }
        return rc;
    }

    public final void initThreadCtrl() {
        String string = this.threadStatus;
        synchronized (string) {
            this.threadStatus = "0";
            this.threadEnable = THREAD_ENABLED;
            this.threadMessage = "";
            this.extra_id = 0;
            this.threadActive = false;
            this.extra_object = null;
            return;
        }
    }

    public final boolean isEnabled() {
        String string = this.threadEnable;
        synchronized (string) {
            return this.threadEnable.equals(THREAD_ENABLED);
        }
    }

    public final boolean setEnabled() {
        String string = this.threadEnable;
        synchronized (string) {
            this.threadEnable = THREAD_ENABLED;
            return true;
        }
    }

    public final boolean setDisabled() {
        String string = this.threadEnable;
        synchronized (string) {
            this.threadEnable = "0";
            return true;
        }
    }

    public final void setExtraDataInt(int p) {
        String string = this.threadEnable;
        synchronized (string) {
            this.extra_id = p;
        }
    }

    public final int getExtraDataInt() {
        String string = this.threadEnable;
        synchronized (string) {
            return this.extra_id;
        }
    }

    public final void setExtraDataObject(Object[] p) {
        String string = this.threadEnable;
        synchronized (string) {
            this.extra_object = p;
        }
    }

    public final Object[] getExtraDataObject() {
        String string = this.threadEnable;
        synchronized (string) {
            return this.extra_object;
        }
    }
}
