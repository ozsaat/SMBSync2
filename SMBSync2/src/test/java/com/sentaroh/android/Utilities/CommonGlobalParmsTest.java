package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for CommonGlobalParms (com.sentaroh.
 * android.Utilities — today inside the Utilities-1.0.19-noslf4j.aar
 * binary; phase17 ports it to source). Written RED-FIRST against a
 * classpath-shadowing mutant (scratch CommonGlobalParms with a
 * DEFAULT-flags copy of setLogDirName — the trailing-slash test failed
 * as designed; transcript in the phase17 commit message).
 *
 * Freezes the log-plumbing base class GlobalParameters extends: every
 * accessor, default, and the trailing-slash trimming quirk. The
 * subclass relationship (com.sentaroh.android.SMBSync2.GlobalParameters
 * extends CommonGlobalParms) means any shape drift breaks the app at
 * compile time — this oracle pins the BEHAVIOUR the shape can't.
 *
 * Defaults recovered from aar bytecode (javap field init): debug 0,
 * log_enabled TRUE, logcat_enabled TRUE, limit Integer.MIN_VALUE,
 * max files 10, intents RESET/DELETE/FLUSH/ROTATE/SEND/CLOSE.
 */
public class CommonGlobalParmsTest {

    @Test
    public void freshInstance_carriesTheUpstreamDefaults() {
        CommonGlobalParms p = new CommonGlobalParms();
        assertEquals(0, p.getDebugLevel());
        assertEquals("log defaults ON (aar field init = true)", true, p.isLogEnabled());
        assertEquals(true, p.isLogcatEnabled());
        assertEquals(Integer.MIN_VALUE, p.getLogLimitSize());
        assertEquals(10, p.getLogMaxFileCount());
        assertEquals("", p.getLogDirName());
        assertEquals("", p.getLogFileName());
        assertEquals("", p.getLogFileProviderAuth());
        assertEquals("", p.getApplicationTag());
    }

    @Test
    public void logIntentAccessors_returnTheFixedActionStrings() {
        CommonGlobalParms p = new CommonGlobalParms();
        assertEquals("RESET", p.getLogIntentReset());
        assertEquals("DELETE", p.getLogIntentDelete());
        assertEquals("SEND", p.getLogIntentSend());
        assertEquals("FLUSH", p.getLogIntentFlush());
        assertEquals("ROTATE", p.getLogIntentRotate());
        assertEquals("CLOSE", p.getLogIntentClose());
    }

    @Test
    public void setLogDirName_trimsExactlyOneTrailingSlash() {
        // upstream quirk: a single trailing slash is stripped, an inner
        // trailing double-slash keeps its last slash ("/x//" -> "/x/")
        CommonGlobalParms p = new CommonGlobalParms();
        p.setLogDirName("/storage/emulated/0/SMBSync2");
        assertEquals("/storage/emulated/0/SMBSync2", p.getLogDirName());
        p.setLogDirName("/storage/emulated/0/SMBSync2/");
        assertEquals("one trailing slash is trimmed", "/storage/emulated/0/SMBSync2",
                p.getLogDirName());
        p.setLogDirName("/x//");
        assertEquals("EXACTLY ONE trailing slash is trimmed (double keeps its last)",
                "/x/", p.getLogDirName());
        p.setLogDirName("");
        assertEquals("", p.getLogDirName());
    }

    @Test
    public void allSettersRoundTrip_plainValues() {
        CommonGlobalParms p = new CommonGlobalParms();
        p.setDebugLevel(3);
        assertEquals(3, p.getDebugLevel());
        p.setLogEnabled(false);
        assertEquals(false, p.isLogEnabled());
        p.setLogcatEnabled(false);
        assertEquals(false, p.isLogcatEnabled());
        p.setLogLimitSize(1024 * 1024);
        assertEquals(1024 * 1024, p.getLogLimitSize());
        p.setLogMaxFileCount(5);
        assertEquals(5, p.getLogMaxFileCount());
        p.setLogFileName("smbsync2.log");
        assertEquals("smbsync2.log", p.getLogFileName());
        p.setLogFileProviderAuth("com.sentaroh.android.SMBSync2.provider");
        assertEquals("com.sentaroh.android.SMBSync2.provider", p.getLogFileProviderAuth());
        p.setApplicationTag("SMBSync2");
        assertEquals("SMBSync2", p.getApplicationTag());
    }

    @Test
    public void globalParameters_subclassRelationshipPinsTheExtension() {
        // the app's GlobalParameters extends this class — the port must
        // keep it a non-final plain class. Reflection only: constructing
        // the subclass on the JVM is out of scope (its own field inits
        // touch Android classes); assignability is the shape pin.
        assertTrue("GlobalParameters must extend the ported CommonGlobalParms",
                CommonGlobalParms.class.isAssignableFrom(
                        com.sentaroh.android.SMBSync2.GlobalParameters.class));
    }
}
