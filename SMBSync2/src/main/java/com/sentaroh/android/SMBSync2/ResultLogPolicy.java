package com.sentaroh.android.SMBSync2;

import java.io.File;
import java.io.IOException;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** History column 15 is an untrusted reference, never a source of management roots. */
final class ResultLogPolicy {
    static final int HISTORY_LIMIT = 500;

    // Retire overflow rows only after the write succeeds. Leaving them in the
    // live list would repeatedly target the same names on subsequent saves.
    static void afterHistorySaved(List<SyncHistoryItem> history, Set<String> removed) {
        if (history.size() > HISTORY_LIMIT) {
            List<SyncHistoryItem> overflow = history.subList(HISTORY_LIMIT, history.size());
            for (SyncHistoryItem item : overflow) {
                if (!item.sync_prof.isEmpty()) removed.add(item.sync_result_file_path);
            }
            overflow.clear();
        }
        // Two rows may share a file because timestamps have second precision.
        removed.remove("");
        if (!removed.isEmpty()) {
            for (SyncHistoryItem item : history) removed.remove(item.sync_result_file_path);
        }
    }

    private static final Pattern INVALID = Pattern.compile("[<>:\"/\\\\|?* ]");
    private static final Pattern RESULT = Pattern.compile(
            "result_.+_([0-9]{4})-([0-9]{2})-([0-9]{2})_([0-9]{2})([0-9]{2})([0-9]{2})\\.txt");
    private final File root;
    private final String appDataDir;

    ResultLogPolicy(String managementDir) {
        this(managementDir, null);
    }

    ResultLogPolicy(String managementDir, String appDataDir) {
        this.appDataDir = appDataDir;
        root = managementDir == null || managementDir.isEmpty() ? null : new File(managementDir, "result_log");
    }

    // Keep the writer's 255-character limit, including the separator and ".txt".
    static String fileName(String task, String timestamp) {
        String prefix = "result_" + task;
        prefix = prefix.substring(0, Math.min(prefix.length(), 250 - timestamp.length()));
        return INVALID.matcher(prefix).replaceAll("_") + "_" + timestamp + ".txt";
    }

    private static boolean generated(String name) {
        if (name.length() > 255 || INVALID.matcher(name).find()) return false;
        Matcher m = RESULT.matcher(name);
        if (!m.matches()) return false;
        GregorianCalendar date = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        date.setLenient(false);
        date.clear();
        date.set(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) - 1,
                Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)),
                Integer.parseInt(m.group(5)), Integer.parseInt(m.group(6)));
        try {
            date.getTimeInMillis();
            return true;
        } catch (IllegalArgumentException invalidDate) {
            return false;
        }
    }

    // Android can report /data/user/0/<package> as /data/data/<package>.
    // Resolve only the OS-supplied prefix. The configured suffix and raw history
    // spelling must still match exactly, with no link traversal.
    private File expectedRoot() throws IOException {
        if (appDataDir != null && root.getPath().startsWith(appDataDir + "/")) {
            return new File(new File(appDataDir).getCanonicalPath() + root.getPath().substring(appDataDir.length()));
        }
        return root;
    }

    File directory() {
        try {
            if (root != null && root.isAbsolute() && expectedRoot().equals(root.getCanonicalFile()) && root.isDirectory()) {
                return root;
            }
        } catch (IOException | SecurityException unavailable) {
            // Inaccessible storage cannot establish ownership.
        }
        return null;
    }

    File ownedFile(String path) {
        if (path == null || root == null) return null;
        File file = new File(path);
        // Compare the raw string too: File silently folds repeated and trailing slashes.
        if (!path.equals(file.getPath()) || !root.equals(file.getParentFile()) || !generated(file.getName())) {
            return null;
        }
        try {
            if (!root.isAbsolute()) return null;
            File expected = new File(expectedRoot(), file.getName());
            if (expected.equals(file.getCanonicalFile()) && expected.isFile()) return expected;
        } catch (IOException | SecurityException unavailable) {
            // Keep the row readable even when the file cannot be validated.
        }
        return null;
    }
}
