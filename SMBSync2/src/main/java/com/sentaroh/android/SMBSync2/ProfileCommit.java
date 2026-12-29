package com.sentaroh.android.SMBSync2;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Private profile operations are serialized by SyncTaskUtil.class. Stages are never load candidates. */
final class ProfileCommit {
    enum Status {
        NOT_LOADED, ABSENT, EMPTY, READY, UNSUPPORTED, FAILED;

        boolean usable() {
            return this == ABSENT || this == EMPTY || this == READY;
        }
    }

    static final class Load<T> {
        final Status status;
        final ArrayList<T> tasks;
        final boolean migrate;

        Load(Status status) {
            this(status, new ArrayList<>(), false);
        }

        Load(Status status, ArrayList<T> tasks, boolean migrate) {
            this.status = status;
            this.tasks = tasks;
            this.migrate = migrate;
        }
    }

    interface Decoder<T> {
        T decode(String prefix, String payload) throws Exception;
    }

    interface IO {
        FileOutputStream open(File file) throws IOException;
        void rename(File stage, File target) throws IOException;
        void syncDirectory(File root) throws IOException;
    }

    static final class PublicationUncertain extends IOException {
        PublicationUncertain(IOException cause) { super(cause); }
    }

    private final File root, legacy, live, stagedLegacy, stagedLive;
    private final IO io;

