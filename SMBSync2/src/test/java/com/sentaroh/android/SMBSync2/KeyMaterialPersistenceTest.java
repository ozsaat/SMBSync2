package com.sentaroh.android.SMBSync2;

import com.sentaroh.android.Utilities.EncryptUtilV10;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static com.sentaroh.android.SMBSync2.KeyMaterialPersistence.*;
import static org.junit.Assert.*;

public class KeyMaterialPersistenceTest {
    // A reopen shares only durable state, including the independent keystore alias.
    private static class Disk {
        final Map<String, String> prefs = new HashMap<>();
        boolean alias, oaep, legacyData, v10Data;
        int created, generated;
    }

    private static class Fake implements Backend {
        final Disk disk;
        final Map<String, String> memory;
        String fail;
        boolean throwsAfterUpdate;
        Runnable beforeWrite;

        Fake(Disk disk) {
            this.disk = disk;
            memory = new HashMap<>(disk.prefs);
        }

        public String read(String key) { return memory.get(key); }
        public boolean protects(boolean v10) { return v10 ? disk.v10Data : disk.legacyData; }
        public boolean hasAlias() { return disk.alias; }
        public void createAlias(boolean oaep) {
            assertFalse(disk.alias);
            if (oaep) assertEquals("28", disk.prefs.get(MARKER));
            disk.alias = true;
            disk.oaep = oaep;
            disk.created++;
        }

        public byte[] generate(boolean v10) {
            byte[] data = new byte[32];
            Arrays.fill(data, (byte) ++disk.generated);
            return data;
        }

        public byte[] wrap(byte[] plain, boolean oaep) {
            assertEquals(disk.oaep, oaep);
            return plain.clone();
        }

        public byte[] unwrap(byte[] wrapped, boolean oaep) {
            if (!disk.alias || disk.oaep != oaep) throw new IllegalStateException();
            return wrapped.clone();
        }

        public boolean commit(Map<String, String> changes) {
            memory.putAll(changes); // Even commit(false) publishes to process readers.
            if (beforeWrite != null) beforeWrite.run();
            if (fail != null && changes.containsKey(fail)) {
                if (throwsAfterUpdate) throw new IllegalStateException();
                return false;
            }
            disk.prefs.putAll(memory);
            return true;
        }
    }

    private final Disk disk = new Disk();
    private final Fake prefs = new Fake(disk);
    private final KeyMaterialPersistence process = new KeyMaterialPersistence();

    @Test public void failedV10CommitCannotAuthorizeSaveOrRetry() throws Exception {
        byte[] old = process.get(prefs, false, true);
        disk.legacyData = true;
        prefs.fail = V10;
        File profile = File.createTempFile("phase59", ".txt");
        try {
            Files.write(profile.toPath(), old);
            for (int i = 0; i < 2; i++) {
                assertThrows(IllegalStateException.class, () -> {
                    byte[] key = process.get(prefs, true, true);
                    Files.write(profile.toPath(), key);
                });
                assertTrue(prefs.memory.containsKey(V10));
                assertFalse(disk.prefs.containsKey(V10));
                assertArrayEquals(old, process.get(prefs, false, true));
                prefs.fail = null;
            }
            Fake reopened = new Fake(disk);
            KeyMaterialPersistence restarted = new KeyMaterialPersistence();
            assertArrayEquals(old, restarted.get(reopened, false, true));
            byte[] fresh = restarted.get(reopened, true, true);
            assertArrayEquals(fresh, new KeyMaterialPersistence().get(new Fake(disk), true, true));
            assertArrayEquals(old, Files.readAllBytes(profile.toPath()));
            assertEquals(3, disk.generated);
        } finally {
            Files.delete(profile.toPath());
        }
    }

