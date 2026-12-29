package com.sentaroh.android.SMBSync2;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.sentaroh.android.SMBSync2.ProfileCommit.Status.*;
import static org.junit.Assert.*;

public class ProfileCommitTest {
    @Rule public final TemporaryFolder temp = new TemporaryFolder();
    private static final List<String> CURRENT = Arrays.asList("PROF 10one", "PROF 10two");
    private static final List<String> COPY = Arrays.asList("PROF 9one", "PROF 9two");

    private static class Disk implements ProfileCommit.IO {
        String fault = "";
        int writes, closes;
        boolean published;
        private void check(String point) throws IOException {
            if (fault.equals(point)) throw new IOException(point);
        }

        @Override public FileOutputStream open(File file) throws IOException {
            check("open " + file.getName());
            return new FileOutputStream(file) {
                @Override public void write(byte[] b) throws IOException {
                    write(b, 0, b.length);
                }
                @Override public void write(byte[] b, int off, int len) throws IOException {
                    check("write " + ++writes);
                    if (!fault.equals("short " + writes)) super.write(b, off, len);
                }
                @Override public void flush() throws IOException {
                    check("flush " + file.getName());
                    super.flush();
                }
                @Override public void close() throws IOException {
                    super.close();
                    check("close " + ++closes);
                }
            };
        }

        @Override public void rename(File stage, File target) throws IOException {
            boolean live = target.equals(v10(target.getParentFile()));
            if (live) assertTrue(v9(target.getParentFile()).isFile());
            check(live ? "replace" : "publish safety");
            Files.move(stage.toPath(), target.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            published = live;
        }

        @Override public void syncDirectory(File root) throws IOException {
            check(published ? "after" : "before");
        }
    }

