package com.sentaroh.jcifs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import jcifs.DialectVersion;
import jcifs.CIFSContext;

/**
 * phase07: dialect-pinning oracles for the clean-room JcifsAuth — the
 * per-level min/max pins were recovered BYTE-FOR-BYTE from the old
 * JcifsFile-1.0.9 binary (its constructors set jcifs.smb.client.min/max
 * Version per level before building each fork's context) and are the
 * load-bearing wire-behaviour evidence of the phase06 consolidation.
 * Runs JVM-only: needs jcifs + bcprov on the test classpath (supplied by
 * the module's files() deps), zero Android.
 */
public class JcifsAuthTest {

    private static void assertDialect(int level, DialectVersion min, DialectVersion max) {
        JcifsAuth auth = new JcifsAuth(level, null, "user", "pass");
        CIFSContext ctx = auth.getSmb214Auth();
        assertNotNull("context must build (level " + level + ")", ctx);
        assertEquals(min, ctx.getConfig().getMinimumVersion());
        assertEquals(max, ctx.getConfig().getMaximumVersion());
        assertEquals(level, auth.getSmbLevel());
    }

    @Test
    public void levelPins_matchOldBinaryExactly() {
        assertDialect(JcifsAuth.JCIFS_FILE_SMB1, DialectVersion.SMB1, DialectVersion.SMB1);
        assertDialect(JcifsAuth.JCIFS_FILE_SMB201, DialectVersion.SMB210, DialectVersion.SMB210);
        assertDialect(JcifsAuth.JCIFS_FILE_SMB211, DialectVersion.SMB210, DialectVersion.SMB210);
        assertDialect(JcifsAuth.JCIFS_FILE_SMB212, DialectVersion.SMB202, DialectVersion.SMB300);
        assertDialect(JcifsAuth.JCIFS_FILE_SMB214, DialectVersion.SMB202, DialectVersion.SMB311);
    }

    @Test
    public void predicateFamily_exactlyOneTruePerLevel() {
        for (int level = 1; level <= 5; level++) {
            JcifsAuth a = new JcifsAuth(level, null, "u", "p");
            int trues = (a.isSmb1() ? 1 : 0) + (a.isSmb201() ? 1 : 0)
                    + (a.isSmb211() ? 1 : 0) + (a.isSmb212() ? 1 : 0)
                    + (a.isSmb214() ? 1 : 0);
            assertEquals("level " + level, 1, trues);
        }
    }

    @Test
    public void getters_returnConstructorValues() {
        JcifsAuth a = new JcifsAuth(2, "DOM", "alice", "secret");
        assertEquals("DOM", a.getDomain());
        assertEquals("alice", a.getUserName());
        assertEquals("secret", a.getUserPass());
        assertTrue(!a.isSmb1());
    }

    @Test
    public void responseTimeoutProperty_flowsIntoContextConfig() {
        java.util.Properties p = new java.util.Properties();
        p.setProperty("jcifs.smb.client.responseTimeout", "12345");
        JcifsAuth a = new JcifsAuth(5, null, "u", "pw", true, true, p);
        assertEquals(12345, a.getSmb214Auth().getConfig().getResponseTimeout());
    }

    @Test
    public void ctor_nullPropertiesBagBuildsContextAsJavaDid() {
        // phase15-review pin: the old Java surface TOLERATED a null prop
        // here (new Properties(null) is a defaults-less bag; the context
        // built normally — no in-body NPE anywhere on that path). A
        // non-null Kotlin param mints an Intrinsics boundary NPE the
        // Java surface never had, contradicting the written nullability
        // triage (non-null is reserved for params where Java NPE'd in
        // the body). Same strict-parity standard the resolver trio was
        // nullable-ized under.
        JcifsAuth a = new JcifsAuth(5, null, "u", "pw", true, true, null);
        assertNotNull("null prop bag must build the context, not throw",
                a.getSmb214Auth());
        assertEquals(DialectVersion.SMB202, a.getSmb214Auth().getConfig().getMinimumVersion());
    }

    @Test
    public void fileName_ctorRejectsNullAuth() throws java.net.MalformedURLException {
        try {
            new JcifsFile("smb://host/share/", null);
            throw new AssertionError("ctor must reject null auth");
        } catch (JcifsException e) {
            assertEquals("JcifsAuth is null.", e.getMessage());
            assertNull(e.getCause());
        }
    }
}
