package com.sentaroh.android.Utilities.LogUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.sentaroh.android.Utilities.CommonGlobalParms;

/**
 * phase21 behaviour-freeze oracle for CommonLogUtil's JVM-safe seam
 * (com.sentaroh.android.Utilities.LogUtil — aar-binary until this
 * phase ports it). Written RED-FIRST against classpath-shadowing
 * mutants; transcript + XML retained under .verify/phase21/red-first/.
 *
 * Bytecode-recovered freezes (census notes/phase21-census.md):
 * - setLogId: (li + 17 spaces).substring(0, 16) + " " — pad-then-
 *   truncate; id shorter than 16 gets padded, longer gets cut, and a
 *   trailing single space is ALWAYS appended.
 * - buildLogCatMsg: cat + " " + log_id + concat(msg parts) — the
 *   logcat-side shape.
 * - buildPrintLogMsg(String id, String cat, String... msg) — QUIRK:
 *   uses the id RAW (no setLogId padding); upstream callers pass
 *   pre-padded 17-char ids. The instance-id overload (cat, msg...)
 *   uses the padded mLogIdent.
 * - createLogFileList: keep only names starting BOTH with logFileName
 *   AND logFileName+"_20" (the CURRENT log is EXCLUDED from the list);
 *   QUIRK: no isDirectory() guard — matching DIRECTORIES are listed
 *   too; sort DESCENDING by last-modified; empty dir yields exactly
 *   ONE all-default item (name null, dates "").
 *   size uses MiscUtil.convertFileSize, date/time split at [0,10)/
 *   [11,) of the yyyy/MM/dd HH:mm:ss conversion.
 */
public class CommonLogUtilBehaviourTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static CommonGlobalParms parms(File dir) {
        CommonGlobalParms cgp = new CommonGlobalParms();
        cgp.setDebugLevel(0);
        cgp.setLogEnabled(true);
        cgp.setLogcatEnabled(false);
        cgp.setLogDirName(dir.getAbsolutePath());
        cgp.setLogFileName("smbsync2");
        return cgp;
    }

    @Test
    public void setLogId_padsShortIdsToSixteenPlusSpace() {
        CommonLogUtil u = new CommonLogUtil(null, "Abc", null);
        // "Abc" + 17 spaces -> substring(0,16) = "Abc" + 13 spaces; + " "
        assertEquals("Abc             " + " ",
                u.getLogId());
        assertEquals(17, u.getLogId().length());
    }

    @Test
    public void setLogId_truncatesLongIdsAtSixteenPlusSpace() {
        CommonLogUtil u = new CommonLogUtil(null,
                "0123456789abcdefghij", null);
        assertEquals("0123456789abcdef" + " ", u.getLogId());
        assertEquals(17, u.getLogId().length());
    }

    @Test
    public void setLogId_isMutableViaPublicSetter() {
        CommonLogUtil u = new CommonLogUtil(null, "Abc", null);
        u.setLogId("SyncSvc");
        // "SyncSvc" (7) + 9 pad spaces = 16, then " " => 17 chars
        assertEquals("SyncSvc         " + " ", u.getLogId());
        assertEquals(17, u.getLogId().length());
        // re-pads from scratch: previous padding does not leak
        u.setLogId("X");
        assertEquals("X               " + " ", u.getLogId());
    }

    @Test
    public void setLogId_emptyStringYieldsSixteenSpacesPlusOne() {
        CommonLogUtil u = new CommonLogUtil(null, "", null);
        assertEquals(" ".repeat(16) + " ", u.getLogId());
    }

    @Test
    public void buildLogCatMsg_joinsCatIdAndVarargsNoSeparators() {
        CommonLogUtil u = new CommonLogUtil(null, "Test", null);
        assertEquals("W TestId" + "abc",
                u.buildLogCatMsg("TestId", "W", "abc"));
        assertEquals("E TestId" + "",
                u.buildLogCatMsg("TestId", "E"));
        // varargs concatenate RAW (no separator between parts)
        assertEquals("W TestId" + "abc" + "def",
                u.buildLogCatMsg("TestId", "W", "abc", "def"));
    }

    @Test
    public void buildPrintLogMsg_carriesMPrefixAndMiliTimestampShape() {
        CommonLogUtil u = new CommonLogUtil(null, "Test", null);
        // explicit-id overload (the (cat, msg...) one is the instance
        // convenience; both share the "M <cat> " shape). Call through
        // the real varargs ARRAY like upstream call sites do — String
        // literals in direct varargs position are ambiguous against
        // the (String, String...) overload.
        // QUIRK (bytecode-verified): the explicit-id overload uses the
        // id RAW — no setLogId padding. Upstream callers pass pre-padded
        // 17-char ids; the overload appends verbatim.
        String printed = u.buildPrintLogMsg("TestId", "W",
                new String[]{"hello"});
        // "M " + cat + " " + time + " " + rawId + "hello"
        assertTrue("must start M W: " + printed,
                printed.startsWith("M W "));
        int t0 = 4;
        String stamp = printed.substring(t0, t0 + 23);
        // yyyy/MM/dd HH:mm:ss.SSS — 4+1+2+1+2 +1+ 2+1+2+1+2+1+3 = 23
        assertTrue("stamp shape yyyy/MM/dd HH:mm:ss.SSS: " + stamp,
                stamp.matches("\\d{4}/\\d{2}/\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3}"));
        // after the stamp: " " + RAW id + parts (no padding!)
        assertEquals(1 + "TestId".length() + "hello".length(),
                printed.length() - (t0 + 23));
    }

    @Test
    public void buildPrintLogMsg_instanceOverloadUsesInstanceId() {
        CommonLogUtil u = new CommonLogUtil(null, "Test", null);
        // instance-id overload: "M " + cat + " " + ts + " " + id + msg
        String printed = u.buildPrintLogMsg("E", new String[]{"boom"});
        assertTrue(printed.startsWith("M E "));
        assertTrue("instance id must appear after the stamp: " + printed,
                printed.endsWith("Test             " + "boom"));
    }

    @Test
    public void buildPrintLogMsg_explicitIdOverloadUsesGivenIdRaw() {
        CommonLogUtil u = new CommonLogUtil(null, "Test", null);
        // QUIRK (bytecode-verified): explicit-id overload appends the
        // id VERBATIM (aload_1 -> append; no setLogId re-padding)
        String printed = u.buildPrintLogMsg("OtherId", "E",
                new String[]{"boom"});
        assertTrue(printed.startsWith("M E "));
        assertTrue("explicit id must appear raw after the stamp: " + printed,
                printed.endsWith("OtherIdboom"));
    }

    @Test
    public void createLogFileList_filtersSortsAndShapesItems() throws Exception {
        File dir = tmp.newFolder("logs");
        CommonGlobalParms cgp = parms(dir);

        // three keepers (different mtimes) + rejects: the CURRENT log
        // (no _20 suffix), a foreign prefix, a subdirectory
        File old = new File(dir, "smbsync2_2020-01-01_00-00-00-000.txt");
        File mid = new File(dir, "smbsync2_2021-06-15_12-00-00-000.txt");
        File neu = new File(dir, "smbsync2_2026-12-07_09-00-00-000.txt");
        writeFile(old, 1); old.setLastModified(1_000_000_000_000L);
        writeFile(mid, 2048); mid.setLastModified(2_000_000_000_000L);
        writeFile(neu, 3); neu.setLastModified(3_000_000_000_000L);

        File current = new File(dir, "smbsync2.txt"); // EXCLUDED by filter
        writeFile(current, 999);
        current.setLastModified(9_000_000_000_000L);

        File foreign = new File(dir, "other_2020.txt"); // wrong prefix
        writeFile(foreign, 5);

        File sub = new File(dir, "smbsync2_2099"); // starts right but dir
        sub.mkdir();
        sub.setLastModified(1_500_000_000_000L);

        ArrayList<CommonLogFileListItem> list =
                CommonLogUtil.createLogFileList(cgp);
        // QUIRK (live-oracle discovery): the filter checks NAME PREFIX
        // ONLY — a matching DIRECTORY passes (File.listFiles() returns
        // it; no isDirectory() guard upstream). 4 items = 3 keepers +
        // the dir.
        assertEquals(4, list.size());

        // DESCENDING by last-modified: newest first. Deterministic since
        // every mtime is pinned: neu(3e12) > mid(2e12) > dir(1.5e12) >
        // old(1e12). The dir's size string is FS-dependent (4096 on
        // ext4), so only its position/name are asserted.
        assertEquals(neu.getName(), list.get(0).log_file_name);
        assertEquals(mid.getName(), list.get(1).log_file_name);
        assertEquals("matching directory sorts by mtime like a file"
                + " (frozen quirk)", "smbsync2_2099",
                list.get(2).log_file_name);
        assertEquals(old.getName(), list.get(3).log_file_name);

        // item shape: path == dir/<name>, size string via convertFileSize,
        // date [0,10) / time [11,) of the full conversion
        CommonLogFileListItem first = list.get(0);
        assertEquals(new File(dir, neu.getName()).getPath(),
                first.log_file_path);
        assertEquals("3 B", first.log_file_size);
        assertEquals(3_000_000_000_000L, first.log_file_last_modified);
        assertNotNull(first.log_file_last_modified_date);
        assertTrue(first.log_file_last_modified_date.matches(
                "\\d{4}/\\d{2}/\\d{2}"));
        assertTrue(first.log_file_last_modified_time.matches(
                "\\d{2}:\\d{2}:\\d{2}"));
    }

    @Test
    public void createLogFileList_emptyDirYieldsSingleBlankItem() throws Exception {
        File dir = tmp.newFolder("empty-logs");
        ArrayList<CommonLogFileListItem> list =
                CommonLogUtil.createLogFileList(parms(dir));
        assertEquals(1, list.size());
        CommonLogFileListItem blank = list.get(0);
        assertEquals(null, blank.log_file_name);
        assertEquals(null, blank.log_file_path);
        assertEquals(null, blank.log_file_size);
        assertEquals("", blank.log_file_last_modified_date);
        assertEquals("", blank.log_file_last_modified_time);
        assertEquals(false, blank.isChecked);
        assertEquals(false, blank.isCurrentLogFile);
    }

    @Test
    public void getLogFilePath_isDirSlashNameDotTxt() {
        CommonGlobalParms cgp = new CommonGlobalParms();
        cgp.setLogDirName("/data/logs");
        cgp.setLogFileName("smbsync2");
        assertEquals("/data/logs/smbsync2.txt",
                CommonLogUtil.getLogFilePath(cgp));
    }

    private static void writeFile(File f, int size) throws Exception {
        try (OutputStream os = new FileOutputStream(f)) {
            byte[] b = new byte[size];
            for (int i = 0; i < size; i++) {
                b[i] = (byte) ('a' + (i % 26));
            }
            os.write(b);
        }
    }
}
