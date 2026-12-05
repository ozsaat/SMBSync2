package com.sentaroh.jcifs

import jcifs.CIFSContext
import jcifs.CIFSException
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import jcifs.smb.NtlmPasswordAuthentication
import java.util.Properties

/**
 * Clean-room reimplementation of the former binary-only JcifsAuth-1.0.9
 * wrapper (com.sentaroh.jcifs), ported in phase06 to a SINGLE SMB
 * backend: org.codelibs:jcifs 2.1.39 (the maintained continuation of the
 * jcifs-ng lineage, SMB1-SMB311 dialects via one CIFSContext).
 *
 * Public surface is deliberately IDENTICAL to the former binary: same
 * constructors, same SMB level constants, same getter names, so app code
 * (SyncThread/SyncTaskUtil/ReadSmbFilelist/...) is unchanged.
 *
 * Semantics preserved from the decompiled reference (see the phase06
 * commit message for the mapping evidence):
 *  - level 1 (SMB1):     min=SMB1,    max=SMB1
 *  - level 2 (SMB201):   min=SMB210,  max=SMB210   (historical quirk: the
 *    binary labelled this fork "2.01" but pinned dialect 2.10; preserved)
 *  - level 3 (SMB211):   min=SMB210,  max=SMB210
 *  - level 4 (SMB212):   min=SMB202,  max=SMB300
 *  - level 5 (SMB214):   min=SMB202,  max=SMB311
 *  - ipcSigningEnforced / useSMB2Negotiation honoured on every level
 *  - an optional Properties bag (responseTimeout etc.) is merged into
 *    the context configuration; System-level jcifs.* properties keep
 *    flowing through PropertyConfiguration(System.getProperties()) in
 *    JcifsUtil just as before.
 *
 * phase15: converted Java → Kotlin. Five DISTINCT constructors survive
 * as five secondary constructors (arity patterns differ mid-list, so no
 * default-parameter folding — @JvmOverloads would mint a different
 * overload set); the (String,String) ctor overloads are NOT bridges to
 * the Boolean ones: they reach createContext directly with the override
 * pair. Dialect pins are load-bearing: JcifsAuthTest asserts the
 * per-level min/max against DialectVersion enums byte-recovered from the
 * old binary — the `else` arm below doubles as the historical `default:`
 * (level 214 and any unknown level both pin SMB202/SMB311).
 */
class JcifsAuth {
    private var mSmbContext: CIFSContext? = null
    private var mSmbLevel = 1
    private var mDomain: String? = null
    private var mUserName: String? = null
    private var mUserPass: String? = null

    constructor(smb_level: Int, domain: String?, user: String?, pass: String?) {
        this.mSmbLevel = smb_level
        this.mDomain = domain
        this.mUserName = user
        this.mUserPass = pass
        this.mSmbContext = createContext(Properties(), null, null)
    }

    constructor(smb_level: Int, domain: String?, user: String?, pass: String?, ipc_signing_enforced: Boolean) {
        this.mSmbLevel = smb_level
        this.mDomain = domain
        this.mUserName = user
        this.mUserPass = pass
        this.mSmbContext = createContext(Properties(), ipc_signing_enforced, null)
    }

    constructor(smb_level: Int, domain: String?, user: String?, pass: String?, ipc_signing_enforced: Boolean, use_smb2_nego: Boolean) {
        this.mSmbLevel = smb_level
        this.mDomain = domain
        this.mUserName = user
        this.mUserPass = pass
        this.mSmbContext = createContext(Properties(), ipc_signing_enforced, use_smb2_nego)
    }

    // prop stays Properties? (nullable): the old Java surface TOLERATED
    // null here — new Properties(null) is a defaults-less bag and the
    // context built normally (phase15-review strict parity, same
    // standard as the JcifsUtil resolver trio; red-first pin:
    // ctor_nullPropertiesBagBuildsContextAsJavaDid).
    constructor(
        smb_level: Int,
        domain: String?,
        user: String?,
        pass: String?,
        ipc_signing_enforced: Boolean,
        use_smb2_nego: Boolean,
        prop: Properties?,
    ) {
        this.mSmbLevel = smb_level
        this.mDomain = domain
        this.mUserName = user
        this.mUserPass = pass
        val propNew = Properties(prop)
        this.mSmbContext = createContext(propNew, ipc_signing_enforced, use_smb2_nego)
    }

