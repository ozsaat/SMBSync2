package com.sentaroh.smbsync2.sync;

import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.smbsync2.sync.TransferCommit.Stamp;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class ArchiveCommitTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private final byte[] photo = {1, 2, 3, 4, 5};
    private File source, dir, target;
    private Stamp listed;
    private boolean enabled = true;
    private int copies, deletes, publishedStats;
    private long bytes;
    private String fault = "";

    @Before public void setup() throws Exception {
        source = temp.newFile("photo.jpg");
        Files.write(source.toPath(), photo);
        listed = new Stamp(source.length(), source.lastModified());
        dir = temp.newFolder();
        target = new File(dir, source.getName());
    }

    private boolean archive(boolean direct) throws Exception {
        TransferCommit.Source input = new TransferCommit.Source() {
            @Override public Stamp stat() throws IOException {
                if (target.exists()) publishedStats++;
                if ("before delete".equals(fault) && publishedStats == 2)
                    Files.write(source.toPath(), new byte[]{6, 7});
                if ("late change".equals(fault) && target.exists()) {
                    assertTrue(source.setLastModified(listed.modified + 6000));
                }
                return new Stamp(source.length(), source.lastModified());
            }

            @Override public InputStream open() throws IOException {
                return new FileInputStream(source);
            }

            @Override public void remove() throws IOException, JcifsException {
                assertArrayEquals(photo, Files.readAllBytes(target.toPath()));
                if ("delete".equals(fault)) throw new IOException("refused");
                if ("lost delete response".equals(fault)) throw new JcifsException("offline");
                Files.delete(source.toPath());
            }
        };
        TransferCommit.LocalFiles files = new TransferCommit.LocalFiles(dir) {
            @Override public OutputStream open(String name) throws IOException {
                if ("null stream".equals(fault)) return null;
                return super.open(name);
            }

            @Override public boolean rename(String from, String to) throws IOException {
                if ("rename".equals(fault)) return false;
                if ("provider".equals(fault)) throw new SecurityException();
                boolean moved = super.rename(from, to);
                if ("short".equals(fault) && target.exists()) Files.write(target.toPath(), new byte[0]);
                return moved;
            }
        };
        return ArchiveCommit.move(input, listed, files, target.getName(), direct, 2, () -> enabled,
                (count, total) -> { if ("cancel".equals(fault)) enabled = false; },
                (size, deleted) -> {
                    copies++;
                    bytes += size;
                    if (deleted) deletes++;
                });
    }

    private void unpublished() throws Exception {
        assertArrayEquals(photo, Files.readAllBytes(source.toPath()));
        assertEquals(0, copies);
        assertEquals(0, deletes);
        assertEquals(0, bytes);
        assertEquals(0, dir.list().length);
    }

    @Test public void falseRenameAndShortPublicationNeverAuthorizeDeletion() throws Exception {
        for (String failure : new String[]{"rename", "short"}) {
            fault = failure;
            assertThrows(IOException.class, () -> archive(false));
            unpublished();
        }
    }

    @Test public void providerRefusesOrReturnsNoStream() throws Exception {
        fault = "provider";
        assertThrows(IOException.class, () -> archive(false));
        unpublished();
        fault = "null stream";
        assertThrows(IOException.class, () -> archive(false));
        unpublished();
    }

    @Test public void disconnectedShareCannotConfirmPublication() throws Exception {
        TransferCommit.Files share = new TransferCommit.Files() {
            final TransferCommit.LocalFiles disk = new TransferCommit.LocalFiles(dir);
            public boolean exists(String name) throws IOException { return disk.exists(name); }
            public OutputStream openNew(String name) throws IOException { return disk.openNew(name); }
            public OutputStream open(String name) { throw new AssertionError(); }
            public void prepare(String name, long modified) {}
            public long length(String name) throws IOException { return disk.length(name); }
            public void remove(String name) throws IOException { disk.remove(name); }
            public boolean rename(String from, String to) throws JcifsException {
                throw new JcifsException("disconnected");
            }
        };
        assertThrows(IOException.class, () -> ArchiveCommit.move(SyncThreadCopyFile.local(null, source, false, false),
                listed, share, target.getName(), false, 2, () -> true, (n, size) -> {},
                (n, deleted) -> fail("unconfirmed publish")));
        unpublished();
    }

    @Test public void canceledCopyCleansOnlyOwnedStage() throws Exception {
        fault = "cancel";
        assertFalse(archive(false));
        unpublished();
    }

    @Test public void changedSinceSelectionOrDuringPublishIsRetained() throws Exception {
        assertTrue(source.setLastModified(listed.modified + 6000));
        assertThrows(IOException.class, () -> archive(false));
        unpublished();
        assertTrue(source.setLastModified(listed.modified));
        fault = "late change";
        assertThrows(IOException.class, () -> archive(false));
        unpublished();
    }

    @Test public void changeAfterPublicationIsCaughtAtTheFinalDeleteCheck() throws Exception {
        fault = "before delete";
        assertThrows(ArchiveCommit.Retained.class, () -> archive(false));
        assertArrayEquals(new byte[]{6, 7}, Files.readAllBytes(source.toPath()));
        assertArrayEquals(photo, Files.readAllBytes(target.toPath()));
        assertEquals(1, copies);
        assertEquals(0, deletes);
        assertEquals(photo.length, bytes);
    }

    @Test public void failedSourceDeletionCountsOnlyThePublishedCopy() throws Exception {
        for (String failure : new String[]{"delete", "lost delete response"}) {
            fault = failure;
            target = new File(dir, failure + ".jpg");
            assertThrows(ArchiveCommit.Retained.class, () -> archive(false));
            assertArrayEquals(photo, Files.readAllBytes(target.toPath()));
            assertArrayEquals(photo, Files.readAllBytes(source.toPath()));
            assertEquals(0, deletes);
        }
        assertEquals(2, copies);
        assertEquals(2 * photo.length, bytes);
    }

    @Test public void numberedArchiveSkipsDuplicatesAndRejectsLateCollision() throws Exception {
        byte[] old = {8, 9};
        Files.write(target.toPath(), old);
        Files.write(new File(dir, "photo_1.jpg").toPath(), old);
        String next = ArchiveCommit.availableName("photo", ".jpg", name -> new File(dir, name).exists());
        assertEquals("photo_2.jpg", next);
        target = new File(dir, next);
        Files.write(target.toPath(), old);
        for (boolean direct : new boolean[]{false, true}) {
            assertThrows(IOException.class, () -> archive(direct));
            assertArrayEquals(old, Files.readAllBytes(target.toPath()));
            assertArrayEquals(photo, Files.readAllBytes(source.toPath()));
            assertEquals(0, copies + deletes);
            assertEquals(3, dir.list().length);
        }
    }

    @Test public void successfulPublicationPrecedesRemovalAndAccounting() throws Exception {
        assertTrue(archive(false));
        assertFalse(source.exists());
        assertArrayEquals(photo, Files.readAllBytes(target.toPath()));
        assertEquals(1, dir.list().length);
        assertEquals(1, copies);
        assertEquals(1, deletes);
        assertEquals(photo.length, bytes);
    }
}
