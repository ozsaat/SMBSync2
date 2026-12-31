package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ProfileValidationTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();
    private final ArrayList<SyncTaskUtil.PreferenceParmListIItem> settings = new ArrayList<>();
    private final GlobalParameters gp = new GlobalParameters();
    private static final String LANGUAGE = "T\tsettings_screen_theme_language\tS\t2";

    private String row() throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/fixtures/legacy-mounts.txt"), StandardCharsets.UTF_8))) {
            return r.readLine();
        }
    }

    private ArrayList<SyncTaskItem> preview(int version, String... rows) throws IOException {
        return read(version, false, rows);
    }

    private ArrayList<SyncTaskItem> read(int version, boolean autosave, String... rows) throws IOException {
        String prefix = "PROF " + version;
        File file = temp.newFile();
        try (Writer out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            out.write(prefix + "DEC\r\n");
            for (String row : rows) out.write(prefix + row + "\r\n");
        }
        gp.internalRootDirectory = "/storage/emulated/0";
        return SyncTaskUtil.createSyncTaskListFromFile(null, gp, null, true, file.getPath(), settings, autosave);
    }

    @Test public void markersAndEscapesAreData() throws Exception {
        for (int version : new int[]{6, 7, 8, 9, 10}) {
            String name = "写真 PROF " + version + " \u0001é\u0002";
            SyncTaskItem item = preview(version, row().replace("Mount preview", name), LANGUAGE).get(0);
            assertEquals("写真 PROF " + version + " [é]", item.getSyncTaskName());
            assertEquals(1, settings.size());
            assertEquals("2", settings.get(0).parms_value);
        }
    }

    @Test public void shortThreeListRecordsKeepTheirFilters() throws Exception {
        String data = row().replace("[]\t[]\t[]\t[]", "[I*.jpg\tE*.tmp]\t[E秘密]\t[]");
        for (int version = 1; version <= 5; version++) {
            SyncTaskItem item = preview(version, data.substring(0, data.indexOf("/storage")).trim() + "\tend").get(0);
            assertEquals(Arrays.asList("I*.jpg", "E*.tmp"), item.getFileFilter());
            assertEquals(Arrays.asList("E秘密"), item.getDirFilter());
        }
    }

    @Test public void badTailPublishesNeitherTasksNorPreferences() throws Exception {
        String other = row().replace("Mount preview", "other");
        for (String invalid : Arrays.asList("S\tbroken", "DEC", "unknown", row(),
                other.replace("/storage/1111-AAAA", "end"), other.replace("Photos", "../Photos"), other.replace("1111-AAAA", "../x"),
                other.replaceFirst("\\[\\]", "[I*.jpg\t\tEtmp]"),
                other.replaceFirst("\\[\\]", "[bogus]"),
                other.replace("[]\t[]", "[]"), other.replace("\tC\t", "\t?\t"),
                other.replace("\t3\t1\t-", "\tbad\t1\t-"),
                "T\tsettings_playback_ringtone_volume\tI\t2147483648",
                "T\tsettings_wifi_lock\tS\ttrue", "T\tsettings_log_level\tS\tbad",
                "T\tsettings_mgt_dir\tS\t/data/private", "T\tscheduler_schedule_saved_data_v5_key\tS\tbad",
                LANGUAGE + "\textra")) {
            assertTrue(invalid, preview(10, row(), LANGUAGE, invalid).isEmpty());
            assertTrue(settings.isEmpty());
        }
    }

    @Test public void oversizedLineStopsBeforeEndOfInput() throws Exception {
        StringReader source = new StringReader("x".repeat(2 * ProfileInput.MAX_LINE));
        try (ProfileInput input = new ProfileInput(source)) {
            assertThrows(IOException.class, input::readLine);
            assertTrue(source.ready());
            assertEquals('x', source.read());
        }
    }

    @Test public void malformedEnvelopeFailsBeforeDecryption() {
        for (String value : Arrays.asList("", "false!", "=AA=", "AAAA=", "ab c", "x")) {
            assertThrows(IllegalArgumentException.class, () -> ProfileInput.base64(value));
        }
    }

    @Test public void historicalProfilesRequireBothNamedEndpoints() throws Exception {
        String sync = "Default\tS\tcopy\tA\tC\tL\tone\tL\ttwo\t1\t0\t0\t0\t3\t1\t0\t0\t1\t0\t\t0\t0\t\t0";
        String master = "Default\tL\tone\tA\tPhotos\t\t\t0\t0";
        String target = "Default\tL\ttwo\tA\tBackup\t\t\t0\t0";
        SyncTaskItem task = preview(8, sync, master, target, "Default\tSETTINGS\told").get(0);
        assertEquals("Photos", task.getMasterDirectoryName());
        assertEquals("Backup", task.getTargetDirectoryName());
        String mounted = target.replace("Backup\t", "Backup\t/storage/AAAA-BBBB");
        assertEquals("/storage/AAAA-BBBB", preview(8, sync, master, mounted).get(0).getTargetLocalMountPoint());
        assertTrue(preview(8, sync, master, mounted.replace("/storage/AAAA-BBBB", "/data")).isEmpty());
        assertTrue(preview(8, sync, master).isEmpty());
        assertTrue(preview(8, sync, master, target, target).isEmpty());
    }

    @Test public void missingDeviceKeyIsRecoverableButBrokenEnvelopeIsNot() throws Exception {
        String[] f = row().split("\t", -1);
        f[4] = "SMB";
        f[7] = "share";
        f[11] = "server";
        f[6] = java.util.Base64.getEncoder().encodeToString(new byte[48]);
        SyncTaskItem task = read(10, true, String.join("\t", f)).get(0);
        assertTrue(task.isSyncTaskError());
        assertEquals(SyncTaskItem.SYNC_FOLDER_ERROR_ACCOUNT_PASSWORD, task.getMasterFolderError());
        assertEquals("", task.getMasterSmbPassword());
        f[6] = "bad!";
        assertTrue(read(10, true, row(), String.join("\t", f).replace("Mount preview", "SMB")).isEmpty());
    }

    @Test public void validatesSchedulesAndIgnoresNonExportableSettings() throws Exception {
        String schedule = "T\tscheduler_schedule_saved_data_v5_key\tS\t"
                + String.join("\2", "1\0", "night\0", "0", "D", "00", "30", "0000000", "0", "0",
                        "\0", "\0", "0", "0", "5") + "\2\1end";
        assertEquals(1, preview(10, row(), schedule, "T\tsettings_application_password\tS\tignored").size());
        assertEquals(1, settings.size());
        assertTrue(preview(10, row(), schedule.replace("1\0", "X\0")).isEmpty());
        assertTrue(preview(10, row(), schedule.replace("30", "99")).isEmpty());
        assertTrue(settings.isEmpty());
    }

    @Test public void malformedFileIsRejectedAsAUnit() throws Exception {
        File file = temp.newFile();
        Files.write(file.toPath(), ("PROF 10DEC\nPROF 10" + row() + "\nPROF 10" + LANGUAGE
                + "\nPROF 10" + "x".repeat(ProfileInput.MAX_LINE)).getBytes(StandardCharsets.UTF_8));
        assertTrue(SyncTaskUtil.createSyncTaskListFromFile(null, gp, null, true, file.getPath(), settings, false).isEmpty());
        assertTrue(settings.isEmpty());
    }
}
