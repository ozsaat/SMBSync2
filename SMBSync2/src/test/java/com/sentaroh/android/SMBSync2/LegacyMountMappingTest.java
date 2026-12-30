package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/**
 * Synthetic plaintext row based on the last v6 and v7 writers. Constants.java
 * selects PROF 6 at 250bab746f87 and PROF 7 at 25e10c6cbe3e. SyncTaskUtil.java
 * lines 5700-5706 and 5980-5986 respectively write filter flag, master, target,
 * group (60-63 after removing the four lists following field 21).
 * ReleaseCredentialDrill exercises the Android export writer on the same row.
 */
@RunWith(Parameterized.class)
public class LegacyMountMappingTest {
    private static final String MASTER = "/storage/1111-AAAA";
    private static final String TARGET = "/storage/2222-BBBB";
    private static final String INTERNAL = "/storage/emulated/0";

    @Parameterized.Parameters(name = "PROF {0}")
    public static Integer[] versions() {
        return new Integer[] {6, 7, 8, 9, 10};
    }

    @Parameterized.Parameter public int version;
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    private String fixture() throws Exception {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/fixtures/legacy-mounts.txt"), StandardCharsets.UTF_8))) {
            return in.readLine();
        }
    }

    private void check(String row, String master, String target) throws Exception {
        File file = temp.newFile();
        String prefix = "PROF " + version;
        Files.write(file.toPath(), Arrays.asList(prefix + "DEC", prefix + row), StandardCharsets.UTF_8);
        GlobalParameters gp = new GlobalParameters();
        gp.internalRootDirectory = INTERNAL;
        ArrayList<SyncTaskItem> tasks = SyncTaskUtil.createSyncTaskListFromFile(
                null, gp, null, true, file.getPath(), null, false);
        assertEquals(1, tasks.size());
        SyncTaskItem task = tasks.get(0);
        assertEquals("Photos", task.getMasterDirectoryName());
        assertEquals("Backup", task.getTargetDirectoryName());
        assertEquals(master, task.getMasterLocalMountPoint());
        assertEquals(target, task.getTargetLocalMountPoint());
    }

    @Test public void unequalRootsStayWithTheirDirectories() throws Exception {
        check(fixture(), MASTER, TARGET);
    }

    @Test public void blankMasterDefaultsIndependently() throws Exception {
        check(fixture().replace(MASTER, ""), INTERNAL, TARGET);
    }

    @Test public void blankTargetDefaultsIndependently() throws Exception {
        check(fixture().replace(TARGET, ""), MASTER, INTERNAL);
    }

    @Test public void endAtEitherMountIsNotAPath() throws Exception {
        String row = fixture();
        check(row.substring(0, row.indexOf(MASTER)) + "end", INTERNAL, INTERNAL);
        check(row.substring(0, row.indexOf(TARGET)) + "end", MASTER, INTERNAL);
    }

    @Test public void missingTrailingFieldsKeepAvailableRoot() throws Exception {
        String row = fixture();
        check(row.substring(0, row.indexOf(MASTER) - 1), INTERNAL, INTERNAL);
        check(row.substring(0, row.indexOf(TARGET) - 1), MASTER, INTERNAL);
    }
}
