package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

import com.sentaroh.smbsync2.sync.FileLastModifiedTime;
/**
 * phase07 first-suite member: FileLastModifiedTime list logic on the
 * pure-Java seam (roadmap Phase-2 target). Covers the diff core
 * (isCurrentListWasDifferent), membership, merge-at-1000 growth, the
 * save/load ZIP round-trip through a temp dir, and duplicate-line
 * corruption detection on load. Entry class was package-private in the
 * phase07 era; the phase16 Kotlin conversion widened it to public
 * (disclosed with the javap surface diff in commit c35640b8) — tests
 * stay in the same package regardless.
 */
public class FileLastModifiedTimeTest {

    private static ArrayList<FileLastModifiedTimeEntry> sortedList(String... paths) {
        ArrayList<FileLastModifiedTimeEntry> l = new ArrayList<FileLastModifiedTimeEntry>();
        for (int i = 0; i < paths.length; i++) {
            l.add(new FileLastModifiedTimeEntry(paths[i], 1000L + i, 2000L + i, false));
        }
        Collections.sort(l, new Comparator<FileLastModifiedTimeEntry>() {
            @Override
            public int compare(FileLastModifiedTimeEntry a, FileLastModifiedTimeEntry b) {
                return a.getFilePath().compareToIgnoreCase(b.getFilePath());
            }
        });
        return l;
    }