    private static File v9(File dir) { return new File(dir, "profile_v9.txt"); }
    private static File v10(File dir) { return new File(dir, "profile_v10.txt"); }
    private static void put(File file, String text) throws IOException {
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }
    private static String bytes(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
    private static ProfileCommit.Load<String> reopen(File dir) {
        return new ProfileCommit(dir, new Disk()).load((prefix, payload) -> {
            if (payload.equals("throw")) throw new IOException();
            return payload.equals("bad") ? null : payload;
        });
    }

    @Test public void eachWriteFlushCloseAndPublicationFailurePreservesPreviousWinner() throws Exception {
        for (String fault : Arrays.asList("open profile_v9.txt.new", "open profile_v10.txt.new",
                "write 1", "write 2", "write 3", "write 4", "short 2", "short 4",
                "flush profile_v9.txt.new", "flush profile_v10.txt.new", "close 1", "close 2",
                "publish safety", "before", "replace")) {
            File root = temp.newFolder();
            put(v10(root), "PROF 10old\n");
            assertTrue(v10(root).setLastModified(100000L));
            Disk io = new Disk();
            io.fault = fault;
            assertThrows(fault, IOException.class, () -> new ProfileCommit(root, io).save(COPY, CURRENT));
            assertFalse(fault, io.published);
            assertEquals(fault, "PROF 10old\n", bytes(v10(root)));
            assertEquals(fault, Collections.singletonList("old"), reopen(root).tasks);
            if (v9(root).exists()) assertEquals("PROF 9one\nPROF 9two\n", bytes(v9(root)));
        }
    }

    @Test public void failureAfterAtomicPublishIsReportedAndOnlyWholeDataReopens() throws Exception {
        File root = temp.newFolder();
        Disk io = new Disk();
        io.fault = "after";
        assertThrows(ProfileCommit.PublicationUncertain.class, () -> new ProfileCommit(root, io).save(COPY, CURRENT));
        assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
        assertEquals("PROF 9one\nPROF 9two\n", bytes(v9(root)));
    }

    @Test public void partialPublicationOfFirstInstallRequiresReopening() throws Exception {
        for (String fault : Arrays.asList("before", "replace")) {
            File root = temp.newFolder();
            Disk io = new Disk();
            io.fault = fault;
            assertThrows(fault, ProfileCommit.PublicationUncertain.class,
                    () -> new ProfileCommit(root, io).save(COPY, CURRENT));
            assertFalse(v10(root).exists());
            assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
        }
    }

    @Test public void unrankableExistingFileBlocksFallbackAndMigration() throws Exception {
        for (boolean older : new boolean[]{false, true}) {
            File root = temp.newFolder();
            put(v9(root), "PROF 9previous\n");
            put(v10(root), "PROF 10current\n");
            assertTrue((older ? v9(root) : v10(root)).setLastModified(0));
            ProfileCommit.Load<String> loaded = reopen(root);
            assertEquals(FAILED, loaded.status);
            assertTrue(loaded.tasks.isEmpty());
            assertFalse(loaded.migrate);
            // Recovery cannot publish a list that would remain unreadable
            // because of a safety copy whose timestamp is unavailable.
            if (older) assertThrows(IOException.class, () -> new ProfileCommit(root, new Disk()).save(null, CURRENT));
            assertEquals("PROF 10current\n", bytes(v10(root)));
            assertEquals("PROF 9previous\n", bytes(v9(root)));
        }
    }

    @Test public void firstCopyIsCompleteBeforeLiveReplaceAndNeverRewritten() throws Exception {
        File root = temp.newFolder();
        Disk io = new Disk() {
            @Override public void rename(File from, File to) throws IOException {
                if (to.equals(v10(root))) assertEquals("PROF 9one\nPROF 9two\n", bytes(v9(root)));
                super.rename(from, to);
            }
        };
        new ProfileCommit(root, io).save(COPY, CURRENT);
        long stamp = v9(root).lastModified();
        assertEquals("PROF 10one\nPROF 10two\n", bytes(v10(root)));
        new ProfileCommit(root, io).save(null, Collections.singletonList("PROF 10next"));
        assertEquals(stamp, v9(root).lastModified());
        assertEquals(Collections.singletonList("next"), reopen(root).tasks);
    }

    @Test public void competingSafetyCopyCannotBeOverwritten() throws Exception {
        File root = temp.newFolder();
        Disk io = new Disk() {
            @Override public FileOutputStream open(File stage) throws IOException {
                if (stage.getName().equals("profile_v10.txt.new")) put(v9(root), "PROF 9competing\n");
                return super.open(stage);
            }
        };
        assertThrows(IOException.class, () -> new ProfileCommit(root, io).save(COPY, CURRENT));
        assertEquals("PROF 9competing\n", bytes(v9(root)));
        assertFalse(v10(root).exists());
    }

    @Test public void restartDiscardsStagesAndNeverAppendsToInterruptedOutput() throws Exception {
        File root = temp.newFolder();
        put(v10(root), "PROF 10original\n");
        put(new File(root, "profile_v9.txt.new"), "partial");
        put(new File(root, "profile_v10.txt.new"), "PROF 10staged\n");
        assertEquals(Collections.singletonList("original"), reopen(root).tasks);
        assertFalse(new File(root, "profile_v10.txt.new").exists());
        assertFalse(new File(root, "profile_v9.txt.new").exists());
        new ProfileCommit(root, new Disk()).save(COPY, CURRENT);
        assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
    }

    @Test public void interruptedFirstInstallCanReadOnlyPublishedCopy() throws Exception {
        File root = temp.newFolder();
        put(v9(root), "PROF 9complete\n");
        put(new File(root, "profile_v10.txt.new"), "partial");
        assertEquals(Collections.singletonList("complete"), reopen(root).tasks);
        assertFalse(v10(root).exists());
    }

    @Test public void badMiddleRecordAndUnknownPrefixNeverReturnAPartialListOrFallback() throws Exception {
        File root = temp.newFolder();
        put(v9(root), "PROF 9stale\n");
        for (String bad : Arrays.asList("PROF 10bad", "PROF 10throw", "PROF 10", "",
                "PROF 11future", "PROF 20future", "not a profile")) {
            String text = "PROF 10first\n" + bad + "\nPROF 10last\n";
            put(v10(root), text);
            ProfileCommit.Load<String> result = reopen(root);
            assertEquals(bad, bad.endsWith("future") ? UNSUPPORTED : FAILED, result.status);
            assertFalse(result.status.usable());
            assertTrue(result.tasks.isEmpty());
            assertEquals(text, bytes(v10(root)));
            assertEquals("PROF 9stale\n", bytes(v9(root)));
        }
    }

    @Test public void explicitRecoveryPreservesDamagedBytesWithoutChangingSelection() throws Exception {
        File root = temp.newFolder();
        put(v9(root), "PROF 9stale\n");
        put(v10(root), "PROF 10bad\n");
        assertEquals(FAILED, reopen(root).status);
        ProfileCommit store = new ProfileCommit(root, new Disk());
        store.preserveForRecovery();
        assertEquals(FAILED, reopen(root).status);
        store.save(null, CURRENT);
        assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
        File[] retained = root.listFiles(file -> file.getName().endsWith(".recovery"));
        assertEquals(1, retained.length);
        assertEquals("PROF 10bad\n", bytes(retained[0]));
        assertEquals("PROF 9stale\n", bytes(v9(root)));
    }

    @Test public void failedRecoveryCopyCannotChangeExistingFiles() throws Exception {
        for (String fault : Arrays.asList("write 1", "short 1", "close 1", "before")) {
            File root = temp.newFolder();
            put(v10(root), "damaged");
            Disk io = new Disk();
            io.fault = fault;
            assertThrows(fault, IOException.class, () -> new ProfileCommit(root, io).preserveForRecovery());
            assertEquals("damaged", bytes(v10(root)));
            assertEquals(1, root.list().length);
        }
    }

    @Test public void linkedStageLeftByProcessDeathCannotTruncateTheSafetyCopy() throws Exception {
        File root = temp.newFolder();
        put(v9(root), "PROF 9original\n");
        Files.createLink(new File(root, "profile_v9.txt.new").toPath(), v9(root).toPath());
        new ProfileCommit(root, new Disk()).save(null, CURRENT);
        assertEquals("PROF 9original\n", bytes(v9(root)));
        assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
    }

    @Test public void absentAndRealDeleteAllAreDistinctAndWritable() throws Exception {
        File root = temp.newFolder();
        assertEquals(ABSENT, reopen(root).status);
        assertTrue(ABSENT.usable());
        new ProfileCommit(root, new Disk()).save(COPY, CURRENT);
        new ProfileCommit(root, new Disk()).save(null, Collections.emptyList());
        assertEquals(EMPTY, reopen(root).status);
        assertTrue(EMPTY.usable());
        assertTrue(reopen(root).tasks.isEmpty());
        assertEquals("", bytes(v10(root)));
        assertEquals("PROF 9one\nPROF 9two\n", bytes(v9(root)));
    }

    @Test public void downgradeEditsWinUntilNextSuccessfulSaveEvenWithClockSkew() throws Exception {
        File root = temp.newFolder();
        new ProfileCommit(root, new Disk()).save(COPY, CURRENT);
        put(v9(root), "PROF 9edited\n");
        assertTrue(v9(root).setLastModified(System.currentTimeMillis() + 60000));
        assertEquals(Collections.singletonList("edited"), reopen(root).tasks);
        Disk io = new Disk();
        io.fault = "replace";
        assertThrows(IOException.class, () -> new ProfileCommit(root, io).save(null, CURRENT));
        assertEquals(Collections.singletonList("edited"), reopen(root).tasks);
        new ProfileCommit(root, new Disk()).save(null, CURRENT);
        assertEquals(Arrays.asList("one", "two"), reopen(root).tasks);
        assertEquals("PROF 9edited\n", bytes(v9(root)));
    }

    @Test public void unreadableOrUnsupportedIsNotAnEmptyInstall() throws Exception {
        File root = temp.newFolder();
        assertTrue(v10(root).mkdir());
        assertThrows(IOException.class, () -> new ProfileCommit(root, new Disk()).preserveForRecovery());
        assertEquals(FAILED, reopen(root).status);
        assertFalse(FAILED.usable());
        assertTrue(v10(root).delete());
        put(new File(root, "profile_v11.txt"), "PROF 11future\n");
        assertEquals(UNSUPPORTED, reopen(root).status);
        assertFalse(UNSUPPORTED.usable());
        assertFalse(NOT_LOADED.usable());
    }
}
