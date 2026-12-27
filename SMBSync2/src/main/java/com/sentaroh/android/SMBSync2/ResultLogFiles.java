package com.sentaroh.android.SMBSync2;

import android.content.Context;
import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructStat;

import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStream;

/** Android checks at the point of use, including links that canonical paths cannot detect. */
final class ResultLogFiles {
    private ResultLogFiles() {}

    private static ParcelFileDescriptor openChecked(String path, String expected, boolean directory)
            throws IOException, ErrnoException {
        FileDescriptor fd = Os.open(path, OsConstants.O_RDONLY | OsConstants.O_NOFOLLOW
                | OsConstants.O_NONBLOCK, 0);
        try {
            StructStat stat = Os.fstat(fd);
            if (directory ? !OsConstants.S_ISDIR(stat.st_mode)
                    : !OsConstants.S_ISREG(stat.st_mode) || stat.st_nlink != 1) {
                throw new IOException("Unexpected result log file type or link count");
            }
            ParcelFileDescriptor handle = ParcelFileDescriptor.dup(fd);
            try {
                if (!expected.equals(Os.readlink(fdPath(handle)))) throw new IOException("Result log path changed");
                return handle;
            } catch (IOException | ErrnoException | RuntimeException e) {
                handle.close();
                throw e;
            }
        } finally {
            Os.close(fd);
        }
    }

    private static String fdPath(ParcelFileDescriptor handle) {
        return "/proc/self/fd/" + handle.getFd();
    }

    static ResultLogPolicy policy(Context context, String managementDir) {
        return new ResultLogPolicy(managementDir, context.getApplicationInfo().dataDir);
    }

    static InputStream open(Context context, String managementDir, String path) throws IOException {
        File file = policy(context, managementDir).ownedFile(path);
        if (file == null) throw new IOException("Unavailable result log");
        try {
            return new ParcelFileDescriptor.AutoCloseInputStream(openChecked(file.getPath(), file.getPath(), false));
        } catch (ErrnoException e) {
            throw new IOException(e);
        }
    }

    static boolean delete(Context context, String managementDir, String path) {
        File file = policy(context, managementDir).ownedFile(path);
        if (file == null) return false;
        // Pin the directory across validation and removal. A swapped parent must
        // never redirect cleanup. Android's public Os API has no unlinkat.
        try (ParcelFileDescriptor parent = openChecked(file.getParent(), file.getParent(), true)) {
            String child = fdPath(parent) + "/" + file.getName();
            try (ParcelFileDescriptor log = openChecked(child, file.getPath(), false)) {
                StructStat opened = Os.fstat(log.getFileDescriptor());
                StructStat current = Os.lstat(child);
                if (current.st_dev != opened.st_dev || current.st_ino != opened.st_ino || current.st_nlink != 1) {
                    return false;
                }
                Os.remove(child);
                return true;
            }
        } catch (IOException | ErrnoException | SecurityException unavailable) {
            return false;
        }
    }
}
