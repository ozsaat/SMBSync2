package com.sentaroh.jcifs

import jcifs.smb.SmbException
import jcifs.smb.SmbFile
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.MalformedURLException

/**
 * Clean-room reimplementation of the former binary-only JcifsFile-1.0.9
 * wrapper (com.sentaroh.jcifs), ported in phase06 to the single
 * org.codelibs:jcifs 2.1.39 backend. Public surface identical to the
 * former binary (verified by javap diff); per-level dispatch collapses to
 * one SmbFile handle. Close() keeps the historical asymmetry: the SMB1
 * backend of the old binary had no close(), and the wrapper made close()
 * a no-op for level 1 — preserved (codelibs SmbFile.close() is idempotent
 * and safe for all levels, but level-1 parity is kept to minimise
 * behavioural delta).
 *
 * phase15: converted Java → Kotlin. Pins (JcifsFileTest — the phase14
 * behaviour-freeze oracle, red-first) that constrain this conversion:
 * - the private field NAMES are load-bearing: the oracle injects a
 *   recording SmbFile (and a null) into `mSmbFile` via getDeclaredField —
 *   renaming to Kotlin-idiomatic `smbFile` breaks reflection;
 * - every `throws JcifsException` / `throws MalformedURLException` in
 *   the Java surface needs an explicit @Throws: Kotlin emits no checked
 *   throws clauses by default, and the Java catch sites
 *   (catch (JcifsException e) etc.) would fail to compile;
 * - getShare() returns NULL at server granularity (oracle-pinned) —
 *   returns of platform values stay nullable, no Kotlin null-check
 *   intrinsics on the way out;
 * - close() keeps the SMB1 early-return BEFORE touching the backing
 *   file (the oracle counts backing close() calls; a reorder is a wire
 *   behaviour change);
 * - the renameTo null-guard throws the unwrapped sentinel
 *   "Null SMB file specified." (message + ntStatus -1 pinned); it lives
 *   INSIDE the try — JcifsException is not an SmbException and passes
 *   the catch untouched, exactly as in the Java original;
 * - catch ORDER (SmbException before IOException) is preserved:
 *   SmbException extends CIFSException extends IOException, first match
 *   wins in both languages;
 * - NO data class: identity semantics (getAuth asserted with assertSame)
 *   and no equals/hashCode minting.
 */
class JcifsFile {
    private var mSmbLevel = 1
    private var mAuth: JcifsAuth? = null
    private var mSmbFile: SmbFile? = null

    // codelibs SmbFile(String, CIFSContext) declares only
    // MalformedURLException (errors surface at first use, not in the
    // constructor — unlike the jcifsng forks, which declared
    // SmbException here). The null-auth guard must precede EVERY use
    // of auth — and must NOT wrap ctor URL failures into
    // JcifsException (oracle-pinned exception type).
    @Throws(MalformedURLException::class, JcifsException::class)
    constructor(url: String, auth: JcifsAuth?) {
        if (auth == null) {
            throw JcifsException("JcifsAuth is null.")
        }
        this.mSmbLevel = auth.getSmbLevel()
        this.mAuth = auth
        this.mSmbFile = SmbFile(url, auth.getSmb214Auth())
    }

    private constructor(smbFile: SmbFile?, auth: JcifsAuth?) {
        // null auth NPEs at getSmbLevel exactly as the Java original did
        // (listFiles() passes this.mAuth through unchecked)
        this.mSmbLevel = auth!!.getSmbLevel()
        this.mAuth = auth
        this.mSmbFile = smbFile
    }

    fun isSmb1File(): Boolean = this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB1

    fun isSmb201File(): Boolean = this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB201

    fun isSmb211File(): Boolean = this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB211

    fun isSmb212File(): Boolean = this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB212

    fun isSmb214File(): Boolean = this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB214

    fun getSmb214File(): SmbFile? = this.mSmbFile

    @Throws(JcifsException::class)
    fun exists(): Boolean =
        try {
            this.mSmbFile!!.exists()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun delete() {
        try {
            this.mSmbFile!!.delete()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun mkdir() {
        try {
            this.mSmbFile!!.mkdir()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun mkdirs() {
        try {
            this.mSmbFile!!.mkdirs()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun getAttributes(): Int =
        try {
            this.mSmbFile!!.getAttributes()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun getInputStream(): InputStream? =
        try {
            this.mSmbFile!!.getInputStream()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        } catch (e: IOException) {
            throw JcifsException(e, -1, e.cause)
        }

    @Throws(JcifsException::class)
    fun getOutputStream(): OutputStream? =
        try {
            this.mSmbFile!!.getOutputStream()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        } catch (e: IOException) {
            throw JcifsException(e, -1, e.cause)
        }

    @Throws(JcifsException::class)
    fun close() {
        if (this.mSmbLevel == JcifsAuth.JCIFS_FILE_SMB1) {
            return // historical: the SMB1 backend had no close(); no-op kept
        }
        // codelibs SmbFile.close() declares no checked exception (internal
        // failure handling); the old wrapper swallowed close failures.
        this.mSmbFile!!.close()
    }

    @Throws(JcifsException::class)
    fun connect() {
        try {
            this.mSmbFile!!.connect()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        } catch (e: IOException) {
            throw JcifsException(e, -1, e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun createNew() {
        try {
            this.mSmbFile!!.createNewFile()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    fun getName(): String? = this.mSmbFile!!.getName()

    fun getPath(): String? = this.mSmbFile!!.getPath()

    fun getCanonicalPath(): String? = this.mSmbFile!!.getCanonicalPath()

    fun getShare(): String? = this.mSmbFile!!.getShare()

    @Throws(JcifsException::class)
    fun getType(): Int =
        try {
            this.mSmbFile!!.getType()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    fun getUncPath(): String? = this.mSmbFile!!.getUncPath()

    fun getParent(): String? = this.mSmbFile!!.getParent()

    @Throws(JcifsException::class)
    fun canRead(): Boolean =
        try {
            this.mSmbFile!!.canRead()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun canWrite(): Boolean =
        try {
            this.mSmbFile!!.canWrite()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun isDirectory(): Boolean =
        try {
            this.mSmbFile!!.isDirectory()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun isFile(): Boolean =
        try {
            this.mSmbFile!!.isFile()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun isHidden(): Boolean =
        try {
            this.mSmbFile!!.isHidden()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun length(): Long =
        try {
            this.mSmbFile!!.length()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun list(): Array<String>? =
        try {
            this.mSmbFile!!.list()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }

    @Throws(JcifsException::class)
    fun listFiles(): Array<JcifsFile>? {
        return try {
            val files = this.mSmbFile!!.listFiles() ?: return null
            Array(files.size) { i -> JcifsFile(files[i], this.mAuth) }
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun renameTo(d: JcifsFile?) {
        try {
            if (d == null || d.getSmb214File() == null) {
                throw JcifsException("Null SMB file specified.")
            }
            this.mSmbFile!!.renameTo(d.getSmb214File())
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    fun getAuth(): JcifsAuth? = this.mAuth

    @Throws(JcifsException::class)
    fun setLastModified(lm: Long) {
        try {
            this.mSmbFile!!.setLastModified(lm)
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
    }

    @Throws(JcifsException::class)
    fun getLastModified(): Long =
        try {
            this.mSmbFile!!.lastModified()
        } catch (e: SmbException) {
            throw JcifsException(e, e.getNtStatus(), e.cause)
        }
}
