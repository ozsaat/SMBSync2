package com.sentaroh.smbsync2.sync;

import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.smbsync2.sync.TransferCommit.Stamp;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.FileHeader;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;

/** One ZIP traversal. Nothing in the queue authorizes deletion until finish returns from publication. */
final class ZipMoveCommit implements AutoCloseable {
    interface MoveStage { void move(File stage) throws IOException; }
    interface Publisher {
        void publish(TransferCommit.Verification verify) throws IOException, JcifsException;
    }

    private final class Entry {
        final File file;
        final String name;
        final Stamp stamp;
        final byte[] digest;
        final Runnable copied, moved;

        Entry(File file, String name, Runnable copied, Runnable moved) throws IOException {
            this.file = file;
            this.name = name;
            this.copied = copied;
            this.moved = moved;
            stamp = stat(file);
            digest = hash(new FileInputStream(file), stamp.size);
            stamp.verify(stat(file), stamp.size);
        }

        void checkSource() throws IOException {
            stamp.verify(stat(file), stamp.size);
            if (!Arrays.equals(digest, hash(new FileInputStream(file), stamp.size)))
                throw new IOException(file.getPath());
            stamp.verify(stat(file), stamp.size);
        }

        void checkEntry(ZipFile zip) throws IOException {
            FileHeader header = zip.getFileHeader(name);
            if (header == null || header.isDirectory() || !name.equals(header.getFileName())
                    || header.getUncompressedSize() != stamp.size
                    || !Arrays.equals(digest, hash(zip.getInputStream(header), stamp.size)))
                throw new IOException(name);
        }
    }

    final File target, work;
    private final TransferCommit.Control control;
    private final ArrayList<Entry> entries = new ArrayList<>();
    private final byte[] buffer = new byte[128 * 1024];
    private Stamp previous;
    private TransferCommit.Source original;
    private boolean modified;
    private final ArrayList<Runnable> bookkeeping = new ArrayList<>();

    ZipMoveCommit(File target, File scratch, TransferCommit.Control control) throws IOException {
        this.target = target;
        this.control = control;
        String id = ".smbsync2-" + UUID.randomUUID();
        File dir = new File(scratch, id);
        if (!dir.mkdir()) throw new IOException(dir.getPath());
        work = new File(dir, id + ".tmp");
    }

    void prepare(TransferCommit.Source existing, TransferCommit.Progress progress) throws IOException, JcifsException {
        checkEnabled();
        if (!target.exists()) return;
        original = existing;
        previous = existing.stat();
        long bytes = TransferCommit.copy(existing, previous, new TransferCommit.LocalFiles(work.getParentFile()),
                work.getName(), true, false, buffer.length, control, progress);
        checkEnabled();
        if (bytes <= 0) throw new IOException(target.getPath());
    }

    void queue(File file, String name, Runnable copied, Runnable moved) throws IOException {
        entries.add(new Entry(file, name, copied, moved));
        if (copied != null) modified = true;
    }

    // COPY and MIRROR also use the work ZIP on SAF. Do not let changes
    // to that temporary archive confer or revoke slot ownership.
    void afterPublication(Runnable action) { bookkeeping.add(action); }

    void modified() { modified = true; }

    void publish(TransferCommit.LocalFiles files, boolean copy, MoveStage move, TransferCommit.Progress progress,
                 TransferCommit.Verification verify) throws IOException, JcifsException {
        checkEnabled();
        Stamp closed = stat(work);
        long result;
        if (copy) {
            result = TransferCommit.copy(SyncThreadCopyFile.local(null, work, false), closed, files,
                    target.getName(), false, previous != null, buffer.length, control, progress, verify);
        } else {
            if (files.exists(work.getName())) throw new IOException(work.getName());
            move.move(work);
            result = TransferCommit.publishPrepared(files, work.getName(), target.getName(), previous != null,
                    closed.size, control, verify);
        }
        if (result == TransferCommit.CANCELLED) throw new InterruptedIOException();
    }

    private final class ReadBack implements TransferCommit.Verification {
        private final char[] password;
        private Stamp opened;

        ReadBack(char[] password) { this.password = password; }

        @Override public void beforeReplace() throws IOException, JcifsException {
            // The SAF copy may have taken minutes. Recheck after staging, just
            // before moving the current target aside, using the original provider.
            if (previous != null) previous.verify(original.stat(), previous.size);
        }

        @Override public void beforeRollback() throws IOException {
            // A different writer may now own the name. Leave both it and the
            // backup in place if we cannot identify the file we reopened.
            if (opened == null) throw new IOException(target.getPath());
            opened.verify(stat(target), opened.size);
        }

        @Override public void check() throws IOException {
            // Reopen by the published path while rollback is still possible. Compare even
            // "unchanged" entries: time/size policy alone cannot authorize destruction.
            opened = stat(target);
            try (ZipFile zip = new ZipFile(target, password)) {
                if (!target.isFile() || zip.isSplitArchive()) throw new IOException(target.getPath());
                zip.getFileHeaders();
                for (Entry entry : entries) entry.checkEntry(zip);
            }
            // Check the whole batch before the first irreversible operation, then each
            // file again at its turn. A later change must never authorize a stale delete.
            for (Entry entry : entries) entry.checkSource();
            opened.verify(stat(target), opened.size);
        }
    }

    void finish(char[] password, Publisher publisher) throws IOException, JcifsException {
        checkEnabled();
        if (!modified && entries.isEmpty()) return;
        ReadBack verify = new ReadBack(password);
        if (modified) publisher.publish(verify);
        else verify.check();
        Stamp published = verify.opened;
        if (published == null) throw new IOException(target.getPath());
        for (Runnable action : bookkeeping) action.run();
        for (Entry entry : entries) if (entry.copied != null) entry.copied.run();
        for (Entry entry : entries) {
            checkEnabled();
            entry.checkSource();
            published.verify(stat(target), published.size);
            checkEnabled();
            if (!entry.file.delete()) throw new IOException(entry.file.getPath());
            entry.moved.run();
        }
    }

    private static Stamp stat(File file) throws IOException {
        if (!file.isFile() || !file.getCanonicalFile().equals(file.getAbsoluteFile()))
            throw new IOException(file.getPath());
        return new Stamp(file.length(), file.lastModified());
    }

    private void checkEnabled() throws InterruptedIOException {
        if (!control.enabled()) throw new InterruptedIOException();
    }

    // Bound read-back by the selected source length. Never materialize an entry on disk.
    private byte[] hash(InputStream stream, long expected) throws IOException {
        try (InputStream in = stream) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long remaining = expected;
            while (true) {
                checkEnabled();
                int n = in.read(buffer);
                if (n == -1) break;
                if (n <= 0 || n > remaining) throw new IOException(String.valueOf(expected));
                remaining -= n;
                digest.update(buffer, 0, n);
            }
            if (remaining != 0) throw new IOException(String.valueOf(remaining));
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    @Override public void close() throws IOException {
        if (work.exists() && !work.delete()) throw new IOException(work.getPath());
        if (!work.getParentFile().delete()) throw new IOException(work.getParent());
    }
}
