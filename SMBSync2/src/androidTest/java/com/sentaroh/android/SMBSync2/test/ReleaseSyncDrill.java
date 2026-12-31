package com.sentaroh.android.SMBSync2.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.test.platform.app.InstrumentationRegistry;

import com.sentaroh.android.SMBSync2.Constants;
import com.sentaroh.android.SMBSync2.GlobalWorkArea;
import com.sentaroh.android.SMBSync2.SyncTaskItem;
import com.sentaroh.android.SMBSync2.SyncTaskUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * phase25 on-device release-layer instrumentation: the MINIFIED-APK
 * "completes a sync on device" row of MISSION_V2 phase25 DoD.
 *
 * Drives the app's REAL product path end-to-end inside the installed
 * signed-minified release APK:
 *
 *  1. build a genuine SyncTaskItem (local->local COPY task),
 *  2. persist it through the app's own SyncTaskUtil.saveSyncTaskList —
 *     which runs KeyStoreUtil.getGeneratedPasswordNewVersion (the
 *     AndroidKeyStore unwrap) followed by the v10 key-material fetch
 *     and writes the v10-era profile file (whole-line AES-256-GCM
 *     "PROF 10" lines, plus the one-time v9 safety copy on the first
 *     v10-era save) through the app's real writer on the minified
 *     bytecode,
 *  3. fire the DOCUMENTED external sync-trigger intent
 *     (Constants.SMBSYNC2_START_SYNC_INTENT + SyncProfile extra — the
 *     external-automation product API attested by the shipped docs,
 *     phase11-reviewed),
 *  4. poll the app's own task state until the engine finishes, and
 *  5. assert ON THE ARTIFACT: the synced file exists at the target and
 *     carries the source bytes.
 *
 * Honest scope note: with no SMB credentials on the task, the writer's
 * credential-field GCM branch is not exercised (that is ReleaseCredentialDrill's
 * row); what this drill proves is the v10 profile WRITE + the
 * full sync ENGINE + the externally-triggered service path, all on the
 * minified build. The PBE-encrypt side of EncryptUtil is proven on
 * device by ReleaseCryptoProbe's decrypt rows plus the platform-side
 * registry resolution.
 *
 * The wifi condition is pinned to SYNC_WIFI_STATUS_WIFI_OFF so the
 * emulator's virtual radio state cannot gate the drill.
 */
@RunWith(JUnit4.class)
public class ReleaseSyncDrill {

    private static final String TASK_NAME = "PHASE25-LOCAL-DRILL";
    private static final String PAYLOAD = "phase25 local-to-local minified-APK sync drill payload";

    private static Context ctx() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    /**
     * Writable root for the drill's source/target fixture dirs.
     *
     * Era honesty (phase26 tier matrix, API 21 raw image): on real
     * devices getExternalFilesDir is app-writable, but the RAW API-21
     * emulator image ships WITHOUT the emulated-storage volume mounted
     * (Vold: "Failed to find mounted volume for
     * /storage/sdcard/Android/data/..."), and ContextImpl then returns
     * a NON-NULL-but-unwritable path (it only warns "Failed to ensure
     * directory"). A null check is therefore NOT enough to detect the
     * dead volume — probe writability with a scratch mkdir and fall
     * back to the app's private files dir, which every tier mounts.
     * The task under test still declares SYNC_FOLDER_TYPE_INTERNAL:
     * on a raw image, supply that private fixture root as this drill's
     * primary volume. Production imports cannot select private mounts.
     */
    private static File drillRoot(Context c) {
        File ext = c.getExternalFilesDir(null);
        if (ext != null) {
            File probe = new File(ext, "phase25-write-probe");
            if (probe.mkdirs() || probe.isDirectory()) {
                //noinspection ResultOfMethodCallIgnored
                probe.delete();
                return ext;
            }
        }
        return c.getFilesDir();
    }

    @Test
    public void localToLocalSync_completesOnMinifiedBuild() throws Exception {
        performDrill(false, false);
    }

    @Test
    public void rejectOverlappingTargetBeforeCopy() throws Exception {
        performDrill(true, false);
    }

    @Test
    public void missingMirrorSourceLeavesTargetIntact() throws Exception {
        performDrill(false, true);
    }

