package com.sentaroh.jcifs;

import java.util.Properties;

import jcifs.CIFSContext;
import jcifs.CIFSException;
import jcifs.config.PropertyConfiguration;
import jcifs.context.BaseContext;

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
 */
public class JcifsAuth {
    public static final int JCIFS_FILE_SMB1 = 1;
    public static final int JCIFS_FILE_SMB201 = 2;
    public static final int JCIFS_FILE_SMB211 = 3;
    public static final int JCIFS_FILE_SMB212 = 4;
    public static final int JCIFS_FILE_SMB214 = 5;

    private CIFSContext mSmbContext = null;
    private int mSmbLevel = 1;
    private String mDomain = null;
    private String mUserName = null;
    private String mUserPass = null;

    public JcifsAuth(int smb_level, String domain, String user, String pass) {
        this.mSmbLevel = smb_level;
        this.mDomain = domain;
        this.mUserName = user;
        this.mUserPass = pass;
        this.mSmbContext = createContext(new Properties(), null, null);
    }

    public JcifsAuth(int smb_level, String domain, String user, String pass, boolean ipc_signing_enforced) {
        this.mSmbLevel = smb_level;
        this.mDomain = domain;
        this.mUserName = user;
        this.mUserPass = pass;
        this.mSmbContext = createContext(new Properties(), ipc_signing_enforced ? Boolean.TRUE : Boolean.FALSE, null);
    }

    public JcifsAuth(int smb_level, String domain, String user, String pass, boolean ipc_signing_enforced, boolean use_smb2_nego) {
        this.mSmbLevel = smb_level;
        this.mDomain = domain;
        this.mUserName = user;
        this.mUserPass = pass;
        this.mSmbContext = createContext(new Properties(), ipc_signing_enforced ? Boolean.TRUE : Boolean.FALSE,
                use_smb2_nego ? Boolean.TRUE : Boolean.FALSE);
    }

    public JcifsAuth(int smb_level, String domain, String user, String pass, boolean ipc_signing_enforced, boolean use_smb2_nego, Properties prop) {
        this.mSmbLevel = smb_level;
        this.mDomain = domain;
        this.mUserName = user;
        this.mUserPass = pass;
        Properties prop_new = new Properties(prop);
        this.mSmbContext = createContext(prop_new, ipc_signing_enforced ? Boolean.TRUE : Boolean.FALSE,
                use_smb2_nego ? Boolean.TRUE : Boolean.FALSE);
    }

    public JcifsAuth(int smb_level, String domain, String user, String pass, boolean ipc_signing_enforced, String min_version, String max_version) {
        this.mSmbLevel = smb_level;
        this.mDomain = domain;
        this.mUserName = user;
        this.mUserPass = pass;
        this.mSmbContext = createContext(new Properties(), ipc_signing_enforced ? Boolean.TRUE : Boolean.FALSE, null, min_version, max_version);
    }

    private CIFSContext createContext(Properties prop, Boolean ipc_signing_enforced, Boolean use_smb2_nego) {
        return createContext(prop, ipc_signing_enforced, use_smb2_nego, null, null);
    }

    private CIFSContext createContext(Properties prop, Boolean ipc_signing_enforced, Boolean use_smb2_nego, String min_override, String max_override) {
        try {
            if (ipc_signing_enforced != null) {
                prop.setProperty("jcifs.smb.client.ipcSigningEnforced", ipc_signing_enforced.booleanValue() ? "true" : "false");
            }
            if (use_smb2_nego != null) {
                prop.setProperty("jcifs.smb.client.useSMB2Negotiation", use_smb2_nego.booleanValue() ? "true" : "false");
            }
            String min = min_override, max = max_override;
            if (min == null || max == null) {
                switch (this.mSmbLevel) {
                    case JCIFS_FILE_SMB1:
                        min = "SMB1";
                        max = "SMB1";
                        break;
                    case JCIFS_FILE_SMB201:
                    case JCIFS_FILE_SMB211:
                        min = "SMB210";
                        max = "SMB210";
                        break;
                    case JCIFS_FILE_SMB212:
                        min = "SMB202";
                        max = "SMB300";
                        break;
                    case JCIFS_FILE_SMB214:
                    default:
                        min = "SMB202";
                        max = "SMB311";
                        break;
                }
            }
            prop.setProperty("jcifs.smb.client.minVersion", min);
            prop.setProperty("jcifs.smb.client.maxVersion", max);
            BaseContext bc = new BaseContext(new PropertyConfiguration(prop));
            jcifs.smb.NtlmPasswordAuthentication creds =
                    new jcifs.smb.NtlmPasswordAuthentication(bc, this.mDomain, this.mUserName, this.mUserPass);
            return bc.withCredentials(creds);
        } catch (CIFSException e) {
            e.printStackTrace();
            return null;
        }
    }

    public int getSmbLevel() {
        return this.mSmbLevel;
    }

    public boolean isSmb1() {
        return this.mSmbLevel == JCIFS_FILE_SMB1;
    }

    public boolean isSmb201() {
        return this.mSmbLevel == JCIFS_FILE_SMB201;
    }

    public boolean isSmb211() {
        return this.mSmbLevel == JCIFS_FILE_SMB211;
    }

    public boolean isSmb212() {
        return this.mSmbLevel == JCIFS_FILE_SMB212;
    }

    public boolean isSmb214() {
        return this.mSmbLevel == JCIFS_FILE_SMB214;
    }

    public CIFSContext getSmb214Auth() {
        return this.mSmbContext;
    }

    public String getDomain() {
        return this.mDomain;
    }

    public String getUserName() {
        return this.mUserName;
    }

    public String getUserPass() {
        return this.mUserPass;
    }
}
