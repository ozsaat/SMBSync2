package com.sentaroh.smbsync2.sync;

import com.sentaroh.jcifs.JcifsException;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class TransferCommitTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private final byte[] incoming = {1, 2, 3, 4, 5}, old = {9, 8};
    private File src, dir, dst;
    private boolean enabled = true, move, replace = true;
    private int inputs, outputs, renames;
    private String fault = "";
    private long expected = incoming.length;
    private TransferCommit.LocalFiles files;

    @Before public void setup() throws Exception {
        src = temp.newFile("source");
        dir = temp.newFolder();
        dst = new File(dir, "target");
        Files.write(src.toPath(), incoming);
        Files.write(dst.toPath(), old);
        files = new TransferCommit.LocalFiles(dir) {
            @Override public OutputStream open(String name) throws IOException {
                if (fault.equals("open")) throw new IOException();
                if (fault.equals("null")) return null;
                outputs++;
                return new FilterOutputStream(new FileOutputStream(new File(dir, name))) {
                    @Override public void write(byte[] b, int off, int n) throws IOException {
                        if (fault.equals("write")) throw new IOException();
                        if (!fault.equals("discard")) out.write(b, off, n);
                        if (fault.equals("cancel")) enabled = false;
                    }
                    @Override public void flush() throws IOException {
                        if (fault.equals("flush")) throw new IOException();
                        super.flush();
                    }
                    @Override public void close() throws IOException {
                        outputs--;
                        out.close();
                        if (fault.equals("output close")) throw new IOException();
                        if (fault.equals("cancel close")) enabled = false;
                        if (fault.equals("shrink")) Files.write(src.toPath(), old);
                        if (fault.equals("modified")) assertTrue(src.setLastModified(src.lastModified() + 6000));
                    }
                };
            }
            @Override public boolean rename(String from, String to) throws IOException {
                renames++;
                if (fault.equals("backup") && renames == 1) return false;
                if (fault.equals("publish") && renames == 2) return false;
                if (fault.equals("rollback") && renames >= 2) return false;
                if (fault.equals("disconnect") && renames == 2) throw new IOException();
                if (fault.equals("cancel backup") && renames == 1) enabled = false;
                boolean result = super.rename(from, to);
                if (renames == 2) {
                    if (fault.equals("cancel published")) enabled = false;
                    if (fault.equals("late change")) Files.write(src.toPath(), old);
                    if (fault.equals("short published")) Files.write(dst.toPath(), new byte[0]);
                }
                return result;
            }
        };
    }

    private long run(boolean direct) throws Exception {
        TransferCommit.Source source = new TransferCommit.Source() {
            @Override public TransferCommit.Stamp stat() throws IOException {
                boolean resized = fault.equals("shrink") || fault.equals("late change");
                return new TransferCommit.Stamp(resized ? src.length() : expected, src.lastModified());
            }
            @Override public void remove() throws IOException {
                assertEquals(0, inputs + outputs);
                if (fault.equals("delete")) throw new IOException();
                Files.delete(src.toPath());
            }
            @Override public InputStream open() throws IOException, JcifsException {
                if (fault.equals("input open")) throw new JcifsException("offline");
                inputs++;
                return new FilterInputStream(new FileInputStream(src)) {
                    @Override public int read(byte[] b, int off, int n) throws IOException {
                        if (fault.equals("read")) throw new IOException();
                        if (fault.equals("zero read")) return 0;
                        int count = super.read(b, off, n);
                        if (count == -1 && fault.equals("cancel EOF")) enabled = false;
                        return count;
                    }
                    @Override public void close() throws IOException {
                        inputs--;
                        super.close();
                        if (fault.equals("input close")) throw new IOException();
                    }
                };
            }
        };
        TransferCommit.Stamp stamp = source.stat();
        long bytes = TransferCommit.copy(source, stamp, files, dst.getName(), direct, replace, 2,
                () -> enabled, (count, size) -> {});
        if (move && !TransferCommit.finishMove(source, stamp, bytes, () -> enabled))
            return TransferCommit.CANCELLED;
        return bytes;
    }

    private void retained() throws IOException {
        assertEquals(fault, 0, inputs);
        assertEquals(fault, 0, outputs);
        assertTrue(fault, src.isFile());
        assertArrayEquals(fault, old, Files.readAllBytes(dst.toPath()));
        assertEquals(fault, 1, dir.list().length);
    }

    @Test public void safDocumentMustMatchTheWholeRelativePath() {
        String root = "/storage/ABCD-1234";
        String path = root + "/dir" + root + "/sub/x";
        String id = "ABCD-1234:";
        assertTrue(SyncThreadCopyFile.matchesDocument(root, path, id, id + "dir/storage/ABCD-1234/sub/x"));
        assertFalse(SyncThreadCopyFile.matchesDocument(root, path, id, id + "dirsub/x"));
        assertFalse(SyncThreadCopyFile.matchesDocument(root, path, id, id + "dir"));
        assertFalse(SyncThreadCopyFile.matchesDocument(root, root + "/x", id, id + "X"));
        assertFalse(SyncThreadCopyFile.matchesDocument(root, root + "2/x", id, id + "x"));
        assertTrue(SyncThreadCopyFile.matchesDocument("/storage/sdcard1", "/storage/sdcard1/x", id, id + "x"));
    }

    @Test public void faultsCloseBothHandlesAndKeepPreviousFile() throws Exception {
        move = true;
        fault = "input open";
        assertThrows(JcifsException.class, () -> run(false));
        retained();
        for (String f : new String[]{"open", "null", "read", "zero read", "write", "discard",
                "flush", "output close", "input close", "modified", "shrink"}) {
            fault = f;
            assertThrows(f, IOException.class, () -> run(false));
            retained();
        }
    }

    @Test public void earlyEofAndOverrunFailEvenWhenMetadataStaysStable() throws Exception {
        move = true;
        for (long size : new long[]{6, 4, 0}) {
            expected = size;
            assertThrows(IOException.class, () -> run(false));
            retained();
        }
    }

    @Test public void unknownLengthIsDistinctFromKnownEmpty() throws Exception {
        expected = TransferCommit.UNKNOWN;
        assertEquals(5, run(false));
        assertArrayEquals(incoming, Files.readAllBytes(dst.toPath()));
        Files.write(src.toPath(), new byte[0]);
        expected = 0;
        assertEquals(0, run(false));
        assertArrayEquals(new byte[0], Files.readAllBytes(dst.toPath()));
        assertEquals(1, dir.list().length);
    }

    @Test public void cancellationIncludesEofCloseAndBackupWindow() throws Exception {
        move = true;
        for (String f : new String[]{"cancel", "cancel EOF", "cancel close", "cancel backup", "cancel published", "before open"}) {
            renames = 0;
            fault = f;
            enabled = !f.equals("before open");
            assertEquals(f, TransferCommit.CANCELLED, run(false));
            retained();
        }
    }

    @Test public void failedRenamesRestorePreviousFileAndRetryUsesFreshStage() throws Exception {
        move = true;
        for (String f : new String[]{"backup", "publish", "disconnect"}) {
            renames = 0;
            fault = f;
            assertThrows(IOException.class, () -> run(false));
            retained();
        }
        fault = "";
        File unrelated = new File(dir, "temp_file.tmp");
        Files.write(unrelated.toPath(), old);
        assertEquals(incoming.length, run(false));
        assertArrayEquals(incoming, Files.readAllBytes(dst.toPath()));
        assertFalse(src.exists());
        assertArrayEquals(old, Files.readAllBytes(unrelated.toPath()));
        assertEquals(2, dir.list().length);
    }

    @Test public void postRenameChecksStillProtectTheMoveSourceAndBackup() throws Exception {
        move = true;
        for (String f : new String[]{"short published", "late change"}) {
            renames = 0;
            fault = f;
            assertThrows(IOException.class, () -> run(false));
            retained();
        }
    }

    @Test public void failedRollbackLeavesRecoverableBackup() throws Exception {
        move = true;
        fault = "rollback";
        IOException error = assertThrows(IOException.class, () -> run(false));
        assertEquals(1, dir.list().length);
        File backup = dir.listFiles()[0];
        assertTrue(error.getMessage().contains(backup.getName()));
        assertArrayEquals(old, Files.readAllBytes(backup.toPath()));
        assertArrayEquals(incoming, Files.readAllBytes(src.toPath()));
    }

    @Test public void keepBothDoesNotReplaceANewArrival() throws Exception {
        replace = false;
        move = true;
        for (boolean direct : new boolean[]{true, false}) {
            assertThrows(IOException.class, () -> run(direct));
            retained();
        }
    }

    @Test public void unchangedMoveMustRejectAShortTargetBeforeDeletion() throws Exception {
        TransferCommit.Source source = SyncThreadCopyFile.local(null, src, false);
        TransferCommit.Stamp stamp = source.stat();
        assertThrows(IOException.class, () -> TransferCommit.finishMove(source, stamp, dst.length(), () -> true));
        retained();
        assertFalse(TransferCommit.finishMove(source, stamp, src.length(), () -> false));
        retained();
    }

    @Test public void refusedDeletionRetainsBothAndFails() throws Exception {
        move = true;
        fault = "delete";
        assertThrows(IOException.class, () -> run(false));
        assertArrayEquals(incoming, Files.readAllBytes(dst.toPath()));
        assertArrayEquals(incoming, Files.readAllBytes(src.toPath()));
    }

    @Test public void directFailureDoesNotDeletePartialOrClaimSuccess() throws Exception {
        move = true;
        fault = "cancel";
        assertEquals(TransferCommit.CANCELLED, run(true));
        assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(dst.toPath()));
        assertArrayEquals(incoming, Files.readAllBytes(src.toPath()));
        enabled = true;
        fault = "output close";
        assertThrows(IOException.class, () -> run(true));
        assertEquals(0, renames);
        assertEquals(0, inputs + outputs);
        assertArrayEquals(incoming, Files.readAllBytes(src.toPath()));
        fault = "";
        assertEquals(5, run(true));
        assertArrayEquals(incoming, Files.readAllBytes(dst.toPath()));
    }
}
