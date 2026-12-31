package com.sentaroh.android.SMBSync2;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.util.ArrayList;
import java.util.concurrent.FutureTask;
import org.junit.Test;
import static org.junit.Assert.*;

public class ExternalBackupDrill {
    @Test public void autosaveRoundTripAndStorageAccess() throws Exception {
        FutureTask<Void> test = new FutureTask<>(() -> {
            Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
            GlobalParameters gp = GlobalWorkArea.getGlobalParameters(c);
            CommonUtilities util = new CommonUtilities(c, "BackupDrill", gp, null);
            SyncTaskUtil.createSyncTaskList(c, gp, util, false);
            SyncTaskItem task = new SyncTaskItem("backup-drill", false, false);
            task.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY);
            task.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
            task.setMasterDirectoryName("source");
            task.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
            task.setTargetSmbHostname("fixture");
            task.setTargetSmbShareName("backup");
            task.setTargetSmbUserName("synthetic-account");
            task.setTargetSmbPassword("synthetic-password");
            ArrayList<SyncTaskItem> tasks = new ArrayList<>();
            tasks.add(task);
            String original = gp.settingMgtFileDir;
            File root = new File(c.getCacheDir(), "backup-drill-" + System.nanoTime());
            try {
                gp.settingMgtFileDir = root.getPath();
                for (int i = 0; i < 2; i++) {
                    AutosaveRotation.Result r = SyncTaskUtil.autosave(gp, c, util, tasks);
                    assertTrue(r.saved && !r.warning);
                    assertEquals(i + 1, r.file.getParentFile().list().length);
                    try (BufferedReader in = new BufferedReader(new FileReader(r.file))) {
                        String line;
                        while ((line = in.readLine()) != null) assertFalse(line.contains("synthetic-"));
                    }
                    SyncTaskItem restored = SyncTaskUtil.createSyncTaskListFromFile(c, gp, util,
                            true, r.file.getPath(), null, true).get(0);
                    assertEquals("synthetic-account", restored.getTargetSmbUserName());
                    assertEquals("synthetic-password", restored.getTargetSmbPassword());
                }
            } finally {
                gp.settingMgtFileDir = original;
                File dir = new File(root, "autosave");
                if (dir.isDirectory()) {
                    for (File file : dir.listFiles()) assertTrue(file.delete());
                    assertTrue(dir.delete());
                    assertTrue(root.delete());
                }
            }

            // On a disposable image run again with -e shared granted / denied
            // after changing the OS permission. The default checks app storage.
            String shared = InstrumentationRegistry.getArguments().getString("shared", "private");
            File parent = shared.equals("private") ? c.getCacheDir() : new File(gp.internalRootDirectory);
            File target = new File(parent, "backup-drill-" + System.nanoTime() + ".txt");
            boolean saved = SyncTaskUtil.saveSyncTaskListToFile(gp, c, util, true,
                    parent.getPath(), target.getPath(), tasks, false);
            assertEquals(!shared.equals("denied"), saved);
            assertEquals(saved, target.exists());
            if (saved) {
                assertEquals(1, SyncTaskUtil.createSyncTaskListFromFile(c, gp, util, true,
                        target.getPath(), null, false).size());
                assertTrue(target.delete());
            }
            return null;
        });
        InstrumentationRegistry.getInstrumentation().runOnMainSync(test);
        test.get();
    }
}
