package com.sentaroh.smbsync2.sync;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.EncryptionMethod;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class ZipMoveCommitTest {
    @Rule public final TemporaryFolder temp = new TemporaryFolder();
    private final List<String> events = new ArrayList<>();
    private final char[] password = "fixture".toCharArray();
    private boolean enabled = true;

    private File source(String name, String contents) throws IOException {
        File f = temp.newFile(name);
        Files.write(f.toPath(), contents.getBytes("UTF-8"));
        return f;
    }

    private File archive() throws IOException {
        File file = new File(temp.getRoot(), "target.zip");
        try (ZipFile zip = new ZipFile(file)) {
            zip.addFile(source("old", "previous"));
        }
        return file;
    }

    private ZipMoveCommit batch(File target) throws Exception {
        ZipMoveCommit batch = new ZipMoveCommit(target, temp.getRoot(), () -> enabled);
        batch.prepare(SyncThreadCopyFile.local(null, target, false), (n, size) -> {});
        return batch;
    }

    private void add(ZipMoveCommit batch, File file, String name) throws Exception {
        batch.queue(file, name, () -> events.add("copy " + name), () -> events.add("move " + name));
        try (ZipFile zip = new ZipFile(batch.work, password)) {
            ZipParameters params = new ZipParameters();
            params.setFileNameInZip(name);
            params.setEncryptFiles(true);
            params.setEncryptionMethod(EncryptionMethod.AES);
            zip.addFile(file, params);
        }
    }

    private void finish(ZipMoveCommit batch, TransferCommit.LocalFiles files, boolean copy) throws Exception {
        batch.finish(password, verify -> batch.publish(files, copy, stage -> {
            if (!stage.renameTo(files.file(stage.getName()))) throw new IOException();
        }, (n, size) -> {}, verify));
    }

    private TransferCommit.LocalFiles files() {
        return new TransferCommit.LocalFiles(temp.getRoot());
    }

    @Test public void absoluteZipHeaderCannotRetireLocalSlot() throws Exception {
        String path = "/storage/emulated/0/DCIM/Photo (1).jpg";
        File target = temp.newFile("absolute.zip");
        try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new FileOutputStream(target))) {
            out.putNextEntry(new java.util.zip.ZipEntry(path));
            out.write(1);
        }
        try (ZipFile zip = new ZipFile(target)) {
            String raw = zip.getFileHeaders().get(0).getFileName();
            assertEquals(path, raw);
            assertThrows(StorageBoundary.Invalid.class, () -> SyncThreadSyncZip.mirrorEntry(raw));
            assertEquals(path.substring(1), SyncThreadSyncZip.mirrorEntry(path.substring(1)));
        }
    }

    @Test public void zipTimestampMustComeFromTheExactNumberedEntry() throws Exception {
        String other = "DCIM/Photo (1).jpg", requested = "DCIM/photo (1).jpg";
        File target = new File(temp.getRoot(), "case.zip");
        try (ZipFile zip = new ZipFile(target)) {
            ZipParameters params = new ZipParameters();
            params.setFileNameInZip(other);
            zip.addFile(source("photo.jpg", "unrelated"), params);
        }
        try (ZipFile zip = new ZipFile(target)) {
            net.lingala.zip4j.model.FileHeader header = zip.getFileHeader(other);
            assertEquals(other, header.getFileName());
            assertTrue(SyncThreadSyncZip.entryTime(other, header) > 0);
            assertEquals(0, SyncThreadSyncZip.entryTime(requested, header));
            assertEquals(0, SyncThreadSyncZip.entryTime(requested, null));
            assertNull(SyncThreadSyncZip.newZipAdapter(null, null, zip).probe(requested));
            assertEquals(SyncThreadSyncZip.entryTime(other, header),
                    SyncThreadSyncZip.newZipAdapter(null, null, zip).probe("/" + other).modified);
        }
    }

    @Test public void replacingNestedNumberedEntryDoesNotAppendOrRemoveADifferentSibling() throws Exception {
        File dir = temp.newFolder("DCIM");
        File master = new File(dir, "photo.jpg");
        File target = new File(temp.getRoot(), "target.zip");
        ZipParameters params = new ZipParameters();
        params.setDefaultFolderPath(temp.getRoot().getPath());
        String slot = "DCIM/photo (1).jpg";
        String other = "DCIM/" + slot;
        String[] entries = {other, slot, slot};
        String[] contents = {"sibling", "old", "updated copy"};
        for (int i = 0; i < entries.length; i++) {
            String name = entries[i];
            Files.write(master.toPath(), contents[i].getBytes("UTF-8"));
            try (ZipFile zip = new ZipFile(target)) {
                zip.addFile(master, SyncThreadSyncZip.entryParameters(params, name));
            }
        }
        try (ZipFile zip = new ZipFile(target)) {
            assertEquals(2, zip.getFileHeaders().size());
            for (int i : new int[]{0, 2}) {
                assertNotNull(zip.getFileHeader(entries[i]));
                try (java.io.InputStream in = zip.getInputStream(zip.getFileHeader(entries[i]))) {
                    assertArrayEquals(contents[i].getBytes("UTF-8"), in.readAllBytes());
                }
            }
        }
        assertEquals(temp.getRoot().getPath(), params.getDefaultFolderPath());
    }

    @Test public void stagedCopyBookkeepingWaitsForVerifiedCopyBack() throws Exception {
        File target = archive();
        try (ZipMoveCommit batch = batch(target)) {
            batch.modified();
            batch.afterPublication(() -> events.add("unpublished"));
            assertThrows(IOException.class, () -> batch.finish(null, verify -> { throw new IOException(); }));
        }
        assertTrue(events.isEmpty());
        try (ZipMoveCommit batch = batch(target)) {
            batch.modified();
            batch.afterPublication(() -> events.add("published"));
            assertTrue(events.isEmpty());
            finish(batch, files(), true);
        }
        assertEquals(java.util.Collections.singletonList("published"), events);
    }

    @Test public void laterZipAddFailureLeavesPreviousAndAllOriginals() throws Exception {
        File target = archive(), a = source("a", "one"), b = source("b", "two");
        byte[] old = Files.readAllBytes(target.toPath());
        File sentinel = source("zip_work_file.zip", "unowned");
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            add(batch, b, "b");
            File bad = source("bad", "later entry");
            batch.queue(bad, "bad", () -> fail(), () -> fail());
            try (ZipFile zip = new ZipFile(batch.work)) {
                ZipParameters encrypted = new ZipParameters();
                encrypted.setEncryptFiles(true);
                encrypted.setEncryptionMethod(EncryptionMethod.AES);
                // No password on this handle. Zip4j itself must reject the third add.
                assertThrows(net.lingala.zip4j.exception.ZipException.class, () -> zip.addFile(bad, encrypted));
            }
            assertTrue(bad.exists());
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && b.exists() && events.isEmpty());
        assertEquals(7, sentinel.length());
        assertEquals(6, temp.getRoot().list().length);
    }

    @Test public void deniedRenameThenFreshRetryReopensEncryptedNumberedEntry() throws Exception {
        File target = archive(), a = source("a", "one"), b = source("b", "two");
        byte[] old = Files.readAllBytes(target.toPath());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "old (1)");
            add(batch, b, "b");
            assertThrows(IOException.class, () -> finish(batch, new TransferCommit.LocalFiles(temp.getRoot()) {
                @Override public boolean rename(String from, String to) throws IOException {
                    return !from.endsWith(".tmp") && super.rename(from, to);
                }
            }, false));
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && b.exists() && events.isEmpty());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "old (1)");
            add(batch, b, "b");
            finish(batch, files(), false);
        }
        assertFalse(a.exists() || b.exists());
        assertEquals(java.util.Arrays.asList("copy old (1)", "copy b", "move old (1)", "move b"), events);
        try (ZipFile zip = new ZipFile(target, password)) {
            assertEquals(3, zip.getFileHeaders().size());
            assertArrayEquals("one".getBytes("UTF-8"), zip.getInputStream(zip.getFileHeader("old (1)")).readAllBytes());
            assertArrayEquals("previous".getBytes("UTF-8"), zip.getInputStream(zip.getFileHeader("old")).readAllBytes());
        }
        assertEquals(2, temp.getRoot().list().length);
    }

    @Test public void unchangedOnlyRequiresExistingBytesAndNoPublication() throws Exception {
        File target = archive(), original = new File(temp.getRoot(), "old");
        try (ZipMoveCommit batch = batch(target)) {
            batch.queue(original, "old", null, () -> events.add("move"));
            batch.finish(null, verify -> fail("unchanged archive must not be rewritten"));
        }
        assertEquals(java.util.Arrays.asList("move"), events);
        assertFalse(original.exists());
    }

    @Test public void unchangedSameLengthButDifferentContentsNeverAuthorizesDeletion() throws Exception {
        File target = archive(), original = source("different", "mismatch");
        try (ZipMoveCommit batch = batch(target)) {
            batch.queue(original, "old", null, () -> fail());
            assertThrows(IOException.class, () -> batch.finish(null, verify -> fail()));
        }
        assertTrue(original.exists());
    }

    @Test public void changedLastSourceBlocksEntireCleanupEvenWithSameSizeAndTime() throws Exception {
        File target = archive(), a = source("a", "one"), b = source("b", "two");
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            add(batch, b, "b");
            long time = b.lastModified();
            Files.write(b.toPath(), "new".getBytes("UTF-8"));
            assertTrue(b.setLastModified(time));
            assertThrows(IOException.class, () -> finish(batch, files(), false));
        }
        assertTrue(a.exists() && b.exists() && events.isEmpty());
    }

    @Test public void cancellationDuringPublicationRollsBack() throws Exception {
        File target = archive(), a = source("a", "one");
        byte[] old = Files.readAllBytes(target.toPath());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            assertThrows(IOException.class, () -> finish(batch, new TransferCommit.LocalFiles(temp.getRoot()) {
                @Override public boolean rename(String from, String to) throws IOException {
                    if (to.equals(target.getName())) enabled = false;
                    return super.rename(from, to);
                }
            }, true));
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && events.isEmpty());
    }

    @Test public void closeFailureDoesNotPublishOrMove() throws Exception {
        File target = archive(), a = source("a", "one");
        byte[] old = Files.readAllBytes(target.toPath());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            assertThrows(IOException.class, () -> finish(batch, new TransferCommit.LocalFiles(temp.getRoot()) {
                @Override public OutputStream open(String name) throws IOException {
                    return new FilterOutputStream(super.open(name)) {
                        @Override public void close() throws IOException {
                            super.close();
                            throw new IOException("close");
                        }
                    };
                }
            }, true));
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && events.isEmpty());
        assertEquals(3, temp.getRoot().list().length);
    }

    @Test public void recheckAtDeleteAndStopOnCancellation() throws Exception {
        File target = archive(), a = source("a", "one");
        try (ZipMoveCommit batch = batch(target)) {
            batch.queue(a, "a", () -> enabled = false, () -> fail());
            try (ZipFile zip = new ZipFile(batch.work)) { zip.addFile(a); }
            assertThrows(IOException.class, () -> finish(batch, files(), true));
        }
        assertTrue(a.exists());
        try (ZipFile zip = new ZipFile(target)) { assertNotNull(zip.getFileHeader("a")); }
    }

    @Test public void lostFinalArchiveAfterPublicationStopsCleanup() throws Exception {
        File target = archive(), a = source("a", "one");
        try (ZipMoveCommit batch = batch(target)) {
            batch.queue(a, "a", () -> assertTrue(target.delete()), () -> fail("reported lost file as moved"));
            try (ZipFile zip = new ZipFile(batch.work)) { zip.addFile(a); }
            assertThrows(IOException.class, () -> finish(batch, files(), false));
        }
        assertTrue(a.exists());
    }

    @Test public void changedAfterPublicationIsNeverRemoved() throws Exception {
        File target = archive(), a = source("a", "one");
        try (ZipMoveCommit batch = batch(target)) {
            batch.queue(a, "a", () -> assertTrue(a.setLastModified(1000000)), () -> fail());
            try (ZipFile zip = new ZipFile(batch.work)) { zip.addFile(a); }
            assertThrows(IOException.class, () -> finish(batch, files(), false));
        }
        assertTrue(a.exists());
    }

    @Test public void failedMoveToSiblingDoesNotTouchPreviousOrCount() throws Exception {
        File target = archive(), a = source("a", "one");
        byte[] old = Files.readAllBytes(target.toPath());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            assertThrows(IOException.class, () -> batch.finish(password, verify ->
                    batch.publish(files(), false, stage -> { throw new IOException("provider"); },
                            (n, size) -> {}, verify)));
            assertTrue(batch.work.isFile());
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && events.isEmpty());
    }

    @Test public void missingEntryAfterTwoAddsRollsBackBeforeAnyDeletion() throws Exception {
        File target = archive(), a = source("a", "one"), b = source("b", "two");
        byte[] old = Files.readAllBytes(target.toPath());
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            add(batch, b, "b");
            try (ZipFile zip = new ZipFile(batch.work, password)) { zip.removeFile("b"); }
            assertThrows(IOException.class, () -> finish(batch, files(), true));
        }
        assertArrayEquals(old, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && b.exists() && events.isEmpty());
    }

    @Test public void concurrentReplacementDuringCopyBackSurvives() throws Exception {
        File target = archive(), a = source("a", "one");
        byte[] other = "concurrent writer".getBytes("UTF-8");
        try (ZipMoveCommit batch = batch(target)) {
            add(batch, a, "a");
            assertThrows(IOException.class, () -> batch.finish(password, verify ->
                    batch.publish(files(), true, stage -> fail(), (n, size) -> {
                        try {
                            Files.write(target.toPath(), other);
                        } catch (IOException e) {
                            throw new AssertionError(e);
                        }
                    }, verify)));
        }
        assertArrayEquals(other, Files.readAllBytes(target.toPath()));
        assertTrue(a.exists() && events.isEmpty());
        assertEquals(3, temp.getRoot().list().length);
    }

    @Test public void lostOwnershipDuringVerificationPreservesCompetingTargetAndBackup() throws Exception {
        File target = archive(), a = source("a", "one");
        byte[] old = Files.readAllBytes(target.toPath()), other = "competing".getBytes("UTF-8");
        boolean[] replaced = {false};
        try (ZipMoveCommit batch = new ZipMoveCommit(target, temp.getRoot(), () -> {
            if (!replaced[0] && target.length() > old.length) {
                try {
                    Files.write(target.toPath(), other);
                    replaced[0] = true;
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
            return true;
        })) {
            batch.prepare(SyncThreadCopyFile.local(null, target, false), (n, size) -> {});
            add(batch, a, "a");
            assertThrows(IOException.class, () -> finish(batch, files(), false));
        }
        assertTrue(replaced[0]);
        assertArrayEquals(other, Files.readAllBytes(target.toPath()));
        File[] backups = temp.getRoot().listFiles(f -> f.getName().endsWith(".bak"));
        assertEquals(1, backups.length);
        assertArrayEquals(old, Files.readAllBytes(backups[0].toPath()));
        assertTrue(a.exists() && events.isEmpty());
    }
}