    @Test public void markerMustCommitBeforeCreatingAlias() throws Exception {
        prefs.fail = MARKER;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        prefs.fail = null;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, false, true));
        assertEquals(0, disk.created);
        assertTrue(disk.prefs.isEmpty());
        new KeyMaterialPersistence().get(new Fake(disk), false, true);
        assertTrue(disk.oaep);
    }

    @Test public void bothLegacyTiersRejectFalseAndThrowingCommits() throws Exception {
        for (boolean modern : new boolean[]{false, true}) {
            for (boolean throwsAfter : new boolean[]{false, true}) {
                Disk d = new Disk();
                Fake f = new Fake(d);
                KeyMaterialPersistence p = new KeyMaterialPersistence();
                f.fail = LEGACY;
                f.throwsAfterUpdate = throwsAfter;
                assertThrows(IllegalStateException.class, () -> p.get(f, false, modern));
                assertThrows(IllegalStateException.class, () -> p.get(f, true, modern));
                assertThrows(IllegalStateException.class, () -> p.recreate(f, modern));
                assertFalse(d.prefs.containsKey(LEGACY));
                assertFalse(d.prefs.containsKey(V10));
                byte[] retry = new KeyMaterialPersistence().get(new Fake(d), false, modern);
                assertArrayEquals(retry, new KeyMaterialPersistence().get(new Fake(d), false, true));
                assertEquals(1, d.created);
                assertEquals(modern, d.oaep);
            }
        }
    }

    @Test public void badTagPayloadOrSizeNeverTriggersCreation() throws Exception {
        byte[] old = process.get(prefs, false, true);
        String valid = disk.prefs.get(LEGACY);
        for (String bad : new String[]{"", "11|" + valid, valid, "10|", "10|!", "10|YQ==",
                "10||" + valid, "10|" + valid + "!"}) {
            disk.prefs.put(V10, bad);
            Fake f = new Fake(disk);
            assertThrows(IllegalStateException.class, () -> process.get(f, true, true));
            assertArrayEquals(old, process.get(f, false, true));
            assertEquals(bad, disk.prefs.get(V10));
        }
        assertEquals(1, disk.generated);
    }

    @Test public void malformedLegacyAndUnknownMarkerStopMigration() {
        disk.alias = true;
        for (String key : new String[]{MARKER, LEGACY}) {
            for (String bad : new String[]{"", "garbage!"}) {
                disk.prefs.clear();
                disk.prefs.put(key, bad);
                Fake f = new Fake(disk);
                assertThrows(IllegalStateException.class, () -> process.get(f, false, true));
                assertThrows(IllegalStateException.class, () -> process.get(f, true, true));
                assertEquals(bad, disk.prefs.get(key));
            }
        }
        assertEquals(0, disk.generated);
    }

    @Test public void missingAliasNeverReplacedBehindExistingBlobs() throws Exception {
        process.get(prefs, false, true);
        process.get(prefs, true, true);
        Map<String, String> before = new HashMap<>(disk.prefs);
        disk.alias = false;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, false, true));
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        assertEquals(before, disk.prefs);
        assertEquals(1, disk.created);
    }

    @Test public void missingBlobsWithProtectedFilesAreNotFirstUse() throws Exception {
        disk.legacyData = true;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, false, true));
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        disk.legacyData = false;
        disk.v10Data = true;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        assertEquals(0, disk.created);
        disk.v10Data = false;
        process.get(prefs, false, true);
        disk.v10Data = true;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        assertFalse(disk.prefs.containsKey(V10));
    }

    @Test public void pre28UpgradeUsesExistingPaddingAndPreservesLegacyBytes() throws Exception {
        byte[] old = process.get(prefs, false, false);
        String blob = disk.prefs.get(LEGACY);
        byte[] current = process.get(prefs, true, true);
        assertFalse(disk.prefs.containsKey(MARKER));
        assertEquals(blob, disk.prefs.get(LEGACY));
        assertArrayEquals(old, new KeyMaterialPersistence().get(new Fake(disk), false, true));
        assertArrayEquals(current, new KeyMaterialPersistence().get(new Fake(disk), true, true));
        disk.oaep = true;
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        assertEquals(2, disk.generated);
    }

    @Test public void autosaveReadCannotMintMissingKeys() {
        for (boolean v10 : new boolean[]{false, true}) {
            assertThrows(IllegalStateException.class, () -> process.get(prefs, v10, true, false));
        }
        assertEquals(0, disk.created);
        assertTrue(disk.prefs.isEmpty());
    }

    @Test public void failedConfirmedRecoveryCannotPublishHalfAReplacement() throws Exception {
        process.get(prefs, false, true);
        process.get(prefs, true, true);
        Map<String, String> old = new HashMap<>(disk.prefs);
        disk.alias = false;
        prefs.fail = V10;
        assertThrows(IllegalStateException.class, () -> process.recreate(prefs, true));
        assertThrows(IllegalStateException.class, () -> process.get(prefs, false, true));
        assertThrows(IllegalStateException.class, () -> process.get(prefs, true, true));
        assertEquals(old, new Fake(disk).memory);
    }

    @Test public void confirmedLegacyRepairPreservesWorkingV10AcrossRestart() throws Exception {
        process.get(prefs, false, true);
        byte[] current = process.get(prefs, true, true);
        byte[] profile = EncryptUtilV10.encrypt("synthetic profile", current);
        String wrapped = disk.prefs.get(V10);
        disk.legacyData = disk.v10Data = true;
        disk.prefs.remove(LEGACY);
        Fake broken = new Fake(disk);
        assertThrows(IllegalStateException.class, () -> process.get(broken, false, true));
        assertArrayEquals(current, process.get(broken, true, true, false));
        process.recreate(broken, true);
        assertEquals(wrapped, disk.prefs.get(V10));
        Fake reopened = new Fake(disk);
        KeyMaterialPersistence restarted = new KeyMaterialPersistence();
        assertArrayEquals(current, restarted.get(reopened, true, true));
        assertEquals("synthetic profile", EncryptUtilV10.decrypt(profile, restarted.get(reopened, true, true)));
        assertArrayEquals(process.get(broken, false, true), restarted.get(reopened, false, true));
        Map<String, String> repaired = new HashMap<>(disk.prefs);
        restarted.recreate(reopened, true); // stale confirmation after a successful repair
        assertEquals(repaired, disk.prefs);
    }

    @Test public void concurrentFirstUseCannotObserveUncommittedValue() throws Exception {
        CountDownLatch writing = new CountDownLatch(1), release = new CountDownLatch(1);
        prefs.beforeWrite = () -> {
            writing.countDown();
            try {
                assertTrue(release.await(10, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        };
        FutureTask<byte[]> first = new FutureTask<>(() -> process.get(prefs, true, false));
        FutureTask<byte[]> second = new FutureTask<>(() -> process.get(prefs, true, false));
        Thread other = new Thread(second);
        new Thread(first).start();
        try {
            assertTrue(writing.await(5, TimeUnit.SECONDS));
            other.start();
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (other.getState() != Thread.State.BLOCKED && !second.isDone()
                    && System.nanoTime() < end) Thread.yield();
            assertEquals(Thread.State.BLOCKED, other.getState());
        } finally {
            release.countDown();
        }
        byte[] material = first.get(5, TimeUnit.SECONDS);
        assertArrayEquals(material, second.get(5, TimeUnit.SECONDS));
        assertArrayEquals(material, new KeyMaterialPersistence().get(new Fake(disk), true, true));
        assertEquals(1, disk.created);
        assertEquals(1, disk.generated);
    }
}
