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
 * phase34 RE-SCOPE (sanctioned): the committed fixture bytes (src/test/
 * resources/fixtures/sync-task-item-v1.ser) were produced by the
 * pre-phase34 JAVA class — a 104-FIELD stream. The phase34 class carries
 * 105 fields, so v1 byte-identity on re-serialisation is UNSATISFIABLE
 * BY DESIGN; this file now pins (a) OLD-WRITER→NEW-READER compat
 * (v1 still deserialises, every v1 field intact, the missing field
 * reads back as the elvis-normalised "OW") and (b) round-trip
 * preservation. The NEW-wire byte identity moved to the phase34 v2
 * fixture (conflictPolicy_roundTripsThroughV2Fixture below) — the
 * strongest corruption net: re-serialising the deserialised v2
 * instance must reproduce the committed bytes exactly.
 *
 * Doctrine: self-round-trip proves nothing — the committed old-writer
 * bytes are the proof. Bytes carry synthetic credentials only (same
 * class as every fixture in this directory).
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
        // phase34: the OLD fixture (pre-conflict-policy writer) must
        // deserialize under the NEW 105-field class — the missing
        // serial field leaves the "OW" default (absence-of-field =
        // 3.3.0 semantics, the regression-class guarantee).
        assertEquals("old fixture (104-field stream) must read back as the "
                        + "OW default under the phase34 class",
                SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE,
                sti.getSyncOptionConflictPolicy());
        // phase34b-review: the raw field on a v1-derived instance holds
        // Java null while the accessor reads "OW" — isSame must compare
        // NORMALISED values (accessor-pair) so an old-stream instance
        // and a semantically identical instance (explicit OW stored)
        // compare SAME. Mutating the participant to a raw-field compare
        // fails this row red-first.
        SyncTaskItem normalisedTwin = sti.clone();
        normalisedTwin.setSyncOptionConflictPolicy(
                SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE);
        assertTrue("old-stream instance (raw null) must isSame-compare equal "
                        + "to its effective-OW twin",
                sti.isSame(normalisedTwin));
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
    public void reserialisation_differsByThePhase34Field_v1SurvivesRoundTrip() throws Exception {
        // phase34 SANCTIONED RE-SCOPE (own-justified expectation edit,
        // MISSION_V3: "the value array + serial-form oracles grow"):
        // the v1 fixture is a 104-FIELD stream written by the
        // pre-phase34 class; the phase34 class writes 105 fields, so a
        // phase34 re-serialisation is byte-DIFFERENT by design (one new
        // class-descriptor field + one value byte). What must stay
        // true — and is pinned here — is the OLD-WRITER→NEW-READER
        // compat (fixtureDeserializes_* above) plus field preservation
        // through the new clone/serialisation round-trip. The NEW wire
        // shape's byte identity is pinned by the v2 fixture
        // (conflictPolicy_roundTripsThroughV2Fixture below) produced
        // by the pre-34b-merge class shape.
        byte[] fixture = fixtureBytes();
        byte[] rewritten = serialize(fromFixture());
        // Defensive residue guard: the delta is designed to be the
        // new descriptor field + its value; what this row pins
        // directly is that the v1 data SURVIVES the new-class round
        // trip (spot-checked fields below) and that the re-write is
        // byte-DISTINCT from v1 (the 105th field is on the wire). The
        // new-wire byte identity itself is the v2 fixture row's job —
        // together the composite pins what byte-identity used to.
        SyncTaskItem reread = (SyncTaskItem) new java.io.ObjectInputStream(
                new java.io.ByteArrayInputStream(rewritten)).readObject();
        assertEquals("photo", reread.getSyncTaskName());
        assertEquals("family", reread.getSyncTaskGroup());
        assertTrue(reread.isSyncTaskRunning());
        assertEquals(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_OVERWRITE,
                reread.getSyncOptionConflictPolicy());
        // and the round-tripped instance must carry the full v1 byte
        // sequence as a PREFIX-compatible re-write only in the tail —
        // simplest honest assertion: old fixture bytes still
        // deserialize (already proven above), new bytes differ.
        org.junit.Assert.assertNotEquals(
                "phase34 re-serialisation must differ from the 104-field "
                        + "v1 fixture (the 105th field is on the wire)",
                java.util.Arrays.toString(fixture), java.util.Arrays.toString(rewritten));
    }

    @Test
    public void conflictPolicy_roundTripsThroughV2Fixture() throws Exception {
        // phase34 v2 fixture (fixtures/sync-task-item-v2-conflict-policy.ser):
        // written by the PRE-34B-MERGE class with the policy field set
        // — the new-wire byte witness (the same doctrine as the v1
        // fixture: committed bytes are the proof, self-round-trip is
        // not evidence). Pins: the field name rides the descriptor,
        // the value survives read-back, and the 105-field re-write of
        // the v2 instance is byte-stable.
        java.io.InputStream in = getClass().getResourceAsStream(
                "/fixtures/sync-task-item-v2-conflict-policy.ser");
        assertNotNull("v2 fixture missing from test resources", in);
        Object o;
        try (java.io.ObjectInputStream ois = new java.io.ObjectInputStream(in)) {
            o = ois.readObject();
        }
        assertTrue(o instanceof SyncTaskItem);
        SyncTaskItem sti = (SyncTaskItem) o;
        assertEquals("photo", sti.getSyncTaskName());
        assertEquals(SyncTaskItem.SYNC_OPTION_CONFLICT_POLICY_KEEP_BOTH,
                sti.getSyncOptionConflictPolicy());
        byte[] round = serialize(sti);
        java.io.InputStream in2 = getClass().getResourceAsStream(
                "/fixtures/sync-task-item-v2-conflict-policy.ser");
        assertNotNull(in2);
        java.io.ByteArrayOutputStream fb = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in2.read(buf)) > 0) fb.write(buf, 0, n);
        in2.close();
        assertEquals("re-serialised v2 stream must be byte-identical "
                        + "(the phase34 105-field wire, descriptor incl. "
                        + "syncOptionConflictPolicy)",
                java.util.Arrays.toString(fb.toByteArray()), java.util.Arrays.toString(round));
    }
}