    // min/max_version stay String? (nullable): the old Java surface
    // accepted null and fell back to the level-based dialect pins —
    // a non-null Kotlin param would insert an Intrinsics NPE check
    // that turns a legitimate null into a crash for Java callers.
    constructor(
        smb_level: Int,
        domain: String?,
        user: String?,
        pass: String?,
        ipc_signing_enforced: Boolean,
        min_version: String?,
        max_version: String?,
    ) {
        this.mSmbLevel = smb_level
        this.mDomain = domain
        this.mUserName = user
        this.mUserPass = pass
        this.mSmbContext = createContext(Properties(), ipc_signing_enforced, null, min_version, max_version)
    }

    private fun createContext(
        prop: Properties,
        ipc_signing_enforced: Boolean?,
        use_smb2_nego: Boolean?,
    ): CIFSContext? = createContext(prop, ipc_signing_enforced, use_smb2_nego, null, null)

    private fun createContext(
        prop: Properties,
        ipc_signing_enforced: Boolean?,
        use_smb2_nego: Boolean?,
        min_override: String?,
        max_override: String?,
    ): CIFSContext? =
        try {
            if (ipc_signing_enforced != null) {
                prop.setProperty("jcifs.smb.client.ipcSigningEnforced", if (ipc_signing_enforced) "true" else "false")
            }
            if (use_smb2_nego != null) {
                prop.setProperty("jcifs.smb.client.useSMB2Negotiation", if (use_smb2_nego) "true" else "false")
            }
            var min = min_override
            var max = max_override
            if (min == null || max == null) {
                when (this.mSmbLevel) {
                    JCIFS_FILE_SMB1 -> {
                        min = "SMB1"
                        max = "SMB1"
                    }

                    JCIFS_FILE_SMB201, JCIFS_FILE_SMB211 -> {
                        min = "SMB210"
                        max = "SMB210"
                    }

                    JCIFS_FILE_SMB212 -> {
                        min = "SMB202"
                        max = "SMB300"
                    }

                    else -> {
                        min = "SMB202"
                        max = "SMB311"
                    }
                }
            }
            prop.setProperty("jcifs.smb.client.minVersion", min)
            prop.setProperty("jcifs.smb.client.maxVersion", max)
            val bc = BaseContext(PropertyConfiguration(prop))
            val creds = NtlmPasswordAuthentication(bc, this.mDomain, this.mUserName, this.mUserPass)
            bc.withCredentials(creds)
        } catch (e: CIFSException) {
            e.printStackTrace()
            null
        }

    fun getSmbLevel(): Int = this.mSmbLevel

    fun isSmb1(): Boolean = this.mSmbLevel == JCIFS_FILE_SMB1

    fun isSmb201(): Boolean = this.mSmbLevel == JCIFS_FILE_SMB201

    fun isSmb211(): Boolean = this.mSmbLevel == JCIFS_FILE_SMB211

    fun isSmb212(): Boolean = this.mSmbLevel == JCIFS_FILE_SMB212

    fun isSmb214(): Boolean = this.mSmbLevel == JCIFS_FILE_SMB214

    fun getSmb214Auth(): CIFSContext? = this.mSmbContext

    fun getDomain(): String? = this.mDomain

    fun getUserName(): String? = this.mUserName

    fun getUserPass(): String? = this.mUserPass

    companion object {
        const val JCIFS_FILE_SMB1 = 1
        const val JCIFS_FILE_SMB201 = 2
        const val JCIFS_FILE_SMB211 = 3
        const val JCIFS_FILE_SMB212 = 4
        const val JCIFS_FILE_SMB214 = 5
    }
}
