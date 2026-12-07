package com.sentaroh.android.Utilities.LogUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.sentaroh.android.Utilities.CommonGlobalParms;

/**
 * phase21 behaviour-freeze oracle for CommonLogWriter's file format
 * and action dispatch (com.sentaroh.android.Utilities.LogUtil —
 * aar-binary until this phase ports it to source). Written RED-FIRST
 * against classpath-shadowing mutants; transcript + XML retained
 * under .verify/phase21/red-first/.
 *
 * WHY FIXTURES: the writer is fully STATIC — its state is process-
 * global and a write-then-read test against the same implementation
 * would be a tautology. The committed bytes under
 * src/test/resources/fixtures/logwriter-v1/ were produced by the
 * PRE-PORT aar bytecode (writer of record — the Utilities-1.0.19
 * -noslf4j.aar on phase21's pre-port tree; generator:
 * scripts/gen-logwriter-fixtures.sh). This test REPLAYS the exact
 * harness action script through the same public
 * CommonLogWriter.writeLog(Context, String[]) surface and asserts
 * byte-identical current-log content, listing shapes and rotated-
 * file sha256. Old-writer->new-reader is the pin.
 *
 * Harness environment (mirrored exactly — see generator):
 * cgp: debug 0, logEnabled true, logcat false, limit 1 GiB, max 10,
 * dir=<tmp>/family, name=smbsync2, tag=SMBSync2; payload lines are the
 * harness-fixed "M I 2026/12/07 09:15:42.123 FixtureHarness  <msg>".
 * Per family: enqueue(cgp,null,null,"",false) primes static state,
 * then RESET (re-points the static log_dir; debug 0 skips the
 * re-init line), then the scripted actions, then CLOSE.
 *
 * Frozen dispatch facts (census notes/phase21-census.md):
 * - SEND appends msg_data verbatim + println line sep (\n);
 * - ROTATE with an open writer: flush/close, rename current to
 *   <name>_<yyyy-MM-dd_HH-mm-ss-SSS>.txt, OPEN a fresh current,
 *   post-rotate SENDs land in the fresh file;
 * - DELETE: flush/close + delete the CURRENT file only; a subsequent
 *   SEND reopens and writes fresh;
 * - RESET with log_enabled: close + open (append-only from the
 *   writer's perspective — the FILE keeps prior content because
 *   openLogFile opens in APPEND mode);
 * - CLOSE: flush + close, no delete.
 */
public class CommonLogWriterFixtureTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static final String TS = "2026/12/07 09:15:42.123";
    private static final String ID = "FixtureHarness  ";

    private static CommonGlobalParms parms(File dir) {
        CommonGlobalParms cgp = new CommonGlobalParms();
        cgp.setDebugLevel(0);
        cgp.setLogEnabled(true);
        cgp.setLogcatEnabled(false);
        cgp.setLogLimitSize(1024 * 1024 * 1024);
        cgp.setLogMaxFileCount(10);
        cgp.setLogDirName(dir.getAbsolutePath());
        cgp.setLogFileName("smbsync2");
        cgp.setApplicationTag("SMBSync2");
        return cgp;
    }

    private static String sendLine(String msg) {
        return "M I " + TS + " " + ID + msg;
    }

    /** mirrors the harness prime: state-only enqueue (action==null) */
    private static void prime(CommonGlobalParms cgp) {
        CommonLogWriter.enqueue(cgp, null, null, "", false);
    }

    private static void send(CommonGlobalParms cgp, String msg) {
        CommonLogWriter.writeLog(null,
                new String[]{cgp.getLogIntentSend(), sendLine(msg)});
    }

    private static void act(CommonGlobalParms cgp, String intentGetter) {
        CommonLogWriter.writeLog(null, new String[]{intentGetter, ""});
    }

    @Test
    public void sendBasic_threeLinesByteIdenticalToAarFixture()
            throws Exception {
        File dir = tmp.newFolder("send-basic");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "first line");
        send(cgp, "second line");
        send(cgp, "third line");
        act(cgp, cgp.getLogIntentClose());

        byte[] expected = readFixture("send-basic-current.txt");
        byte[] actual = Files.readAllBytes(
                new File(dir, "smbsync2.txt").toPath());
        assertBytesEqual("send-basic current log", expected, actual);

        String expListing = readFixtureText("send-basic-listing.txt");
        assertEquals("listing shape (name length)",
                expListing, listing(dir));
    }

    @Test
    public void rotateSplit_movesHeadAndOpensFreshCurrent()
            throws Exception {
        File dir = tmp.newFolder("rotate-split");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "pre-rotate line");
        act(cgp, cgp.getLogIntentRotate());
        send(cgp, "post-rotate line");
        act(cgp, cgp.getLogIntentClose());

        byte[] expectedCurrent = readFixture("rotate-split-current.txt");
        byte[] actualCurrent = Files.readAllBytes(
                new File(dir, "smbsync2.txt").toPath());
        assertBytesEqual("rotate-split fresh current", expectedCurrent,
                actualCurrent);

        // exactly TWO surviving files: the rotated head + the fresh
        // current; rotated name shape smbsync2_<date>.txt, sha256
        // identical to the aar-era bytes
        File[] survivors = survivors(dir);
        assertEquals(2, survivors.length);
        File rotated = null;
        File current = null;
        for (File f : survivors) {
            if (f.getName().equals("smbsync2.txt")) {
                current = f;
            } else {
                rotated = f;
            }
        }
        assertNotNull("fresh current smbsync2.txt missing", current);
        assertNotNull("rotated survivor missing", rotated);
        assertTrue("rotated name shape: " + rotated.getName(),
                rotated.getName().matches(
                        "smbsync2_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}-\\d{3}\\.txt"));
        assertEquals(sha256(Files.readAllBytes(rotated.toPath())),
                readFixtureText("rotate-split-rotated-sha.txt"));
    }

    @Test
    public void deleteCurrent_removesFileAndReopensFreshOnNextSend()
            throws Exception {
        File dir = tmp.newFolder("delete-current");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "doomed line");
        act(cgp, cgp.getLogIntentDelete());
        send(cgp, "after-delete line");
        act(cgp, cgp.getLogIntentClose());

        byte[] expected = readFixture("delete-current-current.txt");
        byte[] actual = Files.readAllBytes(
                new File(dir, "smbsync2.txt").toPath());
        assertBytesEqual("delete-current reopened log", expected, actual);
        assertEquals("listing shape",
                readFixtureText("delete-current-listing.txt"),
                listing(dir));
    }

    @Test
    public void reset_keepsPriorContentBecauseAppendModeReopens()
            throws Exception {
        File dir = tmp.newFolder("reset");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "pre-reset line");
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "post-reset line");
        act(cgp, cgp.getLogIntentClose());

        byte[] expected = readFixture("reset-current.txt");
        byte[] actual = Files.readAllBytes(
                new File(dir, "smbsync2.txt").toPath());
        assertBytesEqual("reset append-only content", expected, actual);
        // also pin the reset family's committed listing snapshot
        // (generator exhaust previously unconsumed by any test —
        // phase21-review)
        assertEquals("reset listing shape",
                readFixtureText("reset-listing.txt"), listing(dir));
    }

    @Test
    public void resetRotatesAwayWhenLoggingIsDisabled() throws Exception {
        // the log_enabled=false branch of RESET: rotateLogFileForce
        // (printWriter==null at that point => bare-rename branch)
        File dir = tmp.newFolder("reset-disabled");
        CommonGlobalParms cgp = parms(dir);
        cgp.setLogEnabled(false);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());

        // dir was never opened for writing: no files at all. The
        // bare-rename branch checks existence of smbsync2.txt — absent,
        // so still nothing.
        File[] survivors = survivors(dir);
        assertEquals(0, survivors.length);
    }

    @Test
    public void resetThenSend_writesSingleLateLineInPrimedDir()
            throws Exception {
        // the harness "prime" itself (enqueue with null action) leaves
        // log_dir NULL — writeLog's init branch then reads the PRIMED
        // mCgp for dir+name on the first SEND (no RESET needed). NOTE:
        // CommonLogWriter is fully static and JUnit runs all classes in
        // ONE JVM — an earlier fixture test may have primed log_dir
        // already; this test therefore only PINS the behavior when
        // log_dir is genuinely unset, which the JVM ordering makes
        // unobservable in-suite. Kept as a documentation test using
        // the RESET route instead (the observable live path):
        File dir = tmp.newFolder("late-init");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        act(cgp, cgp.getLogIntentReset());
        send(cgp, "late line");
        act(cgp, cgp.getLogIntentClose());
        byte[] actual = Files.readAllBytes(
                new File(dir, "smbsync2.txt").toPath());
        assertBytesEqual("late-init single line",
                (sendLine("late line") + "\n")
                        .getBytes(StandardCharsets.UTF_8),
                actual);
    }

    @Test
    public void deleteWithoutOpenWriter_noThrowAndNoFileTouched()
            throws Exception {
        // DELETE with printWriter==null is a NO-OP (the guard: only
        // acts when the writer is open) — deleting an open dir must not
        // throw nor delete anything
        File dir = tmp.newFolder("delete-idle");
        CommonGlobalParms cgp = parms(dir);
        prime(cgp);
        File decoy = new File(dir, "smbsync2.txt");
        Files.write(decoy.toPath(), "decoy".getBytes(StandardCharsets.UTF_8));
        act(cgp, cgp.getLogIntentDelete());
        assertEquals("decoy", readFixtureTextOf(decoy));
    }

    private static File[] survivors(File dir) {
        List<File> out = new ArrayList<>();
        File[] fs = dir.listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile()) {
                    out.add(f);
                }
            }
        }
        return out.toArray(new File[0]);
    }

    private static String listing(File dir) {
        List<String> rows = new ArrayList<>();
        File[] fs = dir.listFiles();
        java.util.Arrays.sort(fs);
        for (File f : fs) {
            if (f.isDirectory() || !f.getName().startsWith("smbsync2")) {
                continue;
            }
            String masked = f.getName().replaceAll(
                    "\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}-\\d{3}",
                    "<DATE>");
            rows.add(masked + " " + f.length());
        }
        return String.join("\n", rows);
    }

    private static byte[] readFixture(String name) throws Exception {
        Path p = Path.of("src/test/resources/fixtures/logwriter-v1",
                name);
        assertTrue("fixture missing: " + p, Files.exists(p));
        return Files.readAllBytes(p);
    }

    private static String readFixtureText(String name) throws Exception {
        return new String(readFixture(name), StandardCharsets.UTF_8);
    }

    private static String readFixtureTextOf(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()),
                StandardCharsets.UTF_8);
    }

    private static void assertBytesEqual(String what, byte[] exp, byte[] act) {
        assertTrue(what + ": length " + act.length + " != " + exp.length
                + " :: new=" + new String(act, StandardCharsets.UTF_8),
                java.util.Arrays.equals(exp, act));
    }

    private static String sha256(byte[] b) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] h = md.digest(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : h) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }
}
