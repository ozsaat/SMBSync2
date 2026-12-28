package com.sentaroh.smbsync2.sync;

import com.sentaroh.jcifs.JcifsException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/** One ordinary copy attempt. Only a nonnegative return authorizes MOVE and accounting. */
final class TransferCommit {
    static final long UNKNOWN = -1;
    static final long CANCELLED = -1;

    static final class Stamp {
        final long size, modified;

        Stamp(long size, long modified) {
            this.size = size;
            this.modified = modified;
        }

        void verify(Stamp after, long bytes) throws IOException {
            if ((size != UNKNOWN && size != bytes) || (after.size != UNKNOWN && after.size != bytes))
                throw new IOException(size + " → " + bytes + " → " + after.size);
            if (modified != after.modified) throw new IOException(modified + " → " + after.modified);
        }
    }

    interface Source {
        Stamp stat() throws IOException, JcifsException;
        InputStream open() throws IOException, JcifsException;
        void remove() throws IOException, JcifsException;
    }

    interface Control { boolean enabled(); }
    interface Verification {
        default void beforeReplace() throws IOException, JcifsException {}
        void check() throws IOException, JcifsException;
        default void beforeRollback() throws IOException {}
    }
    interface Progress { void report(long bytes, long size); }

    // All names are siblings. openNew must acquire a new file or fail without claiming ownership.
    interface Files {
        boolean exists(String name) throws IOException, JcifsException;
        OutputStream openNew(String name) throws IOException, JcifsException;
        OutputStream open(String name) throws IOException, JcifsException;
        void prepare(String name, long modified) throws IOException, JcifsException;
        long length(String name) throws IOException, JcifsException;
        boolean rename(String from, String to) throws IOException, JcifsException;
        void remove(String name) throws IOException, JcifsException;
    }

    static class LocalFiles implements Files {
        final File dir;

        LocalFiles(File dir) { this.dir = dir; }
        File file(String name) { return new File(dir, name); }

        @Override public boolean exists(String name) throws IOException {
            File f = file(name);
            if (!f.exists()) return false;
            if (!f.isFile()) throw new IOException(name);
            return true;
        }

