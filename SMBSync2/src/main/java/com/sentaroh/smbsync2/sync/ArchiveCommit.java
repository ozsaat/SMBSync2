package com.sentaroh.smbsync2.sync;

import com.sentaroh.jcifs.JcifsException;
import com.sentaroh.smbsync2.sync.TransferCommit.Stamp;

import java.io.IOException;
import java.util.Locale;

/** Archives always need a new name. A published copy and a completed move are distinct events. */
final class ArchiveCommit {
    interface Exists {
        boolean test(String name) throws IOException, JcifsException;
    }

    static String availableName(String stem, String extension, Exists exists) throws IOException, JcifsException {
        for (int i = 0; i < 100000; i++) {
            String name = stem + (i == 0 ? "" : String.format(Locale.getDefault(), "_%d", i)) + extension;
            if (!exists.test(name)) return name;
        }
        throw new IOException(stem + extension);
    }

    interface Publication {
        void record(long bytes, boolean deleted);
    }

    static final class Retained extends IOException {
        Retained(Exception cause) { super(cause); }
    }

    static boolean move(TransferCommit.Source source, Stamp listed, TransferCommit.Files files,
                        String name, boolean direct, int bufferSize, TransferCommit.Control control,
                        TransferCommit.Progress progress, Publication publication) throws IOException, JcifsException {
        if (!control.enabled()) return false;
        long bytes;
        try {
            // The retention decision and confirmation applied to the listed version.
            Stamp current = source.stat();
            listed.verify(current, current.size);
            bytes = TransferCommit.copy(source, current, files, name, direct, false, bufferSize, control, progress);
        } catch (RuntimeException e) {
            // Revoked grants and provider refusals may be unchecked.
            throw new IOException(name, e);
        }
        if (bytes == TransferCommit.CANCELLED) return false;

        boolean deleted = false;
        try {
            deleted = TransferCommit.finishMove(source, listed, bytes, control);
            return deleted;
        } catch (IOException | JcifsException | RuntimeException e) {
            // Do not retry a committed archive under the next sequence number.
            throw new Retained(e);
        } finally {
            publication.record(bytes, deleted);
        }
    }
}
