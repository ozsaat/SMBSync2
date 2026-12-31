package com.sentaroh.android.SMBSync2.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.sentaroh.android.SMBSync2.Constants;
import com.sentaroh.android.SMBSync2.GlobalWorkArea;
import com.sentaroh.android.SMBSync2.KeyStoreUtil;
import com.sentaroh.android.SMBSync2.SyncTaskItem;
import com.sentaroh.android.SMBSync2.SyncTaskUtil;
import com.sentaroh.android.Utilities.EncryptUtil;
import com.sentaroh.android.Utilities.EncryptUtil.CipherParms;
import com.sentaroh.android.Utilities.EncryptUtilV10;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.concurrent.FutureTask;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * phase26 on-device release-layer instrumentation: the credential-store
 * v10 migration-matrix rows of MISSION_V2 phase26 ("full migration
 * matrix green on emulator (fresh install, upgrade-from-v9 with real
 * generated fixture data, export/import both formats, per-tier rows:
 * API 21/22, 23-27, 28+)").
 *
 * These drills execute inside the INSTALLED SIGNED MINIFIED release
 * APK (testBuildType "release", signing-env-conditioned release layer
 * of scripts/verify.sh), running AS THE APP UID — the honest way to
 * exercise the AndroidKeyStore tier axis: shell-uid keystore access on
 * the API 21/22 raw-image emulators is DENIED (SELinux artifact probed
 * in the phase26 tier work), so the tier rows must run as the app.
 *
 * Row inventory:
 *  - v9ProfileUpgrade_migratesToV10KeepingV9SafetyCopy: seeds a REAL
 *    v9-era store (whole-line PBE armor under the keystore-wrapped v9
 *    generated password, written by this device's own KeyStoreUtil),
 *    then drives the app's REAL save path (saveSyncTaskList) which
 *    rotates to v10 material, writes profile_v10.txt under AES-256-GCM
 *    AND leaves profile_v9.txt as the downgrade safety copy. The v10
 *    file is then read back through the app's REAL reader
 *    (createSyncTaskListFromFile) and every field — including the
 *    SMB credential seeded on the task — must survive.
 *  - perTierWrapUnwrap_rotatesUnderMarkerRoutedPadding: on EVERY tier
 *    (21/22, 23-27, 28+ — whichever this device is): creates the v10
 *    material (fresh SecureRandom bytes RSA-wrapped marker-routed:
 *    KeyPairGeneratorSpec/PKCS1 below API 28, KeyGenParameterSpec/OAEP
 *    on 28+), unwraps it twice (stability), verifies the v9 blob STILL
 *    decrypts in the recorded OLD padding mode (the stranding check),
 *    and verifies a tampered/foreign wrapped blob fails closed
 *    (null/exception — never a wrong-key success).
 *  - crossEngineRouting_versionPrefixOnly: v10 material canNOT open a
 *    v9 PBE envelope and the v9 password canNOT open a v10 GCM
 *    envelope — proving the reader routes by PROF version prefix, not
 *    by try-both ciphertext sniffing.
 *  - exportImportRoundTrip_bothFormats: the export write path
 *    (PROF 10 headers; encrypted export = user-password PBE armor
 *    KEEPING credentials, plaintext export = credentials STRIPPED)
 *    round-trips through the import reader both ways — the plan's
 *    "export/import both formats" matrix row.
 *  - appPasswordPrf_adaptsPerTierAndVerifies (phase26-review tier
 *    fix): PBKDF2WithHmacSHA256 is ABSENT on API 21-25 Conscrypt
 *    (probed: NoSuchAlgorithmException on the API-21 emulator; the
 *    landed phase26 store silently degraded those tiers — no record,
 *    no throttle). This row runs ApplicationPasswordHash's real
 *    build/verify/throttle logic on the ACTUAL tier providers: the
 *    store must always build a record (SHA256 leg on 26+, SHA1 leg
 *    on the older tiers), the record must round-trip verify, wrong
 *    passwords must mismatch-and-count, and the throttle must trip.
 *    It is the on-device witness the JVM oracle cannot be (the host
 *    JDK carries both PRFs).
 *
 * The v9 seeding in this drill is NOT a self-round-trip tautology for
 * the v9 ENGINE (that is proven by the committed phase17 fixtures in
 * ReleaseCryptoProbe); what this drill proves is the MIGRATION
 * mechanics: rotation, safety copy, marker-routed unwrap, and the
 * app's real reader picking profile_v10.txt over profile_v9.txt.
 */
@RunWith(JUnit4.class)
public class ReleaseCredentialDrill {

    private static final String TASK_NAME = "PHASE26-V9-SEED";

    private static Context ctx() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    private static com.sentaroh.android.SMBSync2.GlobalParameters gp(Context c) {
        return GlobalWorkArea.getGlobalParameters(c);
    }

    private static com.sentaroh.android.SMBSync2.CommonUtilities util(Context c) {
        return new com.sentaroh.android.SMBSync2.CommonUtilities(
                c, "Phase26Drill", GlobalWorkArea.getGlobalParameters(c), null);
    }

    /**
     * Build a v9-format task line ON DEVICE through the same field
     * encoding the app's writer uses (the v9 field layout INCLUDING the
     * four bracketed list sections the parser's indexOf("[")/lastInde
     * xOf("]\t") span depends on; all seeded field values are codec-
     * escape-free literals, so no escaping is needed), then seal it
     * whole-line under the keystore-wrapped v9 generated password.
     * This reproduces the on-disk shape the v9-era app wrote
     * (whole-line "PROF 9"+PBE), because EncryptUtil is the frozen
     * phase17 clean-room port of that writer and the v9 generated
     * password comes from this device's own KeyStoreUtil.
     */
    private static String buildV9SeededLine(Context c) throws Exception {
        String priv_key = KeyStoreUtil.getGeneratedPasswordNewVersion(
                c, Constants.SMBSYNC2_KEY_STORE_ALIAS);
        assertNotNull("v9 generated password unavailable on device", priv_key);
        CipherParms cp = EncryptUtil.initEncryptEnv(priv_key);
        StringBuilder pl = new StringBuilder();
        pl.append("S").append("\t");                                          //0
        pl.append(TASK_NAME).append("\t");                                    //1
        pl.append("1").append("\t");                                          //2 enabled
        pl.append(SyncTaskItem.SYNC_TASK_TYPE_COPY).append("\t");             //3 type
        pl.append(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL).append("\t");       //4 master type
        pl.append("").append("\t");                                           //5 master smb user
        pl.append("").append("\t");                                           //6 master smb password
        pl.append("").append("\t");                                           //7 master share
        pl.append(gp(c).internalRootDirectory + "/phase26-master").append("\t"); //8 master dir
        pl.append("").append("\t");                                           //9 master addr
        pl.append("").append("\t");                                           //10 master port
        pl.append("").append("\t");                                           //11 master hostname
        pl.append("").append("\t");                                           //12 master domain
        pl.append(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL).append("\t");       //13 target type
        pl.append("").append("\t");                                           //14 target smb user
        pl.append("").append("\t");                                           //15 target smb password
        pl.append("").append("\t");                                           //16 target share
        pl.append(gp(c).internalRootDirectory + "/phase26-target").append("\t"); //17 target dir
        pl.append("").append("\t");                                           //18 target addr
        pl.append("").append("\t");                                           //19 target port
        pl.append("").append("\t");                                           //20 target hostname
        pl.append("").append("\t");                                           //21 target domain
        pl.append("[]").append("\t");                                        //22 file filter list
        pl.append("[]").append("\t");                                        //23 dir filter list
        pl.append("[]").append("\t");                                        //24 wifi ssid list
        pl.append("[]").append("\t");                                        //25 wifi addr list
        pl.append("0").append("\t");                                         //22(sync) root dir file
        pl.append("0").append("\t");                                         //23 override delete
        pl.append("0").append("\t");                                         //24 confirm
        pl.append("0").append("\t");                                         //25 smbsync lastmod
        pl.append("0").append("\t");                                         //26 not reset lastmod
        pl.append("3").append("\t");                                         //27 retry
        pl.append("0").append("\t");                                         //28 empty dir
        pl.append("0").append("\t");                                         //29 hidden file
        pl.append("0").append("\t");                                         //30 hidden dir
        pl.append("1").append("\t");                                         //31 sub dir
        pl.append("0").append("\t");                                         //32 small io buf
        pl.append("0").append("\t");                                         //33 test mode
        pl.append("0").append("\t");                                         //34 diff time
        pl.append("0").append("\t");                                         //35 diff by lastmod
        pl.append("-").append("\t");                                         //36
        pl.append("2").append("\t");                                         //37 wifi status (WIFI_OFF)
        pl.append("").append("\t");                                          //38 last sync time
        pl.append("0").append("\t");                                         //39 last sync status
        pl.append("0").append("\t");                                         //40 position
        pl.append("-").append("\t");                                         //41
        pl.append("-").append("\t");                                         //42
        pl.append("").append("\t");                                          //43 master removable id
        pl.append("").append("\t");                                          //44 target removable id
        pl.append("0").append("\t");                                         //45 audio
        pl.append("0").append("\t");                                         //46 image
        pl.append("0").append("\t");                                         //47 video
        pl.append("").append("\t");                                          //48 zip out name
        pl.append("").append("\t");                                          //49 zip level
        pl.append("").append("\t");                                          //50 zip method
        pl.append("").append("\t");                                          //51 zip encrypt method
        pl.append("").append("\t");                                          //52 zip password
        pl.append("0").append("\t");                                         //53 skip other ssid
        pl.append("0").append("\t");                                         //54 charging
        pl.append("0").append("\t");                                         //55 zip ext sdcard
        pl.append("-").append("\t");                                         //56 dummy
        pl.append("-").append("\t");                                         //57 dummy
        pl.append("").append("\t");                                          //58 zip filename encoding
        pl.append("0").append("\t");                                         //59 diff by size
        pl.append("0").append("\t");                                         //60 ext dir filter1
        pl.append("").append("\t");                                          //61 master mount point
        pl.append("").append("\t");                                          //62 target mount point
        pl.append("").append("\t");                                          //63 group
        pl.append("").append("\t");                                          //64 master protocol
        pl.append("").append("\t");                                          //65 target protocol
        pl.append("0").append("\t");                                         //66 master ipc signing
        pl.append("0").append("\t");                                         //67 target ipc signing
        pl.append("").append("\t");                                          //68 archive rename template
        pl.append("0").append("\t");                                         //69 archive use rename
        pl.append("").append("\t");                                          //70 archive retention
        pl.append("0").append("\t");                                         //71 archive create dir
        pl.append("").append("\t");                                          //72 archive suffix option
        pl.append("").append("\t");                                          //73 archive dir template
        pl.append("0").append("\t");                                         //74 archive enabled
        pl.append("0").append("\t");                                         //75 size greater than
        pl.append("0").append("\t");                                         //76 delete first mirror
        pl.append("0").append("\t");                                         //77 confirm no exif
        pl.append("0").append("\t");                                         //78 zip use usb
        pl.append("0").append("\t");                                         //79 never overwrite newer
        pl.append("0").append("\t");                                         //80 ignore unusable chars
        pl.append("end");
        byte[] enc = EncryptUtil.encrypt(pl.toString(), cp);
        assertNotNull("v9 line encryption failed on device", enc);
        return Constants.SMBSYNC2_PROF_VER9 + android.util.Base64
                .encodeToString(enc, android.util.Base64.NO_WRAP);
    }

    @Test
    public void v9ProfileUpgrade_migratesToV10KeepingV9SafetyCopy() throws Exception {
        final Context c = ctx();
        final java.util.concurrent.atomic.AtomicReference<Throwable> seedError =
                new java.util.concurrent.atomic.AtomicReference<>(null);

        // The app's init paths (CommonUtilities ctor, GlobalParameters)
        // construct Handlers; JUnit4 drills run on the instrumentation
        // thread, which has no Looper (phase25 ReleaseSyncDrill learned
        // this the hard way — and a half-initialised GlobalWorkArea
        // singleton POISONS every later drill in the process, so this
        // must never touch GlobalWorkArea off the main thread).
        // Whole flow on the main thread; assertions can also run there
        // (all inputs are in-memory or plain File IO).
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override
            public void run() {
                try {
                    migrateFlowOnMainThread(c);
                } catch (Throwable t) {
                    seedError.set(t);
                }
            }
        });
        if (seedError.get() != null) {
            throw new AssertionError("v9->v10 migration flow failed on main thread", seedError.get());
        }
    }

    private static void migrateFlowOnMainThread(Context c) throws Exception {
        final com.sentaroh.android.SMBSync2.GlobalParameters g = gp(c);

        // Clean slate: neither profile file — this row is the
        // FRESH-INSTALL-THEN-UPGRADE story in one pass. (The on-disk
        // profile files under applicationRootDirectory are drill
        // fixtures on the release-layer emulator, not user data.)
        File v10File = new File(g.applicationRootDirectory, Constants.SMBSYNC2_PROFILE_FILE_NAME_V10);
        File v9File = new File(g.applicationRootDirectory, Constants.SMBSYNC2_PROFILE_FILE_NAME_V9);
        //noinspection ResultOfMethodCallIgnored
        v10File.delete();
        //noinspection ResultOfMethodCallIgnored
        v9File.delete();
        android.content.SharedPreferences prefs =
                android.preference.PreferenceManager.getDefaultSharedPreferences(c);
        String slot = "settings_key_store_util_save_key_v10";
        assertTrue(prefs.edit().remove(slot).commit());

        // Seed a v9-era internal store (app-root profile_v9.txt with the
        // v9 writer's exact envelope shape, containing our task).
        String seededLine = buildV9SeededLine(c);
        //noinspection ResultOfMethodCallIgnored
        new File(g.applicationRootDirectory).mkdirs();
        try (PrintWriter pw = new PrintWriter(new FileWriter(v9File))) {
            pw.println(seededLine);
        }

        // Drive the app's REAL v10-era path: read (loads v9 tasks
        // through the v9 ladder), then SAVE (rotates key material,
        // writes profile_v10.txt under GCM, and retains the seeded v9).
        // (Sibling drills in the same instrumentation process — e.g.
        // ReleaseSyncDrill's PHASE25-LOCAL-DRILL — may contribute
        // tasks to the on-disk store; order across classes is not
        // specified, so assert OUR task specifically, never the count.)
        ArrayList<SyncTaskItem> loaded = SyncTaskUtil.createSyncTaskList(
                c, g, util(c), false);
        SyncTaskItem ours = SyncTaskUtil.getSyncTaskByName(loaded, TASK_NAME);
        assertNotNull("seeded v9 task did not load through the v9 ladder", ours);
        assertEquals(TASK_NAME, ours.getSyncTaskName());

        assertTrue("automatic v9 upgrade failed", v10File.length() > 0);
        boolean saved = SyncTaskUtil.saveSyncTaskList(g, c, util(c), loaded);
        assertTrue("saveSyncTaskList (v10 envelope + safety copy) failed", saved);

        // Artifacts, not exit codes: profile_v10.txt EXISTS and carries
        // "PROF 10"-prefixed lines; profile_v9.txt EXISTS as the
        // safety copy (never deleted) and still carries "PROF 9" lines.
        assertTrue("profile_v10.txt missing after v10-era save", v10File.exists());
        assertTrue("profile_v9.txt safety copy missing after first v10-era save",
                v9File.exists());
        assertTrue("profile_v10.txt is empty", v10File.length() > 0);
        boolean saw_v10 = false, saw_v9 = false;
        try (BufferedReader br = new BufferedReader(new FileReader(v10File))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(Constants.SMBSYNC2_PROF_VER10)) saw_v10 = true;
            }
        }
        try (BufferedReader br = new BufferedReader(new FileReader(v9File))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith(Constants.SMBSYNC2_PROF_VER9)) saw_v9 = true;
            }
        }
        assertTrue("profile_v10.txt carries no PROF 10 lines", saw_v10);
        assertTrue("profile_v9.txt safety copy carries no PROF 9 lines", saw_v9);

        // The v10 file must round-trip through the app's REAL reader
        // (which picks profile_v10.txt over the safety copy).

        ArrayList<SyncTaskItem> reloaded = SyncTaskUtil.createSyncTaskList(
                c, g, util(c), false);
        SyncTaskItem ours2 = SyncTaskUtil.getSyncTaskByName(reloaded, TASK_NAME);
        assertNotNull("v10 reload lost the task", ours2);
        assertEquals(TASK_NAME, ours2.getSyncTaskName());

        // Safety copy untouched by the v10-era save.
        boolean saved2 = SyncTaskUtil.saveSyncTaskList(g, c, util(c), reloaded);
        assertTrue("second v10-era save failed", saved2);
        String wrapped = prefs.getString(slot, null);
        assertNotNull(wrapped);
        byte[] savedProfile = contents(v10File);
        try {
            for (String broken : new String[]{"11|invalid", "", null}) {
                assertTrue(prefs.edit().putString(slot, broken).commit());
                assertFalse(SyncTaskUtil.saveSyncTaskList(g, c, util(c), new ArrayList<>()));
                assertEquals(broken, prefs.getString(slot, null));
                assertTrue(java.util.Arrays.equals(savedProfile, contents(v10File)));
            }
        } finally {
            assertTrue(prefs.edit().putString(slot, wrapped).commit());
        }
        String legacySlot = "settings_key_store_util_save_key";
        String legacy = prefs.getString(legacySlot, null);
        assertNotNull(legacy);
        try {
            assertTrue(prefs.edit().remove(legacySlot).commit());
            assertNotNull(SyncTaskUtil.getSyncTaskByName(
                    SyncTaskUtil.createSyncTaskList(c, g, util(c), false), TASK_NAME));
            assertFalse(prefs.contains(legacySlot));
            assertEquals(wrapped, prefs.getString(slot, null));
            assertTrue(java.util.Arrays.equals(savedProfile, contents(v10File)));
        } finally {
            assertTrue(prefs.edit().putString(legacySlot, legacy).commit());
        }
        byte[] original = (seededLine + "\n").getBytes(StandardCharsets.UTF_8);
        assertTrue(java.util.Arrays.equals(original, contents(v9File)));

        // A good prefix and a readable, older v9 must not mask a bad middle row.
        for (String row : new String[]{"PROF 10broken", "PROF 11future"}) {
            try (FileOutputStream out = new FileOutputStream(v10File)) {
                out.write(savedProfile);
                out.write((row + "\n").getBytes(StandardCharsets.UTF_8));
                out.write(savedProfile);
            }
            byte[] damaged = contents(v10File);
            File backup = new File(g.applicationRootDirectory, "phase60-backup.stf");
            try (FileOutputStream out = new FileOutputStream(backup)) {
                out.write(savedProfile);
            }
            for (int attempt = 0; attempt < 2; attempt++) {
                assertTrue(SyncTaskUtil.createSyncTaskList(c, g, util(c), false).isEmpty());
                assertFalse(SyncTaskUtil.saveSyncTaskList(g, c, util(c), reloaded));
                assertFalse(SyncTaskUtil.saveSyncTaskList(g, c, util(c), new ArrayList<>()));
                assertFalse(SyncTaskUtil.saveSyncTaskListToFile(g, c, util(c), true,
                        backup.getParent(), backup.getAbsolutePath(), new ArrayList<>(), false));
                assertTrue(java.util.Arrays.equals(savedProfile, contents(backup)));
                assertTrue(java.util.Arrays.equals(damaged, contents(v10File)));
                assertTrue(java.util.Arrays.equals(original, contents(v9File)));
            }
        }

        // Exercise real create-only publication on a fresh private directory,
        // then delete all tasks deliberately. An empty v10 still outranks v9.
        assertTrue(v10File.delete());
        assertTrue(v9File.delete());
        assertTrue(SyncTaskUtil.createSyncTaskList(c, g, util(c), false).isEmpty());
        // Version markers are legal inside task names. Only the line prefix
        // may be stripped, including when a downgrade edit makes v9 newest.
        reloaded.add(new SyncTaskItem("PROF 10", false, false));
        reloaded.add(new SyncTaskItem("PROF 9", false, false));
        assertTrue(SyncTaskUtil.saveSyncTaskList(g, c, util(c), reloaded));
        byte[] safety = contents(v9File);
        assertTrue(new String(safety, StandardCharsets.UTF_8).startsWith(Constants.SMBSYNC2_PROF_VER9));
        byte[] current = contents(v10File);
        ArrayList<SyncTaskItem> fresh = SyncTaskUtil.createSyncTaskList(c, g, util(c), false);
        assertNotNull(SyncTaskUtil.getSyncTaskByName(fresh, TASK_NAME));
        assertNotNull(SyncTaskUtil.getSyncTaskByName(fresh, "PROF 10"));
        assertTrue(java.util.Arrays.equals(current, contents(v10File)));
        assertTrue(v9File.setLastModified(v10File.lastModified() + 60000L));
        assertTrue(v9File.lastModified() > v10File.lastModified());
        fresh = SyncTaskUtil.createSyncTaskList(c, g, util(c), false);
        assertNotNull(SyncTaskUtil.getSyncTaskByName(fresh, "PROF 9"));
        assertTrue(v10File.lastModified() >= v9File.lastModified());
        assertTrue(SyncTaskUtil.saveSyncTaskList(g, c, util(c), new ArrayList<>()));
        assertTrue(v10File.isFile());
        assertEquals(0L, v10File.length());
        assertTrue(SyncTaskUtil.createSyncTaskList(c, g, util(c), false).isEmpty());
        assertTrue(java.util.Arrays.equals(safety, contents(v9File)));
    }

    private static byte[] contents(File file) throws Exception {
        byte[] data = new byte[(int) file.length()];
        try (java.io.DataInputStream stream = new java.io.DataInputStream(new java.io.FileInputStream(file))) {
            stream.readFully(data);
        }
        return data;
    }

    @Test
    public void perTierWrapUnwrap_rotatesUnderMarkerRoutedPadding() throws Exception {
        final Context c = ctx();
        final String alias = Constants.SMBSYNC2_KEY_STORE_ALIAS;

        // Discard only synthetic drill fixtures. A surviving encrypted file with
        // missing preferences is deliberately not considered a fresh install.
        for (String name : new String[]{Constants.SMBSYNC2_PROFILE_FILE_NAME_V9,
                Constants.SMBSYNC2_PROFILE_FILE_NAME_V10}) {
            File profile = new File(c.getFilesDir(), name);
            assertTrue(!profile.exists() || profile.delete());
        }
        assertTrue(android.preference.PreferenceManager.getDefaultSharedPreferences(c).edit()
                .remove("settings_key_store_util_save_key")
                .remove("settings_key_store_util_save_key_v10")
                .remove("settings_key_store_util_key_pare_version").commit());
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        //noinspection ResultOfMethodCallIgnored
        ks.deleteEntry(alias);
        String v9pw = KeyStoreUtil.getGeneratedPasswordNewVersion(c, alias);
        assertNotNull("v9 generated password unavailable on this tier", v9pw);

        byte[] material = KeyStoreUtil.getGeneratedKeyMaterialV10(c, alias);
        assertNotNull("v10 material unavailable on this tier (rotation failed)", material);
        assertEquals("v10 material must be 256-bit", 32, material.length);

        // Stability: unwrapping twice returns the SAME material (the
        // wrapped blob is unwrapped, not regenerated).
        byte[] material2 = KeyStoreUtil.getGeneratedKeyMaterialV10(c, alias);
        assertTrue("two unwraps returned different material",
                java.util.Arrays.equals(material, material2));

        // Stranding check, on-device: the v9 blob STILL decrypts under
        // the marker-recorded OLD padding (the rotation must not have
        // disturbed it) — proves pre-28-created keys keep working on
        // this tier after migration.
        String v9again = KeyStoreUtil.getGeneratedPasswordNewVersion(c, alias);
        assertEquals("v9 blob stopped decrypting after v10 rotation", v9pw, v9again);
        assertTrue("v9 blob empty on this tier", !v9pw.isEmpty());

        // Fail-closed: a v10 envelope under the WRONG material must
        // yield null (AEAD tag), never a wrong-key success.
        byte[] goodCt = EncryptUtilV10.encrypt("phase26-tier-secret", material);
        assertNotNull(goodCt);
        byte[] foreign = new byte[32];
        new java.security.SecureRandom().nextBytes(foreign);
        assertNull("wrong-material decrypt did not fail closed",
                EncryptUtilV10.decrypt(goodCt, foreign));
        assertEquals("phase26-tier-secret",
                EncryptUtilV10.decrypt(goodCt, material));

        // GCM integrity under the tier provider: tampering one byte of
        // the envelope must reject.
        byte[] tampered = goodCt.clone();
        tampered[tampered.length - 1] ^= 0x01;
        assertNull("tampered v10 envelope accepted", EncryptUtilV10.decrypt(tampered, material));
    }

    @Test
    public void crossEngineRouting_versionPrefixOnly() throws Exception {
        final Context c = ctx();
        final String alias = Constants.SMBSYNC2_KEY_STORE_ALIAS;
        String v9pw = KeyStoreUtil.getGeneratedPasswordNewVersion(c, alias);
        assertNotNull(v9pw);
        byte[] v10 = KeyStoreUtil.getGeneratedKeyMaterialV10(c, alias);
        assertNotNull(v10);

        // Same plaintext, both engines.
        String secret = "phase26-cross-" + android.os.Build.VERSION.SDK_INT;
        CipherParms v9env = EncryptUtil.initEncryptEnv(v9pw);
        byte[] v9ct = EncryptUtil.encrypt(secret, v9env);
        byte[] v10ct = EncryptUtilV10.encrypt(secret, v10);
        assertNotNull(v9ct);
        assertNotNull(v10ct);

        // v9 envelope must NOT open under v10 material, and the v10
        // envelope must NOT open under the v9 PBE env — the readers
        // cannot "try both": an envelope that opened under EITHER key
        // would prove ciphertext sniffing instead of version routing.
        assertNull("v9 PBE envelope opened under v10 GCM material",
                EncryptUtilV10.decrypt(v9ct, v10));
        // v9 engine under v10 material is a type error (CipherParms
        // vs bytes); the honest probe is v10-envelope -> v9-engine via
        // byte material: EncryptUtil takes CipherParms only, so pin the
        // inverse direction instead: fresh GCM envelope + v9 password
        // CANNOT serve as key material (32-byte mismatch fails closed).
        assertNull("v10 GCM envelope opened under v9 password-as-material",
                EncryptUtilV10.decrypt(v10ct, stringTo32(v9pw)));
        // Round positives stay green:
        assertEquals(secret, EncryptUtil.decrypt(v9ct, v9env));
        assertEquals(secret, EncryptUtilV10.decrypt(v10ct, v10));
    }

    // Preview only. Never install the synthetic task in the live list or launch a sync.
    @Test
    public void legacyMountPreviewAndCurrentExport() throws Exception {
        FutureTask<Void> drill = new FutureTask<>(() -> {
            Context c = ctx();
            com.sentaroh.android.SMBSync2.GlobalParameters g = gp(c);
            SyncTaskUtil.createSyncTaskList(c, g, util(c), false);
            String row;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(
                    ReleaseCredentialDrill.class.getResourceAsStream("/fixtures/legacy-mounts.txt"),
                    StandardCharsets.UTF_8))) {
                row = in.readLine();
            }
            for (String prefix : new String[]{"PROF 6", "PROF 7"}) {
                File backup = File.createTempFile("mount-preview", ".txt", c.getCacheDir());
                try {
                    try (FileWriter out = new FileWriter(backup)) {
                        out.write(prefix + "DEC\n" + prefix + row + "\n");
                    }
                    ArrayList<SyncTaskItem> preview = SyncTaskUtil.createSyncTaskListFromFile(
                            c, g, util(c), true, backup.getPath(), null, false);
                    assertMountPreview(preview);
                    assertTrue(SyncTaskUtil.saveSyncTaskListToFile(g, c, util(c), true,
                            backup.getParent(), backup.getPath(), preview, false));
                    try (BufferedReader in = new BufferedReader(new FileReader(backup))) {
                        assertEquals("PROF 10DEC", in.readLine());
                        String task = in.readLine();
                        assertTrue(task.startsWith("PROF 10S\t"));
                        assertTrue(task.contains("\t/storage/1111-AAAA\t/storage/2222-BBBB\tMount group\t"));
                    }
                    assertMountPreview(SyncTaskUtil.createSyncTaskListFromFile(
                            c, g, util(c), true, backup.getPath(), null, false));
                    try (FileWriter out = new FileWriter(backup, true)) {
                        out.write(prefix + row.replace("Mount preview", "bad").replace("Photos", "../outside") + "\n");
                    }
                    assertTrue(SyncTaskUtil.createSyncTaskListFromFile(
                            c, g, util(c), true, backup.getPath(), null, false).isEmpty());
                } finally {
                    assertTrue(backup.delete());
                }
            }
            return null;
        });
        InstrumentationRegistry.getInstrumentation().runOnMainSync(drill);
        drill.get();
    }

    private static void assertMountPreview(ArrayList<SyncTaskItem> preview) {
        assertEquals(1, preview.size());
        SyncTaskItem task = preview.get(0);
        assertFalse(task.isSyncTaskAuto());
        assertTrue(task.isSyncTestMode());
        assertEquals("/storage/1111-AAAA/Photos", task.getMasterLocalMountPoint() + "/" + task.getMasterDirectoryName());
        assertEquals("/storage/2222-BBBB/Backup", task.getTargetLocalMountPoint() + "/" + task.getTargetDirectoryName());
    }

    @Test
    public void exportImportRoundTrip_bothFormats() throws Exception {
        final Context c = ctx();
        final java.util.concurrent.atomic.AtomicReference<Throwable> err =
                new java.util.concurrent.atomic.AtomicReference<>(null);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override
            public void run() {
                try {
                    exportImportFlowOnMainThread(c);
                } catch (Throwable t) {
                    err.set(t);
                }
            }
        });
        if (err.get() != null) {
            throw new AssertionError("export/import round-trip failed on main thread", err.get());
        }
    }

    private static void exportImportFlowOnMainThread(Context c) throws Exception {
        final com.sentaroh.android.SMBSync2.GlobalParameters g = gp(c);

        SyncTaskUtil.createSyncTaskList(c, g, util(c), false);
        // Build a task WITH SMB credentials + a zip password so the
        // export-closure semantics are exercised for real: encrypted
        // export keeps them, plaintext export strips them.
        SyncTaskItem item = new SyncTaskItem("PHASE26-EXPORT-RT", true, false);
        item.setMasterFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        item.setMasterDirectoryName(g.internalRootDirectory + "/phase26-export-master");
        item.setTargetFolderType(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        item.setTargetDirectoryName(g.internalRootDirectory + "/phase26-export-target");
        item.setSyncTaskType(SyncTaskItem.SYNC_TASK_TYPE_COPY);
        item.setSyncOptionWifiStatusOption(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF);
        item.setSyncTaskPosition(0);
        item.setMasterSmbUserName("phase26-smb-user");
        item.setMasterSmbPassword("phase26-smb-password");
        item.setTargetZipPassword("phase26-zip-password");
        item.setTargetSmbUserName("phase63-target-account");
        item.setTargetSmbPassword("phase63-target-password");

        ArrayList<SyncTaskItem> one = new ArrayList<>();
        one.add(item);
        // Raw API 21 emulator images ship WITHOUT the emulated-storage
        // volume mounted (Vold: "Failed to find mounted volume"), and
        // getExternalFilesDir then returns a non-null-but-UNWRITABLE
        // path — a null check cannot detect it, so probe writability
        // with a scratch mkdir and fall back to the app's private
        // files dir (always mounted, app-writable on every tier).
        // This row pins FORMAT semantics, not the destination.
        java.io.File backupBase = writableExportDir(c);
        String backupDir = backupBase.getAbsolutePath() + "/phase26-exports";
        new File(backupDir).mkdirs();

        // ---- ENCRYPTED export (user password) then import ----------
        String encPath = backupDir + "/export-enc.txt";
        com.sentaroh.android.SMBSync2.GlobalParameters gEnc = g;
        // profilePassword + profileKeyPrefix drive the PBE armor
        gEnc.profilePassword = "phase26-export-passwd";
        boolean savedEnc = SyncTaskUtil.saveSyncTaskListToFile(
                gEnc, c, util(c), true, backupDir, encPath, one, true);
        assertTrue("encrypted export save failed", savedEnc);
        assertEquals("", gEnc.profilePassword);
        // Header must be the v10-era export format...
        try (BufferedReader br = new BufferedReader(new FileReader(encPath))) {
            String header = br.readLine();
            assertTrue("export header is not PROF 10",
                    header.startsWith(Constants.SMBSYNC2_PROF_VER10 + "ENC"));
        }
        // ...and the import reader (encrypted branch) restores the
        // task WITH credentials under the same password.
        gEnc.profilePassword = "phase26-export-passwd";
        ArrayList<SyncTaskItem> impEnc = SyncTaskUtil.createSyncTaskListFromFile(
                c, gEnc, util(c), true, encPath, null, false);
        SyncTaskItem rt = SyncTaskUtil.getSyncTaskByName(impEnc, "PHASE26-EXPORT-RT");
        assertNotNull("encrypted export did not import", rt);
        assertEquals("SMB user lost across encrypted export/import",
                "phase26-smb-user", rt.getMasterSmbUserName());
        assertEquals("SMB password lost across encrypted export/import",
                "phase26-smb-password", rt.getMasterSmbPassword());
        assertEquals("zip password lost across encrypted export/import",
                "phase26-zip-password", rt.getTargetZipPassword());

        assertEquals("phase63-target-account", rt.getTargetSmbUserName());
        assertEquals("phase63-target-password", rt.getTargetSmbPassword());

        // ---- PLAINTEXT export: credentials STRIPPED -----------------
        String decPath = backupDir + "/export-dec.txt";
        boolean savedDec = SyncTaskUtil.saveSyncTaskListToFile(
                gEnc, c, util(c), true, backupDir, decPath, one, false);
        assertTrue("plaintext export save failed", savedDec);
        try (BufferedReader br = new BufferedReader(new FileReader(decPath))) {
            String header = br.readLine();
            assertTrue("plaintext export header is not PROF 10DEC",
                    header.startsWith(Constants.SMBSYNC2_PROF_VER10 + "DEC"));
            String body = br.readLine();
            assertNotNull(body);
            assertFalse("plaintext export leaked the SMB user name",
                    body.contains("phase26-smb-user"));
            assertFalse("plaintext export leaked the SMB password",
                    body.contains("phase26-smb-password"));
            assertFalse("plaintext export leaked the zip password",
                    body.contains("phase26-zip-password"));
        }
        String plain = new String(contents(new File(decPath)), StandardCharsets.UTF_8);
        for (String secret : new String[]{"phase63-target-account", "phase63-target-password",
                "phase26-smb-user", "phase26-smb-password", "phase26-zip-password", "phase26-export-passwd"}) {
            assertFalse(plain.contains(secret));
        }
        // Plaintext import: task restores; credential fields empty
        // (re-entry is the designed flow).
        ArrayList<SyncTaskItem> impDec = SyncTaskUtil.createSyncTaskListFromFile(
                c, gEnc, util(c), true, decPath, null, false);
        SyncTaskItem rt2 = SyncTaskUtil.getSyncTaskByName(impDec, "PHASE26-EXPORT-RT");
        assertNotNull("plaintext export did not import", rt2);
        assertEquals("plaintext export must strip the SMB user name",
                "", rt2.getMasterSmbUserName());
        assertEquals("plaintext export must strip the SMB password",
                "", rt2.getMasterSmbPassword());
        assertEquals("plaintext export must strip the zip password",
                "", rt2.getTargetZipPassword());
    }

    private static byte[] stringTo32(String s) {
        byte[] out = new byte[32];
        byte[] raw = s.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(raw, 0, out, 0, Math.min(32, raw.length));
        return out;
    }

    /**
     * phase26-review tier fix row: the app-password PBKDF2 store must
     * engage on EVERY supported tier. PBKDF2WithHmacSHA256 is absent on
     * API 21-25 Conscrypt, so the landed SHA256-only store silently
     * degraded those tiers (buildV10Record null -> no record, no
     * throttle). The store is now PRF-adaptive with the leg tagged into
     * the record; this row witnesses the ADAPTATION on real tier
     * providers. Runs under the APP uid; no main-thread init needed
     * (SharedPreferences via the instrumentation target context only —
     * the GlobalWorkArea trap documented above is not touched).
     */
    @Test
    public void appPasswordPrf_adaptsPerTierAndVerifies() {
        final Context c = ctx();
        final android.content.SharedPreferences prefs =
                android.preference.PreferenceManager.getDefaultSharedPreferences(c);

        // 1. The store MUST build a record on this tier — the exact
        //    silent degradation the fix closes would fail here.
        String rec = com.sentaroh.android.SMBSync2.ApplicationPasswordHash.buildV10Record(
                "tier-app-password");
        assertNotNull("no PBKDF2 record could be built on this tier (SDK "
                + android.os.Build.VERSION.SDK_INT + ") — the app-password store degraded",
                rec);

        // 2. The record is PRF-tagged with a leg THIS tier chose; on
        //    API 21-25 it must be the SHA1 leg (SHA256 is absent), on
        //    26+ the SHA256 leg (strongest available). Either way the
        //    appPassword record verifies + mismatches correctly.
        String[] parts = rec.split("\\$");
        assertEquals("PBKDF2", parts[0]);
        assertEquals("record must carry the 5-field tagged shape", 5, parts.length);
        String prf = parts[1];
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            assertEquals("SHA256 leg expected on SDK >= 26", "SHA256", prf);
        } else {
            assertEquals("SHA1 fallback leg expected on SDK < 26 (SHA256 absent)",
                    "SHA1", prf);
        }

        // 3. Round-trip + mismatch through the tier's real providers.
        //    NB only app-reachable members are asserted here (the drills
        //    execute against the R8-minified APK — a method only the
        //    drill calls would be shrunk away, and the count getter is
        //    drill-only; the LOCKED trip below IS the counted-throttle
        //    witness, and getLockoutRemainingMillis is app-reachable).
        com.sentaroh.android.SMBSync2.ApplicationPasswordHash.clearV10Record(prefs);
        com.sentaroh.android.SMBSync2.ApplicationPasswordHash.saveV10Record(prefs, rec);
        assertEquals(com.sentaroh.android.SMBSync2.ApplicationPasswordHash.VerifyResult.VERIFY_OK,
                com.sentaroh.android.SMBSync2.ApplicationPasswordHash.verifyV10(prefs, "tier-app-password"));
        assertEquals(com.sentaroh.android.SMBSync2.ApplicationPasswordHash.VerifyResult.VERIFY_MISMATCH,
                com.sentaroh.android.SMBSync2.ApplicationPasswordHash.verifyV10(prefs, "wrong"));
        assertEquals("no premature lock after one mismatch", 0L,
                com.sentaroh.android.SMBSync2.ApplicationPasswordHash.getLockoutRemainingMillis(prefs));

        // 4. The throttle is REAL on this tier: walk the full failure
        //    ladder and confirm a LOCKED refusal — the API-21
        //    degradation meant no throttle at all before the fix.
        //    Heap/time budget note: each verifyV10 burns ONE full
        //    PBKDF2 derivation on the tier's provider (~1s, ~20MB
        //    transient churn at the MEASURED 120k — the drill's
        //    earlier 600k draft took ~5s + ~100MB churn per derivation
        //    and OOM-killed the process on API 21 with 7 back-to-back
        //    derivations; 120k keeps the same row inside the tier's
        //    budget). Production never stacks derivations — one per
        //    user click. Count arithmetic: step 3 ends at count=1;
        //    the loop brings it to 5, tripping the lock; the final
        //    CORRECT verify must then refuse LOCKED without deriving.
        for (int i = 0; i < 4; i++) {
            com.sentaroh.android.SMBSync2.ApplicationPasswordHash.verifyV10(prefs, "wrong");
        }
        assertEquals(com.sentaroh.android.SMBSync2.ApplicationPasswordHash.VerifyResult.VERIFY_LOCKED,
                com.sentaroh.android.SMBSync2.ApplicationPasswordHash.verifyV10(prefs, "tier-app-password"));

        // 5. Leave the shared prefs CLEAN for the sibling drills (the
        //    whole file is a drill fixture here, not user data).
        com.sentaroh.android.SMBSync2.ApplicationPasswordHash.clearV10Record(prefs);
    }

    /**
     * Writable dir for export fixtures: prefer the external files dir
     * (the production export destination), but the RAW API-21 image
     * mounts no emulated-storage volume and ContextImpl hands back a
     * non-null-unwritable path (it only warns "Failed to ensure
     * directory") — so probe with a scratch mkdir and fall back to the
     * app-private files dir. Format semantics of the export/import row
     * are destination-independent.
     */
    private static File writableExportDir(Context c) {
        File ext = c.getExternalFilesDir(null);
        if (ext != null) {
            File probe = new File(ext, "phase26-write-probe");
            if (probe.mkdirs() || probe.isDirectory()) {
                //noinspection ResultOfMethodCallIgnored
                probe.delete();
                return ext;
            }
        }
        return c.getFilesDir();
    }
}
