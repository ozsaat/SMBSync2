package com.sentaroh.android.SMBSync2;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;

/** Same-directory POSIX operations on app-private files only (API 21+). */
final class AndroidProfileIO implements ProfileCommit.IO {
    @Override public FileOutputStream open(File file) throws IOException {
        return new FileOutputStream(file);
    }

    @Override public void rename(File stage, File target) throws IOException {
        try {
            Os.rename(stage.getPath(), target.getPath());
        } catch (ErrnoException error) {
            throw new IOException(error);
        }
    }

    @Override public void syncDirectory(File root) throws IOException {
        try {
            FileDescriptor fd = Os.open(root.getPath(), OsConstants.O_RDONLY, 0);
            try {
                Os.fsync(fd);
            } finally {
                Os.close(fd);
            }
        } catch (ErrnoException error) {
            throw new IOException(error);
        }
    }
}