        @Override public OutputStream openNew(String name) throws IOException {
            create(name);
            try {
                return require(open(name));
            } catch (IOException | RuntimeException failure) {
                try {
                    remove(name);
                } catch (IOException | RuntimeException cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }

        void create(String name) throws IOException {
            if (!file(name).createNewFile()) throw new IOException(name);
        }

        @Override public OutputStream open(String name) throws IOException {
            return new FileOutputStream(file(name));
        }

        @Override public void prepare(String name, long modified) throws IOException {}

        @Override public long length(String name) throws IOException {
            if (!exists(name)) throw new IOException(name);
            return file(name).length();
        }

        @Override public boolean rename(String from, String to) throws IOException {
            return !exists(to) && file(from).renameTo(file(to));
        }

        @Override public void remove(String name) throws IOException {
            if (!exists(name) || !file(name).delete()) throw new IOException(name);
        }
    }

    private static String sibling(String suffix) {
        return ".smbsync2-" + UUID.randomUUID() + suffix;
    }

    private static final class Stage implements AutoCloseable {
        final Files files;
        final String name;
        boolean owned;

        Stage(Files files, String target, boolean direct) {
            this.files = files;
            name = direct ? target : sibling(".tmp");
        }

        OutputStream open(boolean direct, boolean replace) throws IOException, JcifsException {
            if (direct && replace && files.exists(name)) return require(files.open(name));
            OutputStream stream = require(files.openNew(name));
            owned = !direct;
            return stream;
        }

        @Override public void close() throws IOException, JcifsException {
            if (owned) files.remove(name);
        }
    }

    static long copy(Source source, Stamp initial, Files files, String target, boolean direct, boolean replace,
                     int bufferSize, Control control, Progress progress) throws IOException, JcifsException {
        return copy(source, initial, files, target, direct, replace, bufferSize, control, progress, () -> {});
    }

    static long copy(Source source, Stamp initial, Files files, String target, boolean direct, boolean replace,
                     int bufferSize, Control control, Progress progress, Verification verify) throws IOException, JcifsException {
        if (!control.enabled()) return CANCELLED;

        try (Stage stage = new Stage(files, target, direct)) {
            long bytes = 0;
            try (InputStream in = require(source.open());
                 OutputStream out = control.enabled() ? stage.open(direct, replace) : null) {
                if (out == null) return CANCELLED;
                byte[] buffer = new byte[bufferSize];
                while (control.enabled()) {
                    int n = in.read(buffer);
                    if (!control.enabled()) return CANCELLED;
                    if (n == -1) break;
                    if (n <= 0 || initial.size != UNKNOWN && n > initial.size - bytes)
                        throw new IOException((bytes + n) + "/" + initial.size);
                    out.write(buffer, 0, n);
                    bytes += n;
                    progress.report(bytes, initial.size);
                }
                if (!control.enabled()) return CANCELLED;
                out.flush();
            }
            if (!control.enabled()) return CANCELLED;
            initial.verify(source.stat(), bytes);
            files.prepare(stage.name, initial.modified);
            verifyLength(files, stage.name, bytes);
            if (!control.enabled()) return CANCELLED;
            if (direct) {
                initial.verify(source.stat(), bytes);
                return control.enabled() ? bytes : CANCELLED;
            }
            try {
                long transferred = bytes;
                return publish(stage, target, replace, bytes, control, verify,
                        () -> initial.verify(source.stat(), transferred));
            } catch (JcifsException e) {
                // A lost rename response may mean the server already published.
                // Never retry an ambiguous commit as a fresh transfer.
                throw new IOException(target, e);
            }
        }
    }

    static boolean finishMove(Source source, Stamp initial, long bytes, Control control)
            throws IOException, JcifsException {
        if (bytes < 0 || !control.enabled()) return false;
        initial.verify(source.stat(), bytes);
        if (!control.enabled()) return false;
        source.remove();
        return true;
    }

    private static <T> T require(T stream) throws IOException {
        if (stream == null) throw new IOException("InputStream/OutputStream = null");
        return stream;
    }

    private static void verifyLength(Files files, String name, long bytes) throws IOException, JcifsException {
        long actual = files.length(name);
        if (actual != bytes) throw new IOException(name + ": " + actual + "/" + bytes);
    }

    private static void move(Files files, String from, String to) throws IOException, JcifsException {
        if (files.exists(to) || !files.rename(from, to)) throw new IOException(from + " → " + to);
    }

    // ZIP can hand us a closed, owned sibling after a same-volume move.
    static long publishPrepared(Files files, String sibling, String target, boolean replace, long bytes,
                                Control control, Verification verify) throws IOException, JcifsException {
        try (Stage stage = new Stage(files, sibling, true)) {
            stage.owned = true;
            verifyLength(files, sibling, bytes);
            return publish(stage, target, replace, bytes, control, verify, () -> {});
        }
    }

    private static long publish(Stage stage, String target, boolean replace, long bytes,
                                Control control, Verification verify, Verification checkSource) throws IOException, JcifsException {
        Files files = stage.files;
        verify.beforeReplace();
        String backup = null;
        if (files.exists(target)) {
            if (!control.enabled()) return CANCELLED;
            if (!replace) throw new IOException(target);
            backup = sibling(".bak");
            move(files, target, backup);
        }
        boolean committed = false;
        try {
            if (!control.enabled()) return CANCELLED;
            move(files, stage.name, target);
            stage.owned = false;
            verifyLength(files, target, bytes);
            checkSource.check();
            verify.check();
            if (!control.enabled()) return CANCELLED;
            committed = true;
        } finally {
            if (!committed) {
                // Never remove a competing file on a failed or ambiguous rename.
                try {
                    if (!stage.owned) {
                        verify.beforeRollback();
                        move(files, target, stage.name);
                        stage.owned = true;
                    }
                    if (backup != null) move(files, backup, target);
                } catch (IOException | JcifsException | RuntimeException rollback) {
                    throw new IOException(backup == null ? target : backup, rollback);
                }
            }
        }
        if (backup != null) files.remove(backup);
        return bytes;
    }
}
