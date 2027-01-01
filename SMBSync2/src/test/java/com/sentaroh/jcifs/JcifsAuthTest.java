package com.sentaroh.jcifs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import jcifs.DialectVersion;
import jcifs.CIFSContext;
import com.sentaroh.smbsync2.sync.LocalSmb;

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

    @Test
    public void systemSettingsDoNotImplicitlyPopulateAuthBags() throws Exception {
        java.util.Properties settings = new java.util.Properties();
        settings.setProperty("jcifs.smb.client.responseTimeout", "9134");
        settings.setProperty("jcifs.smb.lmCompatibility", "1");
        settings.setProperty("jcifs.smb.client.disablePlainTextPasswords", "false");
        // As in GlobalParameters, set process properties, then restore after this test.
        java.util.Properties original = System.getProperties();
        java.util.Properties changed = new java.util.Properties(original);
        changed.putAll(settings);
        try {
            System.setProperties(changed);
            for (jcifs.Configuration config : new jcifs.Configuration[]{
                    new JcifsAuth(1, null, null, null).getSmb214Auth().getConfig(),
                    LocalSmb.auth(1, null, null, null, true, false, null).getSmb214Auth().getConfig(),
                    LocalSmb.auth(5, null, null, null, true, false, null).getSmb214Auth().getConfig(),
                    LocalSmb.scanConfig("SMB300", "SMB311")}) {
                assertEquals(30000, config.getResponseTimeout());
                assertEquals(3, config.getLanManCompatibility());
                assertTrue(config.isDisablePlainTextPasswords());
                assertTrue(config.isIpcSigningEnforced());
                assertEquals(false, config.isUseSMB2OnlyNegotiation());
            }
        } finally {
            System.setProperties(original);
        }
    }

    @Test
    public void guardedContextsPreserveEffectiveDialectSigningNegotiationAndTimeout() {
        for (int level = 1; level <= 5; level++) {
            for (boolean signing : new boolean[]{false, true}) {
                for (boolean negotiate : new boolean[]{false, true}) {
                    for (String timeout : new String[]{null, "13456"}) {
                        jcifs.Configuration c = LocalSmb.auth(level, null, null, null, signing, negotiate, timeout)
                                .getSmb214Auth().getConfig();
                        jcifs.Configuration old = new JcifsAuth(level, null, null, null).getSmb214Auth().getConfig();
                        assertEquals(old.getMinimumVersion(), c.getMinimumVersion());
                        assertEquals(old.getMaximumVersion(), c.getMaximumVersion());
                        assertEquals(level == 1, c.getMinimumVersion() == DialectVersion.SMB1);
                        assertEquals(level == 1 || signing, c.isIpcSigningEnforced());
                        assertEquals(level != 1 && negotiate, c.isUseSMB2OnlyNegotiation());
                        assertEquals(level == 1 || timeout == null ? 30000 : 13456, c.getResponseTimeout());
                        assertEquals(old.getConnTimeout(), c.getConnTimeout());
                        assertEquals(old.getSoTimeout(), c.getSoTimeout());
                        assertTrue(c.isDfsDisabled());
                        assertEquals(java.util.Collections.singletonList(jcifs.ResolverType.RESOLVER_DNS), c.getResolveOrder());
                    }
                }
            }
        }
    }

    @Test
    public void discoveryKeepsThreeSeparateDialectRanges() throws Exception {
        for (String[] range : new String[][]{{"SMB1", "SMB1"}, {"SMB202", "SMB210"}, {"SMB300", "SMB311"}}) {
            jcifs.Configuration c = LocalSmb.scanConfig(range[0], range[1]);
            assertEquals(DialectVersion.valueOf(range[0]), c.getMinimumVersion());
            assertEquals(DialectVersion.valueOf(range[1]), c.getMaximumVersion());
            assertTrue(c.isIpcSigningEnforced());
            assertEquals(false, c.isUseSMB2OnlyNegotiation());
            assertEquals(30000, c.getResponseTimeout());
            assertTrue(c.isDfsDisabled());
        }
    }
}