    private void performDrill(boolean overlap, boolean missing) throws Exception {
        // The app's init paths (CommonUtilities ctor, GlobalParameters)
        // construct Handlers; JUnit4 drills run on the instrumentation
        // thread, which has no Looper. Execute the seeding + intent-fire
        // on the MAIN thread via runOnMainSync, then run the blocking
        // wait + artifact assertions on the instrumentation thread so
        // timeouts stay enforceable and no Handler is minted off-loop.
        final AtomicReference<Bundle> stateRef = new AtomicReference<>(new Bundle());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override
            public void run() {
                try {
                    seedTaskAndFireIntent(overlap, missing);
                } catch (Exception e) {
                    stateRef.get().putSerializable("seed_error", e);
                }
            }
        });
        Throwable seedError = (Throwable) stateRef.get().getSerializable("seed_error");
        if (seedError != null) throw new AssertionError("seeding/fire step failed on main thread", seedError);

        Context c = ctx();
        File targetDir = new File(drillRoot(c), "phase25-target");

        // 4. poll the app's own task state until the engine finishes.
        // NB SyncTaskItem.SYNC_STATUS_DEFAULT == SYNC_STATUS_SUCCESS (0),
        // so getLastSyncResult() cannot distinguish "never ran" from
        // "ran clean". The honest completion witness is
        // getLastSyncTime(): empty string until SyncThread.addHistoryList
        // stamps it (together with the result) at task end.
        SyncTaskItem tracked = null;
        long deadline = System.currentTimeMillis() + 90_000;
        int lastResult = Integer.MIN_VALUE;
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(500);
            tracked = SyncTaskUtil.getSyncTaskByName(
                    GlobalWorkArea.getGlobalParameters(c).syncTaskList, TASK_NAME);
            assertNotNull("task vanished from the live task list", tracked);
            boolean active = GlobalWorkArea.getGlobalParameters(c).syncThreadActive;
            String stamp = tracked.getLastSyncTime();
            if (!stamp.isEmpty() && !active) {
                lastResult = tracked.getLastSyncResult();
                break;
            }
        }

        // 5. assert on the artifact.
        File outFile = new File(targetDir, "drill-payload.txt");
        assertTrue("sync did not finish within the deadline (engine never stamped a sync time)",
                lastResult != Integer.MIN_VALUE);
        if (missing) {
            assertEquals(SyncTaskItem.SYNC_STATUS_ERROR, lastResult);
            assertTrue(new File(targetDir, "sentinel").isFile());
            return;
        }
        if (overlap) {
            assertEquals(SyncTaskItem.SYNC_STATUS_ERROR, lastResult);
            File source = new File(drillRoot(c), "phase25-master");
            assertTrue(new File(source, "drill-payload.txt").isFile());
            assertTrue(!new File(source, "nested").exists());
            return;
        }
        assertTrue("sync ended with result=" + lastResult + " (0=SUCCESS, 2=ERROR, 3=WARNING)",
                lastResult == SyncHistoryStatus.SUCCESS);
        assertTrue("synced file missing at target — engine did not copy", outFile.exists());
        byte[] out = new byte[(int) outFile.length()];
        try (FileInputStream fis = new FileInputStream(outFile)) {
            // Full-read loop (single read() may legally return short —
            // a partial read must fail the length assert, never pass it)
            int off = 0;
            while (off < out.length) {
                int n = fis.read(out, off, out.length - off);
                assertTrue("unexpected EOF reading synced payload at " + off, n >= 0);
                off += n;
            }
            assertEquals(PAYLOAD.length(), off);
        }
        assertEquals("payload bytes differ after the on-device sync",
                PAYLOAD, new String(out, StandardCharsets.UTF_8));
    }

    /**
     * Steps 1-3, executed on the main thread (see above). State crosses
     * back via the Bundle: seeded-task handle + target dir path.
     */
    private static void seedTaskAndFireIntent(boolean overlap, boolean missing) throws Exception {
        Context c = ctx();
        File masterDir = new File(drillRoot(c), "phase25-master");
        File targetDir = new File(drillRoot(c), "phase25-target");
        recursiveDelete(masterDir);
        recursiveDelete(targetDir);
        assertTrue("master dir creation failed", masterDir.mkdirs());
        assertTrue("target dir creation failed", targetDir.mkdirs());
        File srcFile = new File(masterDir, "drill-payload.txt");
        try (FileOutputStream fos = new FileOutputStream(srcFile)) {
            fos.write(PAYLOAD.getBytes(StandardCharsets.UTF_8));
        }

        // 2. persist through the app's own writer (PBE/BC encrypt path).
        SyncTaskItem item = new SyncTaskItem(TASK_NAME, true, false);
        item.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        String mount = GlobalWorkArea.getGlobalParameters(c).internalRootDirectory;
        if (masterDir.getParentFile().equals(c.getFilesDir())) {
            mount = c.getFilesDir().getPath();
            GlobalWorkArea.getGlobalParameters(c).internalRootDirectory = mount;
        }
        assertTrue(masterDir.getPath().startsWith(mount + "/"));
        item.setMasterLocalMountPoint(mount);
        item.setTargetLocalMountPoint(mount);
        item.setMasterDirectoryName(masterDir.getPath().substring(mount.length()));
        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        item.setTargetDirectoryName(overlap ? item.getMasterDirectoryName() + "/nested"
                : targetDir.getPath().substring(mount.length() + 1));
        if (missing) {
            assertTrue(new File(targetDir, "sentinel").createNewFile());
            item.setMasterDirectoryName(item.getMasterDirectoryName() + "/missing-%YEAR%");
            item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_MIRROR);
            item.setSyncOptionDeleteFirstWhenMirror(true);
            item.setSyncConfirmOverrideOrDelete(false);
        } else item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY);
        item.setSyncTestMode(false);
        // WIFI_OFF: deterministic on the emulator regardless of radio.
        item.setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF);
        item.setSyncTaskPosition(0);

        SyncTaskUtil.createSyncTaskList(c, GlobalWorkArea.getGlobalParameters(c),
                new com.sentaroh.android.SMBSync2.CommonUtilities(
                        c, "Phase25Drill", GlobalWorkArea.getGlobalParameters(c), null), false);
        GlobalWorkArea.getGlobalParameters(c).syncTaskList = new java.util.ArrayList<>();
        GlobalWorkArea.getGlobalParameters(c).syncTaskList.add(item);
        // settingExitClean defaults TRUE: with no UI bound, the service
        // runs killProcess(myPid()) 100ms after the externally-triggered
        // sync completes (SyncService "service to be stopped" branch) —
        // which would tear down THIS instrumentation process too (same
        // process). Disable it for the drill, exactly as a user can in
        // Settings, so the assertions can read the post-sync state.
        GlobalWorkArea.getGlobalParameters(c).settingExitClean = false;
        boolean saved = SyncTaskUtil.saveSyncTaskList(
                GlobalWorkArea.getGlobalParameters(c), c,
                new com.sentaroh.android.SMBSync2.CommonUtilities(
                        c, "Phase25Drill", GlobalWorkArea.getGlobalParameters(c), null),
                GlobalWorkArea.getGlobalParameters(c).syncTaskList);
        assertTrue("saveSyncTaskList failed on the minified build", saved);
        File profile = new File(GlobalWorkArea.getGlobalParameters(c).applicationRootDirectory,
                Constants.CURRENT_SMBSYNC2_PROFILE_FILE_NAME);
        assertTrue("v10 profile was not written by the minified writer",
                profile.exists() && profile.length() > 0);
        boolean saw_v10_line = false;
        try (BufferedReader br = new BufferedReader(new FileReader(profile))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(Constants.SMBSYNC2_PROF_VER10)) saw_v10_line = true;
            }
        }
        assertTrue("written profile carries no PROF 10 GCM line — the minified save path did not emit the v10 envelope",
                saw_v10_line);

        // 3. fire the DOCUMENTED external-trigger intent (product path).
        Intent in = new Intent(Constants.SMBSYNC2_START_SYNC_INTENT);
        in.setPackage(c.getPackageName());
        in.setClass(c, com.sentaroh.android.SMBSync2.SyncService.class);
        in.putExtra(Constants.SMBSYNC2_EXTRA_PARM_SYNC_PROFILE, TASK_NAME);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            c.startForegroundService(in);
        } else {
            c.startService(in);
        }
    }

    private static void recursiveDelete(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) recursiveDelete(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    /** Mirror of SyncHistoryItem.SYNC_STATUS_SUCCESS, kept local so this
     *  suite does not reach into the History DTO's runtime surface. */
    private static final class SyncHistoryStatus {
        static final int SUCCESS = 0;
    }
}
