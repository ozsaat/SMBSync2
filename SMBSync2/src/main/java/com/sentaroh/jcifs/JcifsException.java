package com.sentaroh.jcifs;

/**
 * Clean-room reimplementation of the former binary-only
 * JcifsException-1.0.9 (com.sentaroh.jcifs). Surface and semantics
 * identical to the decompiled reference.
 */
public class JcifsException
        extends Exception {
    private static final long serialVersionUID = 5966004473207908418L;
    private Throwable mException = null;
    private int mNtStatus = 0;
    private String mMessage = null;

    public JcifsException(Throwable e, int nt_status, Throwable cause) {
        this.mException = new Exception(e.getMessage(), cause);
        this.mException.setStackTrace(e.getStackTrace());
        this.mNtStatus = nt_status;
        this.mMessage = e.getMessage();
    }

    public JcifsException(String msg) {
        this.mException = new Exception(msg);
        this.mMessage = msg;
        this.mNtStatus = -1;
    }

    public int getNtStatus() {
        return this.mNtStatus;
    }

    @Override
    public Throwable getCause() {
        return this.mException.getCause();
    }

    @Override
    public String getMessage() {
        return this.mMessage;
    }
}
