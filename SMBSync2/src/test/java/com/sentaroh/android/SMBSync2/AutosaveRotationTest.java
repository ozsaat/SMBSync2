package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AutosaveRotationTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private final AutosaveRotation.Files files = new AutosaveRotation.Files();
    private static final String NOW = "autosave_20261231_120000.stf";

    private File seed(File dir, int count) throws IOException {
        File oldest = null;
        for (int i = 0; i < count; i++) {
            File old = new File(dir, String.format(Locale.ROOT, "autosave_20250101_0100%02d.stf", i));
            if (oldest == null) oldest = old;
            Files.write(old.toPath(), new byte[]{42});
        }
        return oldest;
    }

    private AutosaveRotation.Result save(File dir, AutosaveRotation.Files io) {
        return AutosaveRotation.publish(io, new File(dir, NOW), true, false,
                out -> out.write("new"), file -> assertEquals("new", read(file)));
    }

    private String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void rotateOnlyAfterVerifiedPublication() throws Exception {
        for (int n : new int[]{49, 50, 51}) {
            File dir = temp.newFolder();
            File oldest = seed(dir, n);
            File unrelated = new File(dir, "unrelated.stf");
            assertTrue(unrelated.createNewFile());
            AutosaveRotation.Result r = AutosaveRotation.publish(files, new File(dir, NOW), true, false,
                    out -> out.write("complete"), file -> {
                        assertEquals(NOW, file.getName());
                        assertEquals("complete", read(file));
                        assertTrue(oldest.exists());
                        assertEquals(n + 2, dir.list().length);
                    });
            assertTrue(r.saved);
            assertFalse(r.warning);
            assertTrue(unrelated.exists());
            assertEquals(n == 49, oldest.exists());
            assertEquals(51, dir.list().length);
        }
    }

    @Test public void repeatedSavesKeepNewestEvenIfClockWentBack() throws Exception {
        File dir = temp.newFolder();
        for (int i = 0; i < 55; i++) {
            AutosaveRotation.Result r = save(dir, files);
            assertTrue(r.saved && r.file.isFile());
            assertEquals(Math.min(50, i + 1), dir.list().length);
        }
        AutosaveRotation.Result earlier = AutosaveRotation.publish(files,
                new File(dir, "autosave_20200101_000000.stf"), true, false,
                out -> out.write("new"), file -> {});
        assertTrue(earlier.saved && earlier.file.exists());
        assertEquals(50, dir.list().length);
    }

    @Test public void failedWriteFlushCloseOrRenameDoesNotPrune() throws Exception {
        File dir = temp.newFolder();
        File first = seed(dir, 51);
        for (String fault : new String[]{"space","flush","close","rename","null","denied","short","nullRead"}) {
            AutosaveRotation.Result r = save(dir, new AutosaveRotation.Files() {
                @Override OutputStream open(File f) throws IOException {
                    if (fault.equals("denied")) throw new SecurityException();
                    if (fault.equals("null")) return null;
                    return new FilterOutputStream(super.open(f)) {
                        @Override public void write(int b) throws IOException {
                            if (fault.equals("space")) throw new IOException();
                            if (!fault.equals("short")) super.write(b);
                        }
                        @Override public void flush() throws IOException {
                            if (fault.equals("flush")) throw new IOException();
                            super.flush();
                        }
                        @Override public void close() throws IOException {
                            super.close();
                            if (fault.equals("close")) throw new IOException();
                        }
                    };
                }
                @Override InputStream read(File f) throws IOException {
                    return fault.equals("nullRead") ? null : super.read(f);
                }
                @Override void move(File a, File b) throws IOException {
                    if (fault.equals("rename")) throw new IOException();
                    super.move(a, b);
                }
            });
            assertFalse(fault, r.saved);
            assertEquals(fault, 51, dir.list().length);
            assertArrayEquals(new byte[]{42}, Files.readAllBytes(first.toPath()));
        }
    }

    @Test public void rejectedAutosaveCannotPrune() throws Exception {
        File dir = temp.newFolder();
        File oldest = seed(dir, 50);
        AutosaveRotation.Result r = AutosaveRotation.publish(files, new File(dir, NOW), true, false,
                out -> out.write("new"), file -> { throw new IOException(); });
        assertFalse(r.saved);
        assertFalse(r.warning);
        assertEquals(50, dir.list().length);
        assertArrayEquals(new byte[]{42}, Files.readAllBytes(oldest.toPath()));
    }

    @Test public void concurrentReplacementDuringPreviewSurvivesAndPreventsPruning() throws Exception {
        for (boolean reject : new boolean[]{true, false}) {
            File dir = temp.newFolder();
            File oldest = seed(dir, 50);
            File target = new File(dir, NOW);
            AutosaveRotation.Result r = AutosaveRotation.publish(files, target, true, false,
                    out -> out.write("new"), file -> {
                        assertTrue(file.delete());
                        Files.write(file.toPath(), new byte[]{1,2,3});
                        if (reject) throw new IOException();
                    });
            assertFalse(r.saved);
            assertTrue(r.warning);
            assertArrayEquals(new byte[]{1,2,3}, Files.readAllBytes(target.toPath()));
            assertEquals(51, dir.list().length);
            assertTrue(oldest.isFile());
        }
    }

    @Test public void retentionListingFailureIsOnlyAWarning() throws Exception {
        File dir = temp.newFolder();
        File oldest = seed(dir, 50);
        AutosaveRotation.Result r = save(dir, new AutosaveRotation.Files() {
            @Override File[] list(File folder) throws IOException {
                if (new File(folder, NOW).exists()) throw new IOException();
                return super.list(folder);
            }
        });
        assertTrue(r.saved && r.warning && r.file.exists());
        assertTrue(oldest.isFile());
    }

    @Test public void retentionAndCleanupWarningsAreDistinctFromPublication() throws Exception {
        File dir = temp.newFolder();
        seed(dir, 50);
        AutosaveRotation.Files denied = new AutosaveRotation.Files() {
            @Override boolean delete(File file) { throw new SecurityException(); }
        };
        AutosaveRotation.Result r = save(dir, denied);
        assertTrue(r.saved && r.warning && r.file.exists());
        assertEquals(51, dir.list().length);
        r = AutosaveRotation.publish(denied, new File(dir, NOW), true, false,
                out -> { throw new IOException(); }, file -> fail());
        assertTrue(!r.saved && r.warning);
    }

    @Test public void collisionDuringWriteCannotClobberOtherFile() throws Exception {
        File dir = temp.newFolder();
        File target = new File(dir, NOW);
        AutosaveRotation.Result r = AutosaveRotation.publish(files, target, true, false,
                out -> {
                    out.write("new");
                    Files.write(target.toPath(), new byte[]{7});
                }, file -> assertNotEquals(target, file));
        assertArrayEquals(new byte[]{7}, Files.readAllBytes(target.toPath()));
        assertTrue(r.saved);
    }

    @Test public void rejectedReplacementRestoresOriginal() throws Exception {
        File target = temp.newFile("export.txt");
        Files.write(target.toPath(), new byte[]{7});
        for (boolean failMove : new boolean[]{true,false}) {
            AutosaveRotation.Result r = AutosaveRotation.publish(new AutosaveRotation.Files() {
                @Override void move(File a, File b) throws IOException {
                    if (failMove && a.getName().endsWith(".tmp")) throw new IOException();
                    super.move(a, b);
                }
            }, target, false, true, out -> out.write("new"), file -> { throw new IOException(); });
            assertFalse(r.saved);
            assertArrayEquals(new byte[]{7}, Files.readAllBytes(target.toPath()));
            assertEquals(1, temp.getRoot().list().length);
        }
    }

    @Test public void retentionLeavesLinksDirectoriesAndOtherNamesAlone() throws Exception {
        File dir = temp.newFolder();
        File outside = temp.newFile();
        Files.write(outside.toPath(), new byte[]{23});
        File link = new File(dir, "autosave_20100101_010000.stf");
        Files.createSymbolicLink(link.toPath(), outside.toPath());
        File folder = new File(dir, "autosave_20100101_010001.stf");
        assertTrue(folder.mkdir());
        File other = new File(dir, "autosave_family.stf");
        assertTrue(other.createNewFile());
        seed(dir, 50);
        AutosaveRotation.Result r = save(dir, files);
        assertTrue(r.saved && !r.warning);
        assertTrue(link.exists() && folder.isDirectory() && other.exists());
        assertArrayEquals(new byte[]{23}, Files.readAllBytes(outside.toPath()));
        assertEquals(53, dir.list().length);
    }

    @Test public void manualExportLosingNameRaceFailsWithoutReplacing() throws Exception {
        File target = new File(temp.newFolder(), "manual.txt");
        AutosaveRotation.Result r = AutosaveRotation.publish(files, target, false, false, out -> {
            out.write("new");
            Files.write(target.toPath(), new byte[]{49});
        }, file -> fail());
        assertFalse(r.saved);
        assertArrayEquals(new byte[]{49}, Files.readAllBytes(target.toPath()));
        assertEquals(1, target.getParentFile().list().length);
    }

    @Test public void backupSurvivesFailedRollback() throws Exception {
        File target = temp.newFile("export.txt");
        Files.write(target.toPath(), new byte[]{7});
        AutosaveRotation.Result r = AutosaveRotation.publish(new AutosaveRotation.Files() {
            @Override void move(File a, File b) throws IOException {
                if (b.equals(target)) throw new IOException();
                super.move(a, b);
            }
        }, target, false, true, out -> out.write("new"), file -> fail());
        assertFalse(r.saved);
        assertTrue(r.warning);
        File[] remaining = temp.getRoot().listFiles();
        assertEquals(1, remaining.length);
        assertTrue(remaining[0].getName().endsWith(".bak"));
        assertArrayEquals(new byte[]{7}, Files.readAllBytes(remaining[0].toPath()));
    }

    @Test public void missingSdAndUsbNeverBecomeLocalPaths() {
        for (String root : new String[]{"/storage/1111-AAAA", "/storage/2222-BBBB"}) {
            for (int sdk : new int[]{29,30}) {
                assertEquals(AutosaveRotation.Volume.MISSING, AutosaveRotation.volume(
                        root + "/Backups", "/storage/emulated/0", "/sdcard_unknown", "/unknown_usb", sdk));
            }
        }
        assertEquals(AutosaveRotation.Volume.SD, volume("/storage/card", 29));
        assertEquals(AutosaveRotation.Volume.USB, volume("/storage/usb", 29));
        assertEquals(AutosaveRotation.Volume.FILE, volume("/storage/usb", 30));
        assertEquals(AutosaveRotation.Volume.MISSING, volume("/storage/usb2", 29));
    }

    private AutosaveRotation.Volume volume(String root, int sdk) {
        return AutosaveRotation.volume(root + "/Backups", "/storage/emulated/0",
                "/storage/card", "/storage/usb", sdk);
    }

    @Test public void reopenWithProductionImporter() throws Exception {
        GlobalParameters gp = new GlobalParameters();
        gp.internalRootDirectory = "/storage/emulated/0";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/fixtures/legacy-mounts.txt"), StandardCharsets.UTF_8))) {
            String row = reader.readLine();
            AutosaveRotation.Result r = AutosaveRotation.publish(files, new File(temp.newFolder(), NOW),
                    true, false, out -> out.write("PROF 7DEC\nPROF 7" + row + "\n"),
                    file -> assertEquals("Mount preview", SyncTaskUtil.createSyncTaskListFromFile(
                            null, gp, null, true, file.getPath(), null, true).get(0).getSyncTaskName()));
            assertTrue(r.saved);
        }
    }
}
