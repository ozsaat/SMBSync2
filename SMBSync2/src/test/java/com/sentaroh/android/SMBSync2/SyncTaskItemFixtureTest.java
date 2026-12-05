package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

import org.junit.Test;

/**
 * phase16 PRE-CONVERSION serialisation fixture for SyncTaskItem.
 *
 * The committed fixture bytes (src/test/resources/fixtures/
 * sync-task-item-v1.ser) were produced by the CURRENT Java class on
 * branch phase16-kt-dtos, BEFORE the phase16 Kotlin conversion — fully
 * populated (master+SMB fields, zip options, archive options, filters,
 * wifi whitelists, isRunning=true, checked=true) so the byte-identity
 * leg covers all 104 wire fields, including the fullwidth-k field
 * `syncTasｋGroup` (U+FF4B — pinned verbatim by
 * SyncTaskItemSerialFormTest) and the non-transient syncTaskIsRunning.
 *
 * Doctrine: self-round-trip proves nothing — the committed old-writer
 * bytes are the proof. Post-conversion the Kotlin class must deserialize
 * this fixture AND re-serialise it BYTE-IDENTICALLY.
 *
 * This file is additions-only evidence; pre-existing test lines are not
 * edited in this change.
 */
public class SyncTaskItemFixtureTest {

    private static SyncTaskItem fromFixture() throws Exception {
        InputStream in = SyncTaskItemFixtureTest.class.getResourceAsStream(
                "/fixtures/sync-task-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        try (ObjectInputStream ois = new ObjectInputStream(in)) {
            Object o = ois.readObject();
            assertTrue("fixture must deserialize as SyncTaskItem, got " + o.getClass(),
                    o instanceof SyncTaskItem);
            return (SyncTaskItem) o;
        }
    }

    private static byte[] serialize(Object o) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(o);
        oos.close();
        return bos.toByteArray();
    }

    private static byte[] fixtureBytes() throws Exception {
        InputStream in = SyncTaskItemFixtureTest.class.getResourceAsStream(
                "/fixtures/sync-task-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    @Test
    public void fixtureDeserializes_withRepresentativeFieldsIntact() throws Exception {
        SyncTaskItem sti = fromFixture();
        assertEquals("photo", sti.getSyncTaskName());
        assertEquals("family", sti.getSyncTaskGroup());
        assertTrue(sti.isSyncTaskAuto());
        assertTrue(sti.isChecked());
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_SYNC, sti.getSyncTaskType());
        // master
        assertEquals(SyncTaskItem.SYNC_FOLDER_TYPE_SMB, sti.getMasterFolderType());
        assertEquals("/pic", sti.getMasterDirectoryName());
        assertEquals("192.168.1.50", sti.getMasterSmbAddr());
        assertEquals("share", sti.getMasterSmbShareName());
        assertEquals("u", sti.getMasterSmbUserName());
        assertEquals("p", sti.getMasterSmbPassword());
        assertEquals("dom", sti.getMasterSmbDomain());
        assertEquals("1445", sti.getMasterSmbPort());
        assertEquals("ABCD-1234", sti.getMasterRemovableStorageID());
        // target
        assertEquals(SyncTaskItem.SYNC_FOLDER_TYPE_ZIP, sti.getTargetFolderType());
        assertEquals("//nas/photo", sti.getTargetDirectoryName());
        assertEquals("backup.zip", sti.getTargetZipOutputFileName());
        assertEquals(SyncTaskItem.ZIP_OPTION_COMP_LEVEL_MAXIMUM, sti.getTargetZipCompressionLevel());
        assertEquals(SyncTaskItem.ZIP_OPTION_COMP_METHOD_STORE, sti.getTargetZipCompressionMethod());
        assertEquals(SyncTaskItem.ZIP_OPTION_ENCRYPT_AES256, sti.getTargetZipEncryptMethod());
        assertEquals("zp", sti.getTargetZipPassword());
        assertTrue(sti.isTargetZipUseExternalSdcard());
        // options
        assertEquals("5", sti.getSyncOptionRetryCount());
        assertEquals(10, sti.getSyncOptionDifferentFileAllowableTime());
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_OFF, sti.getSyncOptionWifiStatusOption());
        assertEquals("IMG_%DATE%", sti.getArchiveRenameFileTemplate());
        assertEquals(2, sti.getArchiveRetentionPeriod());
        assertEquals(90, sti.getSyncOptionOffsetOfDst());
        assertEquals(7, sti.getSyncTaskPosition());
        assertEquals("2026/12/03 09:08:07", sti.getLastSyncTime());
        assertEquals(SyncTaskItem.SYNC_STATUS_WARNING, sti.getLastSyncResult());
        assertTrue("syncTaskIsRunning is a serial field — fixture must carry it",
                sti.isSyncTaskRunning());
        // list fields
        assertEquals(new ArrayList<String>(java.util.Arrays.asList("*.jpg", "*.mp4")),
                sti.getFileFilter());
        assertEquals(new ArrayList<String>(java.util.Arrays.asList("2019")), sti.getDirFilter());
        assertEquals(new ArrayList<String>(java.util.Arrays.asList("ap")),
                sti.getSyncOptionWifiConnectedAccessPointWhiteList());
        assertEquals(new ArrayList<String>(java.util.Arrays.asList("192.168.1.0/24")),
                sti.getSyncOptionWifiConnectedAddressWhiteList());
    }

    @Test
    public void reserialisation_isByteIdenticalToPreconversionFixture() throws Exception {
        byte[] fixture = fixtureBytes();
        byte[] rewritten = serialize(fromFixture());
        assertEquals("re-serialised stream must be byte-identical to the "
                + "pre-conversion fixture (class descriptor incl. the "
                + "fullwidth-k field name + all 104 field bytes)",
                java.util.Arrays.toString(fixture), java.util.Arrays.toString(rewritten));
    }
}