    ProfileCommit(File root, IO io) {
        this.root = root;
        this.io = io;
        legacy = new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V9);
        live = new File(root, Constants.SMBSYNC2_PROFILE_FILE_NAME_V10);
        stagedLegacy = new File(root, legacy.getName() + ".new");
        stagedLive = new File(root, live.getName() + ".new");
    }

    private static void discard(File file) throws IOException {
        // Never truncate an interrupted stage in place.
        if (file.exists() && (!file.isFile() || !file.delete())) throw new IOException("Stale profile stage");
    }

    private void prepare() throws IOException {
        discard(stagedLegacy);
        discard(stagedLive);
    }

    private List<String> entries() throws IOException {
        String[] names = root.list();
        if (names == null) throw new IOException("Profile directory unavailable");
        return Arrays.asList(names);
    }

    // File.lastModified() also returns zero on stat failure. Only a missing
    // directory entry can be passed to the recency router as absent.
    private long timestamp(List<String> names, File file) throws IOException {
        if (!names.contains(file.getName())) return 0;
        long time = file.lastModified();
        if (time <= 0 || !file.isFile()) throw new IOException("Profile metadata unavailable");
        return time;
    }

    private File select(List<String> names) throws IOException {
        String selected = ProfileLineCodec.selectInternalProfileFile(timestamp(names, live), timestamp(names, legacy));
        if (!selected.isEmpty()) return new File(root, selected);
        for (int v = 8; v >= 1; --v) {
            File file = new File(root, "profile_v" + v + ".txt");
            if (names.contains(file.getName())) return file;
        }
        return null;
    }

    <T> Load<T> load(Decoder<T> decoder) {
        try {
            prepare();
            List<String> names = entries();
            for (String name : names) {
                if (name.matches("profile_v[1-9][0-9]+[.]txt") && !name.equals(live.getName())) {
                    return new Load<>(Status.UNSUPPORTED);
                }
            }
            File selected = select(names);
            if (selected == null) return new Load<>(Status.ABSENT);
            if (!selected.isFile()) throw new IOException("Not a profile file");
            ArrayList<T> rows = new ArrayList<>();
            try (BufferedReader input = new BufferedReader(new InputStreamReader(
                    new FileInputStream(selected), StandardCharsets.UTF_8.newDecoder()))) {
                String line;
                while ((line = input.readLine()) != null) {
                    String prefix = ProfileLineCodec.profileVersionPrefixOf(line);
                    String payload = line.substring(prefix.length());
                    // The frozen router treats PROF 11 as PROF 1 + "1...".
                    // v1-v6 are plaintext. Encrypted payloads can start with digits.
                    if ((prefix.isEmpty() && line.startsWith("PROF "))
                            || (prefix.length() == 6 && prefix.charAt(5) <= '6' && !payload.isEmpty()
                            && Character.isDigit(payload.charAt(0)))) return new Load<>(Status.UNSUPPORTED);
                    if (prefix.isEmpty() || payload.isEmpty()) return new Load<>(Status.FAILED);
                    T task = decoder.decode(prefix, payload);
                    if (task == null) return new Load<>(Status.FAILED);
                    rows.add(task);
                }
            }
            // Historical files have no count or trailer. Clean truncation at a record
            // boundary (including zero bytes) is indistinguishable from a shorter list.
            boolean migrate = !selected.equals(live)
                    && !names.contains(Constants.SMBSYNC2_PROFILE_FILE_NAME_V7);
            return new Load<>(rows.isEmpty() ? Status.EMPTY : Status.READY, rows, migrate);
        } catch (Exception failure) {
            // Never return an accumulated prefix or include decrypted fields in diagnostics.
            return new Load<>(Status.FAILED);
        }
    }

    boolean needsSafetyCopy() {
        return !legacy.exists();
    }

    private void stage(File file, List<String> lines) throws IOException {
        if (!file.createNewFile()) throw new IOException("Profile stage already exists");
        long expected = 0;
        try (FileOutputStream out = io.open(file)) {
            for (String line : lines) {
                byte[] bytes = (line + "\n").getBytes(StandardCharsets.UTF_8);
                out.write(bytes);
                expected += bytes.length;
            }
            out.flush();
            out.getFD().sync();
        }
        if (file.length() != expected) throw new IOException("Short profile write");
    }

    // Retain the prior v10 bytes before an explicit import. Android SELinux can
    // deny hard links even between files owned by the same app (observed API 27).
    void preserveForRecovery() throws IOException {
        if (!entries().contains(live.getName())) return;
        if (!live.isFile()) throw new IOException("Cannot preserve previous profile");
        File retained = File.createTempFile(live.getName() + ".", ".recovery", root);
        boolean complete = false;
        try {
            long expected = live.length();
            try (FileInputStream in = new FileInputStream(live);
                 FileOutputStream out = io.open(retained)) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.flush();
                out.getFD().sync();
            }
            if (retained.length() != expected) throw new IOException("Short recovery copy");
            io.syncDirectory(root);
            complete = true;
        } finally {
            if (!complete) retained.delete();
        }
    }

    void save(List<String> safety, List<String> current) throws IOException {
        prepare();
        List<String> names = entries();
        boolean hadLive = names.contains(live.getName());
        if (hadLive && !live.isFile()) throw new IOException("Invalid live profile");
        if (names.contains(legacy.getName()) && !legacy.isFile()) throw new IOException("Invalid safety copy");
        if ((safety != null) != needsSafetyCopy() || (safety != null && safety.size() != current.size())) {
            throw new IOException("Safety copy changed");
        }
        boolean winnerChanged = false;
        try {
            if (safety != null) stage(stagedLegacy, safety);
            stage(stagedLive, current);
            if (safety != null) {
                // A crash between publications must not supersede an existing v10.
                if (hadLive && stagedLegacy.lastModified() > live.lastModified()
                        && !stagedLegacy.setLastModified(live.lastModified())) {
                    throw new IOException("Cannot order safety copy");
                }
                if (stagedLegacy.lastModified() <= 0
                        || (hadLive && stagedLegacy.lastModified() > live.lastModified())) {
                    throw new IOException("Invalid safety timestamp");
                }
                // All writers in this private directory share SyncTaskUtil.class.
                // Recheck the directory entry under that lock immediately before
                // rename. A failed listing is never evidence of absence.
                if (entries().contains(legacy.getName())) {
                    throw new IOException("Cannot publish safety copy");
                }
                io.rename(stagedLegacy, legacy);
                // Without a prior v10, v9 is already the restart winner. Even a
                // failed first save now requires a fresh load before further use.
                winnerChanged = !hadLive;
            }
            // Preserve the recency rule even after a clock rollback. On older Android
            // filesystems setLastModified can have only whole-second precision.
            long floor = legacy.lastModified();
            if (stagedLive.lastModified() < floor && !stagedLive.setLastModified(((floor + 999) / 1000) * 1000)) {
                throw new IOException("Cannot order current profile");
            }
            if (!legacy.isFile() || floor <= 0 || stagedLive.lastModified() < floor) {
                throw new IOException("Invalid profile timestamp");
            }
            io.syncDirectory(root);
            // If there was no prior live file, the complete first copy is now the
            // only published list. A failed rename never destroys either old file.
            io.rename(stagedLive, live);
            winnerChanged = true;
            io.syncDirectory(root);
        } catch (IOException failure) {
            if (winnerChanged) throw new PublicationUncertain(failure);
            throw failure;
        } finally {
            // Unpublished stages are harmless. prepare() checks cleanup before reuse.
            stagedLive.delete();
            stagedLegacy.delete();
        }
    }
}