    @Test
    public void isCurrentListWasDifferent_noChangeWithinLimit() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt", "/a/c.txt");
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        // file present in saved list with IDENTICAL times → NOT different
        boolean diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, fresh, "/a/b.txt", 1000L, 2000L, 0, false, 0);
        assertFalse(diff);
        assertTrue("matched entry becomes referenced", curr.get(0).isReferenced());
    }

    @Test
    public void isCurrentListWasDifferent_detectsLocalDriftBeyondLimit() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt");
        boolean diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, new ArrayList<FileLastModifiedTimeEntry>(), "/a/b.txt", 1000L + 1, 2000L, 0, false, 0);
        assertTrue("1ms drift exceeds 0ms limit", diff);
        diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, new ArrayList<FileLastModifiedTimeEntry>(), "/a/b.txt", 1000L + 1, 2000L, 10, false, 0);
        assertFalse("1ms drift within 10ms limit", diff);
        diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, new ArrayList<FileLastModifiedTimeEntry>(), "/a/b.txt", 1000L + 11, 2000L, 10, false, 0);
        assertTrue("11ms drift exceeds 10ms limit", diff);
    }

    @Test
    public void isCurrentListWasDifferent_dstIgnoredWhenWithinOffset() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt");
        // both sides drifted by exactly the DST offset → tolerated
        boolean diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, new ArrayList<FileLastModifiedTimeEntry>(),
                "/a/b.txt", 1000L + 3600, 2000L + 3600, 0, true, 3600);
        assertFalse("drift equal to DST offset is tolerated when ignore_dst set", diff);
        // local side drifted by the offset but remote untouched:
        // |diff_rmt - dstOffset| still exceeds the 0 limit → different
        diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, new ArrayList<FileLastModifiedTimeEntry>(),
                "/a/b.txt", 1000L + 3600, 2000L, 0, true, 3600);
        assertTrue("one-sided drift is still a difference", diff);
    }

    @Test
    public void unknownFile_isAddedToNewListAndReportedDifferent() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt");
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        boolean diff = FileLastModifiedTime.isCurrentListWasDifferent(
                curr, fresh, "/a/zz-new.txt", 5000L, 6000L, 0, false, 0);
        assertTrue(diff);
        assertEquals("new-list grew by one", 1, fresh.size());
        assertEquals("/a/zz-new.txt", fresh.get(0).getFilePath());
        assertEquals(5000L, fresh.get(0).getLocalFileLastModified());
    }

    @Test
    public void addLastModifiedItem_flushesAtThousandEntriesViaMerge() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/seed.txt");
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        for (int i = 0; i < 1001; i++) {
            FileLastModifiedTime.addLastModifiedItem(curr, fresh, "/f" + i + ".txt", 1L, 2L);
        }
        assertEquals("no flush while size <= 1000 entering add", 1001, fresh.size());
        assertEquals(1, curr.size());
        // the next add ENTERS with size 1001 > 1000 → merge flushes first
        FileLastModifiedTime.addLastModifiedItem(curr, fresh, "/trigger.txt", 1L, 2L);
        assertEquals("merge moved everything to current; only the new entry remains", 1, fresh.size());
        assertEquals("/trigger.txt", fresh.get(0).getFilePath());
        assertEquals(1001 + 1, curr.size());
    }

    @Test
    public void isFileItemExists_fallsThroughCurrThenNew() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt");
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        fresh.add(new FileLastModifiedTimeEntry("/only-in-new.txt", 1, 2, true));
        assertNotNull("curr hit", FileLastModifiedTime.isFileItemExists(curr, fresh, "/a/b.txt"));
        assertNotNull("new hit", FileLastModifiedTime.isFileItemExists(curr, fresh, "/only-in-new.txt"));
        assertNull("miss", FileLastModifiedTime.isFileItemExists(curr, fresh, "/nope.txt"));
    }

    @Test
    public void referenceLastModifiedItem_rereferencesInPlaceTimesUntouched() {
        // phase34-review (security-lens R1): loaded entries are
        // UNREFERENCED and the save-time prune drops keys whose
        // new File(path).exists() is false (all smb:// and ZIP entry
        // keys) — the kept-both mirror-sweep guard's tracked-ness
        // evidence would otherwise decay one list-saving run after
        // the keep. The self-heal re-references the EXISTING entry in
        // place; an addLastModifiedItem re-seed would instead leave a
        // duplicate that dies with the pruned original under the
        // save-time first-occurrence dedupe.
        ArrayList<FileLastModifiedTimeEntry> curr = new ArrayList<FileLastModifiedTimeEntry>();
        curr.add(new FileLastModifiedTimeEntry("smb://192.168.1.50/share/photo (1).jpg", 111L, 222L, false));
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        assertFalse("entry starts unreferenced (the post-load state)", curr.get(0).isReferenced());
        assertTrue("hit re-references", FileLastModifiedTime.referenceLastModifiedItem(curr, fresh,
                "smb://192.168.1.50/share/photo (1).jpg"));
        assertTrue("referenced flag survives the lookup path", curr.get(0).isReferenced());
        assertEquals("times untouched by the re-reference (l_lm authoritative on non-functional targets)",
                111L, curr.get(0).getLocalFileLastModified());
        assertEquals(222L, curr.get(0).getRemoteFileLastModified());
        // new-list entries and misses behave as the lookup does:
        fresh.add(new FileLastModifiedTimeEntry("/only-in-new.txt", 1, 2, false));
        assertTrue("new-list hit re-references",
                FileLastModifiedTime.referenceLastModifiedItem(curr, fresh, "/only-in-new.txt"));
        assertTrue(fresh.get(0).isReferenced());
        assertFalse("miss reports false, no side effects",
                FileLastModifiedTime.referenceLastModifiedItem(curr, fresh, "/nope.txt"));
        // NO duplicate entry is ever created (the re-seed death mode):
        assertEquals(1, curr.size());
        assertEquals(1, fresh.size());
    }

    @Test
    public void deleteLastModifiedItem_removesFromEitherList() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt", "/a/c.txt");
        ArrayList<FileLastModifiedTimeEntry> fresh = new ArrayList<FileLastModifiedTimeEntry>();
        fresh.add(new FileLastModifiedTimeEntry("/fresh.txt", 1, 2, true));
        assertTrue(FileLastModifiedTime.deleteLastModifiedItem(curr, fresh, "/a/c.txt"));
        assertEquals(1, curr.size());
        assertTrue(FileLastModifiedTime.deleteLastModifiedItem(curr, fresh, "/fresh.txt"));
        assertEquals(0, fresh.size());
        assertFalse(FileLastModifiedTime.deleteLastModifiedItem(curr, fresh, "/nope.txt"));
    }

    @Test
    public void updateLastModifiedList_updatesInPlaceAndReports() {
        ArrayList<FileLastModifiedTimeEntry> curr = sortedList("/a/b.txt");
        boolean hit = FileLastModifiedTime.updateLastModifiedList(
                curr, new ArrayList<FileLastModifiedTimeEntry>(), "/a/b.txt", 77L, 88L);
        assertTrue(hit);
        assertEquals(77L, curr.get(0).getLocalFileLastModified());
        assertEquals(88L, curr.get(0).getRemoteFileLastModified());
        boolean miss = FileLastModifiedTime.updateLastModifiedList(
                curr, new ArrayList<FileLastModifiedTimeEntry>(), "/missing.txt", 1L, 2L);
        assertFalse(miss);
    }

    @Test
    public void saveLoad_roundTripSurvivesZipPersistence() {
        File tmp = new File(System.getProperty("java.io.tmpdir"),
                "smbsync2-lflm-test-" + System.nanoTime());
        assertTrue(tmp.mkdirs());
        try {
            // referenced=true entries bypass save()'s existence check
            // (non-referenced entries are dropped unless the file exists
            // on the local filesystem — save-side GC of deleted files)
            ArrayList<FileLastModifiedTimeEntry> curr = new ArrayList<FileLastModifiedTimeEntry>();
            curr.add(new FileLastModifiedTimeEntry("/a/b.txt", 1000L, 2000L, true));
            curr.add(new FileLastModifiedTimeEntry("/a/c.txt", 1001L, 2001L, true));
            curr.add(new FileLastModifiedTimeEntry("/d/e.txt", 1002L, 2002L, true));
            FileLastModifiedTime.saveLastModifiedList(tmp.getAbsolutePath(), curr,
                    new ArrayList<FileLastModifiedTimeEntry>());
            assertTrue(FileLastModifiedTime.isLastModifiedFileV1Exists(tmp.getAbsolutePath()));

            ArrayList<FileLastModifiedTimeEntry> loadedCurr = new ArrayList<FileLastModifiedTimeEntry>();
            ArrayList<FileLastModifiedTimeEntry> loadedNew = new ArrayList<FileLastModifiedTimeEntry>();
            boolean corrupted = FileLastModifiedTime.loadLastModifiedList(
                    tmp.getAbsolutePath(), loadedCurr, loadedNew, null);
            assertFalse(corrupted);
            assertEquals(3, loadedCurr.size());
            assertEquals("/a/b.txt", loadedCurr.get(0).getFilePath());
            assertEquals(1000L, loadedCurr.get(0).getLocalFileLastModified());
            assertEquals(2000L, loadedCurr.get(0).getRemoteFileLastModified());
        } finally {
            for (File f : tmp.listFiles()) {
                for (File g : f.listFiles()) g.delete();
                f.delete();
            }
            tmp.delete();
        }
    }

    @Test
    public void save_dropsNonReferencedEntriesWhoseFilesDoNotExist() {
        File tmp = new File(System.getProperty("java.io.tmpdir"),
                "smbsync2-lflm-drop-" + System.nanoTime());
        assertTrue(tmp.mkdirs());
        try {
            ArrayList<FileLastModifiedTimeEntry> curr = new ArrayList<FileLastModifiedTimeEntry>();
            curr.add(new FileLastModifiedTimeEntry("/a/b.txt", 1000L, 2000L, true));
            // non-referenced + nonexistent local path → save omits it
            curr.add(new FileLastModifiedTimeEntry("/a/deleted.txt", 1L, 2L, false));
            FileLastModifiedTime.saveLastModifiedList(tmp.getAbsolutePath(), curr,
                    new ArrayList<FileLastModifiedTimeEntry>());
            ArrayList<FileLastModifiedTimeEntry> loadedCurr = new ArrayList<FileLastModifiedTimeEntry>();
            FileLastModifiedTime.loadLastModifiedList(tmp.getAbsolutePath(), loadedCurr,
                    new ArrayList<FileLastModifiedTimeEntry>(), null);
            assertEquals("only the referenced entry persisted", 1, loadedCurr.size());
            assertEquals("/a/b.txt", loadedCurr.get(0).getFilePath());
        } finally {
            for (File f : tmp.listFiles()) {
                for (File g : f.listFiles()) g.delete();
                f.delete();
            }
            tmp.delete();
        }
    }

    @Test
    public void loadFlagsDuplicatesAsCorrupted() throws Exception {
        File tmp = new File(System.getProperty("java.io.tmpdir"),
                "smbsync2-lflm-dup-" + System.nanoTime());
        File dir = new File(tmp, "lflm");
        assertTrue(dir.mkdirs());
        try {
            String constant = Constants.SMBSYNC2_LOCAL_FILE_LAST_MODIFIED_NAME_V1;
            java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                    new java.io.FileOutputStream(new File(dir, constant)));
            zos.putNextEntry(new java.util.zip.ZipEntry("list.txt"));
            String csv = "/dup.txt\t1\t2\n/dup.txt\t3\t4\n/ok.txt\t5\t6\n";
            zos.write(csv.getBytes("UTF-8"));
            zos.closeEntry();
            zos.close();

            ArrayList<FileLastModifiedTimeEntry> loadedCurr = new ArrayList<FileLastModifiedTimeEntry>();
            ArrayList<FileLastModifiedTimeEntry> loadedNew = new ArrayList<FileLastModifiedTimeEntry>();
            // Quirk pinned: loadV1 detects the duplicate internally (and would
            // notify via p_ntfy), but the public loadLastModifiedList WRAPPER
            // DISCARDS loadV1's return value and always reports false — an
            // upstream bug preserved here as observable behaviour (the
            // first-occurrence-wins dedup below IS observable and real).
            // loadV1 is asserted DIRECTLY so a regression in either the
            // detection or the discard is pinpointed.
            assertTrue("loadV1 itself must detect the duplicate",
                    FileLastModifiedTime.loadLastModifiedListV1(
                            tmp.getAbsolutePath(), loadedCurr, loadedNew, null));
            boolean corrupted = FileLastModifiedTime.loadLastModifiedList(
                    tmp.getAbsolutePath(), loadedCurr, loadedNew, null);
            assertFalse("wrapper discards the inner corruption flag (upstream quirk)", corrupted);
            assertEquals("first occurrence kept, duplicate dropped", 2, loadedCurr.size());
            assertEquals("/dup.txt", loadedCurr.get(0).getFilePath());
            assertEquals(1L, loadedCurr.get(0).getLocalFileLastModified());
        } finally {
            for (File f : dir.listFiles()) f.delete();
            dir.delete();
            tmp.delete();
        }
    }
}
