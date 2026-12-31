package com.sentaroh.android.SMBSync2;

import com.sentaroh.android.Utilities.SafManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** One staged external backup. Only verified autosaves may trigger retention. */
final class AutosaveRotation {
    private static final int LIMIT = 50;
    private static final Pattern GENERATED = Pattern.compile("autosave_[0-9]{8}_[0-9]{6}(_[0-9]{6})?\\.stf");

    enum Volume { FILE, SD, USB, MISSING }

    private static boolean under(String dir, String root) {
        return root != null && !root.isEmpty() && (dir.equals(root) || dir.startsWith(root + "/"));
    }

    static Volume volume(String dir, String primary, String sd, String usb, int sdk) {
        if (under(dir, primary)) return Volume.FILE;
        if (under(dir, SafManager.UNKNOWN_SDCARD_DIRECTORY) || under(dir, SafManager.UNKNOWN_USB_DIRECTORY)) return Volume.MISSING;
        if (under(dir, sd)) return sdk <= 29 ? Volume.SD : Volume.FILE;
        if (under(dir, usb)) return sdk <= 29 ? Volume.USB : Volume.FILE;
        return Volume.MISSING;
    }

    static final class Result {
        final File file;
        final boolean saved;
        final boolean warning;

        Result(File file, boolean saved, boolean warning) {
            this.file = file;
            this.saved = saved;
            this.warning = warning;
        }
    }

    interface Encode { void write(BufferedWriter writer) throws IOException; }
    interface Verify { void check(File published) throws IOException; }

    static class Files {
        boolean canonical(File file) throws IOException { return file.equals(file.getCanonicalFile()); }
        boolean exists(File file) throws IOException { return file.exists(); }
        boolean regular(File file) throws IOException {
            return file.isFile() && canonical(file);
        }

        File[] list(File dir) throws IOException {
            File[] files = dir.listFiles();
            if (files == null) throw new IOException();
            return files;
        }

        File stage(File dir) throws IOException {
            return File.createTempFile(".smbsync2-", ".tmp", dir);
        }

        OutputStream open(File file) throws IOException { return new FileOutputStream(file); }
        InputStream read(File file) throws IOException { return new FileInputStream(file); }
        boolean delete(File file) throws IOException { return file.delete(); }

        void move(File from, File to) throws IOException {
            // renameTo alone can silently replace a concurrent writer. Reserve
            // the name exclusively, then replace only our own empty file.
            if (!to.createNewFile()) throw new IOException();
            if (!from.renameTo(to)) {
                if (!to.delete()) throw new CleanupFailure();
                throw new IOException();
            }
        }
    }

    static final class CleanupFailure extends IOException {}

    private static boolean remove(Files io, File file) {
        try {
            return io.regular(file) && io.delete(file) && !io.exists(file);
        } catch (IOException | RuntimeException failure) {
            return false;
        }
    }

    private static void checkDigest(Files io, File file, byte[] expected) throws IOException {
        if (!io.regular(file)) throw new IOException();
        MessageDigest actual = digest();
        try (InputStream in = io.read(file)) {
            if (in == null) throw new IOException();
            byte[] buffer = new byte[8192];
            int n;
            // A valid UTF-8 profile needs at most three bytes per UTF-16 unit.
            int remaining = 3 * ProfileInput.MAX_CHARS;
            while ((n = in.read(buffer)) != -1) {
                if (n == 0 || (remaining -= n) < 0) throw new IOException();
                actual.update(buffer, 0, n);
            }
        }
        if (!Arrays.equals(expected, actual.digest())) throw new IOException();
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    // Keep the legacy name for the first save. Sort subsequent saves in
    // the same second after it, even if rotation already removed the first.
    private static File available(Files io, File requested) throws IOException {
        String base = requested.getName().replace(".stf", "");
        int next = 0;
        for (File file : io.list(requested.getParentFile())) {
            String name = file.getName();
            if (name.equals(requested.getName())) next = Math.max(next, 1);
            else if (name.startsWith(base + "_") && GENERATED.matcher(name).matches()) {
                next = Math.max(next, 1 + Integer.parseInt(name.substring(base.length() + 1, name.length() - 4)));
            }
        }
        if (next > 999999) throw new IOException();
        return next == 0 ? requested : new File(requested.getParentFile(),
                String.format(Locale.ROOT, "%s_%06d.stf", base, next));
    }

    private static boolean trim(Files io, File published) {
        try {
            File[] list = io.list(published.getParentFile());
            if (!io.regular(published)) return false;
            ArrayList<File> previous = new ArrayList<>();
            for (File file : list) {
                if (!published.equals(file) && GENERATED.matcher(file.getName()).matches() && io.regular(file))
                    previous.add(file);
            }
            Collections.sort(previous);
            for (int i = 0; i <= previous.size() - LIMIT; i++) {
                if (!io.regular(published) || !remove(io, previous.get(i))) return false;
            }
            return true;
        } catch (IOException | RuntimeException failure) {
            return false;
        }
    }

    // Called under SyncTaskUtil's profile lock, including name choice and pruning.
    static Result publish(Files io, File target, boolean rotate, boolean replace, Encode encode, Verify verify) {
        File stage = null, old = null;
        byte[] published = null;
        try {
            File dir = target.getParentFile();
            if (!io.canonical(dir)) throw new IOException();
            stage = io.stage(dir);
            if (!io.regular(stage)) throw new IOException();
            MessageDigest digest = digest();
            OutputStream out = io.open(stage);
            if (out == null) throw new IOException();
            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                    new DigestOutputStream(out, digest), StandardCharsets.UTF_8.newEncoder()))) {
                encode.write(writer);
                writer.flush();
            }
            byte[] expected = digest.digest();
            checkDigest(io, stage, expected);
            if (rotate) target = available(io, target);
            else if (replace && io.exists(target)) {
                if (!io.regular(target)) throw new IOException();
                File backup = new File(dir, ".smbsync2-" + UUID.randomUUID() + ".bak");
                io.move(target, backup);
                old = backup;
            }
            io.move(stage, target);
            stage = null;
            published = expected;
            checkDigest(io, target, expected);
            verify.check(target);
            // The importer reopened by name. Check again before losing any older copy.
            checkDigest(io, target, expected);
        } catch (IOException | RuntimeException failure) {
            boolean warning = failure instanceof CleanupFailure;
            if (stage != null && !remove(io, stage)) warning = true;
            if (published != null) {
                try {
                    // Another writer may have replaced the name during preview.
                    // Leave uncertain contents and the previous .bak untouched.
                    checkDigest(io, target, published);
                    if (!remove(io, target)) return new Result(target, false, true);
                } catch (IOException | RuntimeException uncertain) {
                    return new Result(target, false, true);
                }
            }
            if (old != null) {
                try {
                    io.move(old, target);
                } catch (IOException | RuntimeException restoreFailed) {
                    warning = true; // Keep the previous file at its .bak path.
                }
            }
            return new Result(target, false, warning);
        }
        boolean warning = old != null && !remove(io, old);
        if (rotate && !trim(io, target)) warning = true;
        return new Result(target, true, warning);
    }
}
