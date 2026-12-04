package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for RemoteAuthInfo — written and observed
 * RED-FIRST (against a deliberately mutated copy) BEFORE any phase15/16
 * conversion touches it. The class is a plain public-field DTO consumed by
 * ReadSmbFilelist and SyncTaskUtil.testSmbAuth call sites by DIRECT FIELD
 * ACCESS (no getters); a data-class conversion with default-parameter
 * tweaks or field renames breaks every caller silently.
 *
 * Pin: the six field defaults exactly as shipped (smb_smb_protocol "1" is
 * load-bearing: it is compared with equals() AND parsed by Integer.parseInt
 * downstream — the constructorless default must stay the string "1").
 */
public class RemoteAuthInfoTest {

    @Test
    public void defaults_areUpstreamValues() {
        RemoteAuthInfo rai = new RemoteAuthInfo();
        assertEquals("smb_smb_protocol default must stay the STRING \"1\" "
                + "(Integer.parseInt + equals() both consume it)",
                "1", rai.smb_smb_protocol);
        assertFalse(rai.smb_ipc_signing_enforced);
        assertFalse(rai.smb_use_smb2_negotiation);
        assertNull(rai.smb_domain_name);
        assertNull(rai.smb_user_name);
        assertNull(rai.smb_user_password);
    }

    @Test
    public void fieldsAreDirectlyAssignable_noGetterIndirection() {
        // the consumption pattern is direct public-field assignment
        RemoteAuthInfo rai = new RemoteAuthInfo();
        rai.smb_smb_protocol = "5";
        rai.smb_ipc_signing_enforced = true;
        rai.smb_use_smb2_negotiation = true;
        rai.smb_domain_name = "DOM";
        rai.smb_user_name = "user";
        rai.smb_user_password = "pw";
        assertEquals("5", rai.smb_smb_protocol);
        assertEquals("DOM", rai.smb_domain_name);
    }
}
