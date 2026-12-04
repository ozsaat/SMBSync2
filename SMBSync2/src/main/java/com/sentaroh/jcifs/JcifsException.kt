package com.sentaroh.jcifs

/**
 * Clean-room reimplementation of the former binary-only
 * JcifsException-1.0.9 (com.sentaroh.jcifs). Surface and semantics
 * identical to the decompiled reference.
 *
 * phase13: converted Java → Kotlin. Behaviour is pinned by
 * JcifsExceptionTest (serial-form + semantics + committed
 * pre-conversion fixture); the pins below are LOAD-BEARING:
 * - serialVersionUID and the private field names/types feed the Java
 *   serialisation wire format (old-writer→new-reader fixture proof);
 * - the Throwable-ctor must store a NEW wrapper Exception sharing the
 *   original's message and stackTrace — never the original object;
 * - NO data class: auto-generated equals would silently diverge;
 * - Kotlin requires overriding `message`/`cause` PROPERTIES (overriding
 *   the raw getMessage()/getCause() accessors does not compile); the
 *   property overrides emit the identical JVM accessors, so Java
 *   callers and the serial form see no delta.
 */
class JcifsException : Exception {
    private var mException: Throwable? = null
    private var mNtStatus = 0
    private var mMessage: String? = null

    constructor(e: Throwable, nt_status: Int, cause: Throwable?) {
        this.mException = Exception(e.message, cause)
        this.mException!!.stackTrace = e.stackTrace
        this.mNtStatus = nt_status
        this.mMessage = e.message
    }

    constructor(msg: String?) {
        this.mException = Exception(msg)
        this.mMessage = msg
        this.mNtStatus = -1
    }

    fun getNtStatus(): Int = this.mNtStatus

    override val message: String?
        get() = this.mMessage

    override val cause: Throwable?
        get() = this.mException!!.cause

    companion object {
        private const val serialVersionUID: Long = 5966004473207908418L
    }
}
