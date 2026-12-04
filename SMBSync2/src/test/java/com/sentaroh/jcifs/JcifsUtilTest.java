package com.sentaroh.jcifs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * phase07 first-suite member: oracles for the clean-room facade's PURE
 * helpers. Expected values were recovered from the ORIGINAL
 * JcifsFile-1.0.9 binary's bytecode (javap; the format string and the
 * i>2 leading-zero guard are byte-for-byte upstream) and cross-derived
 * by the phase06 review agents — these pin the recovered semantics so
 * no future "cleanup" silently changes user-facing logon-error text or
 * IP-validation behaviour at its 3 production call sites.
 */
public class JcifsUtilTest {

    private static JcifsException denied() {
        return new JcifsException(new RuntimeException("Access is denied."), 0xC0000022, null);
    }

    @Test
    public void analyzeNtStatus_canonicalUrlSplitsHostSharePath() {
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5/share/sub/dir/file.txt", "user");
        assertEquals("Access is denied.\nUser=user, NT Status 0xc0000022\nshare=share, path=sub/dir/file.txt", r[0]);
        assertEquals("192.168.1.5", r[1]);
        assertEquals("share", r[2]);
        assertEquals("sub/dir/file.txt", r[3]);
    }

    @Test
    public void analyzeNtStatus_missingPrefixTolerated() {
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "192.168.1.5/share/file.txt", "user");
        assertEquals("192.168.1.5", r[1]);
        assertEquals("share", r[2]);
        assertEquals("file.txt", r[3]);
    }

    @Test
    public void analyzeNtStatus_hostWithoutShareLeavesShareAndPathEmpty() {
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5", "user");
        assertEquals("192.168.1.5", r[1]);
        assertEquals("", r[2]);
        assertEquals("", r[3]);
        assertTrue("message must render the empty fields verbatim",
                r[0].endsWith("\nshare=, path="));
    }

    @Test
    public void analyzeNtStatus_shareWithoutTrailingSlashYieldsEmptyShare() {
        // quirk pinned deliberately: the share assignment lives inside the
        // second indexOf('/') guard, so "smb://host/share" → share=""
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5/share", "user");
        assertEquals("192.168.1.5", r[1]);
        assertEquals("", r[2]);
        assertEquals("", r[3]);
    }

    @Test
    public void analyzeNtStatus_trailingSlashGivesShareButEmptyPath() {
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5/share/", "user");
        assertEquals("share", r[2]);
        assertEquals("", r[3]);
    }

    @Test
    public void analyzeNtStatus_portSuffixStaysGluedToHost() {
        // documented asymmetry: this method has no ':' handling (that lives
        // in isValidIpAddress); the host field carries the port
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5:445/share/file.txt", "user");
        assertEquals("192.168.1.5:445", r[1]);
        assertEquals("share", r[2]);
    }

    @Test
    public void analyzeNtStatus_replaceAllStripsEveryHostPrefixOccurrence() {
        // inherited upstream landmine: String.replace removes ALL "host/"
        // occurrences, so a path component equal to the host name is eaten
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://NAS/photos/NAS/file.jpg", "user");
        assertEquals("photos", r[2]);
        assertEquals("file.jpg", r[3]);
    }

    @Test
    public void analyzeNtStatus_negativeNtStatusRendersUnsignedLowercaseHex() {
        // %h of -1 is 0xffffffff; guards against a format-string regression
        JcifsException e = new JcifsException("Null SMB file specified.");
        String[] r = JcifsUtil.analyzeNtStatusCode(e,
                "smb://192.168.1.5/share/", "user");
        assertTrue(r[0].contains("NT Status 0xffffffff"));
    }

    @Test
    public void isValidIpAddress_tableOfRecoveredBehaviours() {
        assertTrue("canonical", JcifsUtil.isValidIpAddress("192.168.1.5"));
        assertTrue("port suffix stripped", JcifsUtil.isValidIpAddress("192.168.1.5:445"));
        assertTrue("trailing colon tolerated", JcifsUtil.isValidIpAddress("192.168.1.5:"));
        assertFalse("last-octet leading zero rejected", JcifsUtil.isValidIpAddress("192.168.1.05"));
        assertTrue("mid-octet leading zero ACCEPTED (guard is last-octet only)",
                JcifsUtil.isValidIpAddress("192.168.01.5"));
        assertFalse("0.0.0.0 rejected via last-octet startsWith(\"0\")",
                JcifsUtil.isValidIpAddress("0.0.0.0"));
        assertTrue("mid zeros fine", JcifsUtil.isValidIpAddress("10.0.0.1"));
        assertFalse("above 255", JcifsUtil.isValidIpAddress("192.168.1.256"));
        assertFalse("NaN octet", JcifsUtil.isValidIpAddress("192.168.abc.5"));
        assertFalse("empty octet", JcifsUtil.isValidIpAddress("192.168..5"));
        assertFalse("three octets", JcifsUtil.isValidIpAddress("192.168.1"));
        assertFalse("five octets", JcifsUtil.isValidIpAddress("1.2.3.4.5"));
        assertFalse("negative octet", JcifsUtil.isValidIpAddress("192.168.1.-5"));
        assertFalse("ipv6 unsupported", JcifsUtil.isValidIpAddress("fe80::1"));
        // parseInt's unary-plus grammar: upstream quirk, pinned as-is —
        // the UI feeds this validator user-entered host fields
        assertTrue("'+5' parses (Java parseInt grammar quirk)",
                JcifsUtil.isValidIpAddress("192.168.1.+5"));
        // phase15-review pin: the split MUST stay java.util.regex.Pattern
        // based (Java regex split discards trailing empties, limit 0 —
        // "1.2.3.4." yields 4 parts and validates; Kotlin's split keeps
        // the trailing empty → 5 parts → INVALID). Discriminates the
        // two implementations; guards the recovered behaviour at its 2
        // production call sites (SyncTaskUtil host validation).
        assertTrue("trailing empty octet discarded by Java regex split",
                JcifsUtil.isValidIpAddress("192.168.1.5."));
    }

    @Test
    public void analyzeNtStatus_nullUserNameRendersUserNull() {
        // phase15-review pin: guest-auth profiles carry a null user name
        // (SyncTaskUtil stores empty username as null; ReadSmbFilelist
        // assigns mRemoteUserNameForLog=null in that case and passes it
        // here from inside catch handlers). The old Java surface
        // rendered "User=null" by concat; a non-null Kotlin param would
        // mint an Intrinsics NPE check that crashes the caller inside
        // its catch block instead of rendering the logon error.
        String[] r = JcifsUtil.analyzeNtStatusCode(denied(),
                "smb://192.168.1.5/share/file.txt", null);
        assertTrue("null username must render 'User=null', not throw",
                r[0].contains("User=null"));
        assertEquals("192.168.1.5", r[1]);
        assertEquals("share", r[2]);
        assertEquals("file.txt", r[3]);
    }
}
