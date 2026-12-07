package com.sentaroh.android.Utilities.LogUtil;

import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;

/**
 * phase21 Bundle-key literal table, pinned as PAIRED write/read
 * literals in the PORTED SOURCE TEXT (phase20
 * DialogClusterConstantsTest precedent, mechanically delivered).
 * Rationale: the keys are inline ldc-equivalent string literals in the
 * class body — invisible to reflection and to the stubbed
 * android.os.Bundle (getArguments()/getString throw "not mocked" on
 * the JVM, so a newInstance round-trip oracle is impossible without
 * Robolectric). A put/get literal MISMATCH (a future edit forking the
 * write/read pair) is exactly the silent drift this oracle catches:
 * the literal must appear at least once in a putX and once in a getX
 * call inside the SAME file. Source-location: Gradle runs unit tests
 * with the MODULE dir as working dir.
 */
public class CommonLogFileListDialogFragmentBundleKeysTest {

    @Test
    public void bundleKeyLiterals_roundTripInSameFile() throws Exception {
        String dir = "src/main/java/com/sentaroh/android/Utilities/LogUtil";
        // key -> must carry BOTH a putLiteral and getLiteral
        // keys that are READ-BACK (paired put/get in the same file):
        String[] roundTrip = { "retainInstance", "showSaveButton", "title",
                "msgtext", "enableMsg", "subject" };
        // keys that are put-ONLY in this class (never read here;
        // upstream shipped theme_id dead-on-arrival and the 19917
        // workaround is consumed by the framework's Bundle-not-empty
        // semantics) — frozen verbatim, single-sided pins:
        String[] putOnly = { "theme_id", "WORKAROUND_FOR_BUG_19917_KEY" };
        String src = new String(Files.readAllBytes(
                Paths.get(dir, "CommonLogFileListDialogFragment.java")),
                "UTF-8");
        for (String k : roundTrip) {
            String key = "\"" + k + "\"";
            assertTrue("put*(" + key + ") literal missing",
                    src.matches("(?s).*put[A-Za-z]+\\("
                            + "\\Q" + key + "\\E" + ".*"));
            assertTrue("get*(" + key + ") literal missing",
                    src.matches("(?s).*get[A-Za-z]+\\("
                            + "\\Q" + key + "\\E" + ".*"));
        }
        for (String k : putOnly) {
            String key = "\"" + k + "\"";
            assertTrue("put*(" + key + ") literal missing",
                    src.matches("(?s).*put[A-Za-z]+\\("
                            + "\\Q" + key + "\\E" + ".*"));
        }
    }
}
