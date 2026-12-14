package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ObjectStreamClass;
import java.io.ObjectStreamField;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for SyncTaskItem's SERIAL FORM — the
 * hazard nucleus. Written and observed RED-FIRST (against a deliberately
 * mutated copy) BEFORE any phase16 conversion touches this class.
 *
 * THE fullwidth-k pin: the field `syncTasｋGroup` contains U+FF4B
 * (FULLWIDTH LATIN SMALL LETTER K) at SyncTaskItem.java:43 — visually
 * near-identical to ASCII 'k'. The Java serialisation wire format carries
 * the field NAME bytes, and that wire is observable behaviour here:
 * clone() round-trips through it (task queueing hands clones across
 * threads via SyncService's sync_task_list). Honest impact boundary:
 * persisted task lists are TEXT today (.stf tab columns, the schedule
 * blob, old-profile parsing) — a rename would NOT corrupt those files;
 * it silently diverges the serial shape instead, which is precisely the
 * kind of quiet "cleanup" this pin must make loud. ObjectStreamClass is
 * the byte-level witness.
 *
 * Other pins:
 * - serialVersionUID == 1L (explicit; must survive conversion verbatim);
 * - `syncTaskIsRunning` IS a serialised field despite the "//Not save
 *   variables" comment above it — it crosses clone()'s serialisation and
 *   the wire; a conversion applying @Transient from the comment's intent
 *   changes the stream shape;
 * - every field's JVM type code (Z/I/J/L) and the String-reference set;
 * - clone() (serialisation-based) preserves the fullwidth-k accessor;
 * - the DST-offset constructor side effect.
 */
public class SyncTaskItemSerialFormTest {

    private TimeZone savedTz;

    @Before
    public void pinUtc() {
        savedTz = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @After
    public void restoreTz() {
        TimeZone.setDefault(savedTz);
    }

    @Test
    public void serialVersionUID_isExplicitOne() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        assertEquals(1L, osc.getSerialVersionUID());
        assertTrue(Serializable.class.isAssignableFrom(SyncTaskItem.class));
    }

    @Test
    public void fullwidthKGroupField_survivesVerbatimInSerialForm() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        Set<String> names = new HashSet<String>();
        for (ObjectStreamField f : osc.getFields()) {
            names.add(f.getName());
        }
        // The EXACT identifier, U+FF4B in the middle: "syncTas" + 'ｋ' + "Group".
        // Assert by codepoints so no editor can silently normalise the
        // literal in THIS file either.
        String expected = "syncTas" + new String(Character.toChars(0xFF4B)) + "Group";
        assertEquals(expected, "syncTas\uFF4BGroup");
        assertTrue("serial form must contain the fullwidth-k field VERBATIM: "
                + expected,
                names.contains(expected));
        // and it must NOT contain the ASCII-k impostor
        assertEquals("ASCII-k variant must not appear in the serial form",
                false, names.contains("syncTaskGroup"));
    }

    @Test
    public void accessorReadWrite_usesTheFullwidthKField() {
        SyncTaskItem sti = new SyncTaskItem();
        sti.setSyncTaskGroup("family");
        assertEquals("family", sti.getSyncTaskGroup());
    }

    @Test
    public void isRunningField_isSerialisedDespiteItsComment() {
        // "//Not save variables" sits above syncTaskIsRunning, but the
        // field is NOT transient — it rides the stream. Pin its presence.
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        Set<String> names = new HashSet<String>();
        for (ObjectStreamField f : osc.getFields()) {
            names.add(f.getName());
        }
        assertTrue("syncTaskIsRunning must stay a (non-transient) serial field",
                names.contains("syncTaskIsRunning"));
        assertTrue("isChecked must stay a (non-transient) serial field",
                names.contains("isChecked"));
    }

    @Test
    public void serialForm_fieldCountAndShapePinned() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        ObjectStreamField[] fields = osc.getFields();
        // The wire shape, counted from the live class (phase14 probe):
        // 47 booleans + 8 ints = 55 primitives, String/ArrayList
        // references as pinned below, zero longs/arrays.
        // phase34 SANCTIONED EXPECTATION EDIT (own-justified, per
        // MISSION_V3's "the value array + serial-form oracles grow"):
        // the new `syncOptionConflictPolicy` String field grows the
        // class descriptor to 105 fields / 50 references. Compat is
        // BOTH-directional with svUID staying 1L: OLD streams (104-field
        // descriptors) still deserialize — the missing field arrives
        // as Java null (deserialisation runs NO initialisers) and the
        // ACCESSOR's elvis normalises it to "OW" (witnessed red-first
        // by the fixture rows); OLD binaries reading NEW streams skip
        // the unknown matched-name field per standard
        // ObjectInputStream behaviour (same svUID on both sides).
        int booleans = 0;
        int ints = 0;
        int references = 0;
        int longs = 0;
        for (ObjectStreamField f : fields) {
            char tc = f.getTypeCode();
            if (tc == 'Z') booleans++;
            else if (tc == 'I') ints++;
            else if (tc == 'J') longs++;
            else if (tc == 'L' || tc == '[') references++;
        }
        assertEquals(47, booleans);
        assertEquals(8, ints);
        assertEquals(50, references);
        assertEquals(0, longs);
        assertEquals(105, fields.length);
    }

    @Test
    public void serialForm_conflictPolicyFieldIsInTheWire() {
        // phase34: the new field rides the stream under its exact
        // name, String-typed — and its non-appearance in an OLD
        // stream leaves the elvis-normalised "OW" default (that
        // read-back behaviour is pinned by the fixture rows; here we
        // pin the wire shape).
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        ObjectStreamField found = null;
        for (ObjectStreamField f : osc.getFields()) {
            if ("syncOptionConflictPolicy".equals(f.getName())) {
                found = f;
                break;
            }
        }
        assertNotNull("syncOptionConflictPolicy must be a serial field", found);
        assertEquals("Ljava/lang/String;", found.getTypeString());
        assertEquals("L", String.valueOf(found.getTypeCode()));
    }

    @Test
    public void filterLists_areArrayListStringReferencesInSerialForm() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncTaskItem.class);
        boolean sawFileFilter = false;
        boolean sawDirFilter = false;
        for (ObjectStreamField f : osc.getFields()) {
            if ("syncFileFilter".equals(f.getName())) {
                assertEquals("Ljava/util/ArrayList;", f.getTypeString());
                sawFileFilter = true;
            }
            if ("syncDirFilter".equals(f.getName())) {
                assertEquals("Ljava/util/ArrayList;", f.getTypeString());
                sawDirFilter = true;
            }
        }
        assertTrue(sawFileFilter);
        assertTrue(sawDirFilter);
    }

    @Test
    public void clone_carriesFullwidthKGroupAndIndependence() {
        SyncTaskItem sti = new SyncTaskItem("photo", true, false);
        sti.setSyncTaskGroup("grp");
        sti.getFileFilter().add("*.jpg");
        SyncTaskItem c = sti.clone();
        assertEquals("photo", c.getSyncTaskName());
        assertEquals("grp", c.getSyncTaskGroup());
        assertEquals(1, c.getFileFilter().size());
        c.getFileFilter().clear();
        c.setSyncTaskGroup("other");
        assertEquals(1, sti.getFileFilter().size());
        assertEquals("grp", sti.getSyncTaskGroup());
    }

    @Test
    public void utcConstructor_dstOffsetDefaultsToSixtyMinutes() {
        // UTC has no DST: both ctors leave the offset at the default 60
        SyncTaskItem a = new SyncTaskItem();
        assertEquals(SyncTaskItem.SYNC_OPTION_OFFSET_OF_DST_DEFAULT, a.getSyncOptionOffsetOfDst());
        assertEquals(60, a.getSyncOptionOffsetOfDst());
        SyncTaskItem b = new SyncTaskItem("n", true, false);
        assertEquals(60, b.getSyncOptionOffsetOfDst());
    }

    @Test
    public void dstConstructor_lordHoweUsesItsThirtyMinuteSaving() {
        TimeZone lh = TimeZone.getTimeZone("Australia/Lord_Howe");
        assertEquals("tzdb must resolve the zone (else this row is vacuous)",
                "Australia/Lord_Howe", lh.getID());
        TimeZone.setDefault(lh);
        try {
            SyncTaskItem sti = new SyncTaskItem();
            assertEquals("Lord Howe's 30-minute DST saving must flow through "
                    + "initOffsetOfDst (getDSTSavings(), not a hardcoded 60)",
                    30, sti.getSyncOptionOffsetOfDst());
        } finally {
            TimeZone.setDefault(savedTz);
        }
    }

    @Test
    public void dstConstructor_berlinUsesItsSixtyMinuteSaving() {
        TimeZone berlin = TimeZone.getTimeZone("Europe/Berlin");
        assertEquals("tzdb must resolve the zone (else this row is vacuous)",
                "Europe/Berlin", berlin.getID());
        TimeZone.setDefault(berlin);
        try {
            SyncTaskItem sti = new SyncTaskItem();
            assertEquals(60, sti.getSyncOptionOffsetOfDst());
        } finally {
            TimeZone.setDefault(savedTz);
        }
    }

    @Test
    public void stringConstants_wireValuesPinned() {
        // a representative set of the String constants that persist inside
        // the profile_v9 codec and schedule blobs — conversion must not
        // re-type or reorder these families
        assertEquals("M", SyncTaskItem.SYNC_TASK_TYPE_MIRROR);
        assertEquals("C", SyncTaskItem.SYNC_TASK_TYPE_COPY);
        assertEquals("X", SyncTaskItem.SYNC_TASK_TYPE_MOVE);
        assertEquals("S", SyncTaskItem.SYNC_TASK_TYPE_SYNC);
        assertEquals("A", SyncTaskItem.SYNC_TASK_TYPE_ARCHIVE);
        assertEquals("C", SyncTaskItem.SYNC_TASK_TYPE_DEFAULT);
        assertEquals("INT", SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL);
        assertEquals("EXT", SyncTaskItem.SYNC_FOLDER_TYPE_SDCARD);
        assertEquals("USB", SyncTaskItem.SYNC_FOLDER_TYPE_USB);
        assertEquals("SMB", SyncTaskItem.SYNC_FOLDER_TYPE_SMB);
        assertEquals("ZIP", SyncTaskItem.SYNC_FOLDER_TYPE_ZIP);
        assertEquals("", SyncTaskItem.SYNC_FOLDER_SMB_PORT_DEFAULT);
        assertEquals("1", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB1);
        assertEquals("2", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB201);
        assertEquals("3", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB211);
        assertEquals("4", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB212);
        assertEquals("5", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB214);
        assertEquals("5", SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_DEFAULT);
        assertEquals("3", SyncTaskItem.NETWORK_ERROR_RETRY_COUNT_DEFAULT);
        assertEquals("NORMAL", SyncTaskItem.ZIP_OPTION_COMP_LEVEL_DEFAULT);
        assertEquals("DEFLATE", SyncTaskItem.ZIP_OPTION_COMP_METHOD_DEFAULT);
        assertEquals("NONE", SyncTaskItem.ZIP_OPTION_ENCRYPT_DEFAULT);
        assertEquals("UTF-8", new SyncTaskItem().getTargetZipFileNameEncoding());
        assertEquals("GT", SyncTaskItem.FILTER_FILE_SIZE_TYPE_GREATER_THAN);
        assertEquals("LT", SyncTaskItem.FILTER_FILE_SIZE_TYPE_LESS_THAN);
        assertEquals("KiB", SyncTaskItem.FILTER_FILE_SIZE_UNIT_KIB);
        assertEquals("OLDER", SyncTaskItem.FILTER_FILE_DATE_TYPE_OLDER_THAN);
        assertEquals("NEWER", SyncTaskItem.FILTER_FILE_DATE_TYPE_NEWER_THAN);
    }

    @Test
    public void typeIndexHelpers_outOfRangeFallToNoneSentinels() {
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileSizeTypeByIndex(-1));
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileSizeTypeByIndex(3));
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileSizeUnitByIndex(-1));
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileSizeUnitByIndex(4));
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileDateTypeByIndex(-1));
        assertEquals("NONE", SyncTaskItem.getSyncFilterFileDateTypeByIndex(4));
        // NOTE: the unit helper's out-of-range sentinel is the SIZE type's
        // "NONE" (upstream copy-paste quirk, pinned verbatim)
        assertEquals(SyncTaskItem.FILTER_FILE_SIZE_TYPE_NONE,
                SyncTaskItem.getSyncFilterFileSizeUnitByIndex(99));
    }

    @Test
    public void defaults_areUpstreamValues_utc() {
        SyncTaskItem sti = new SyncTaskItem();
        assertEquals("", sti.getSyncTaskName());
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_DEFAULT, sti.getSyncTaskType());
        assertEquals(SyncTaskItem.SYNC_TASK_TYPE_COPY, sti.getSyncTaskType());
        assertTrue(sti.isSyncTaskAuto());
        assertEquals("", sti.getSyncTaskGroup());
        assertTrue(sti.isSyncTaskRunning() == false);
        assertEquals(new ArrayList<String>(), sti.getFileFilter());
        assertEquals(new ArrayList<String>(), sti.getDirFilter());
        assertEquals("DSC_%DATE%", sti.getArchiveRenameFileTemplate());
        assertEquals("%YEAR%", sti.getArchiveCreateDirectoryTemplate());
        assertEquals(5, sti.getArchiveRetentionPeriod()); // 180 days = list index 5
        assertEquals("4", sti.getArchiveSuffixOption());
        assertTrue(sti.isArchiveEnabled());
        assertTrue(sti.isArchiveUseRename());
        assertEquals(255, sti.getSyncOptionMaxFileNameLength());
        assertEquals("1", sti.getSyncFilterFileSizeValue());
        assertEquals("NONE", sti.getSyncFilterFileSizeType());
        assertEquals("BYTE", sti.getSyncFilterFileSizeUnit());
        assertEquals("1", sti.getSyncFilterFileDateValue());
        assertEquals("NONE", sti.getSyncFilterFileDateType());
        assertEquals(3, sti.getSyncOptionDifferentFileAllowableTime());
        assertTrue(sti.isSyncOptionDifferentFileBySize());
        assertTrue(sti.isSyncOptionDifferentFileByTime());
        assertEquals("3", sti.getSyncOptionRetryCount());
        assertTrue(sti.isSyncOptionSyncEmptyDirectory());
        assertTrue(sti.isSyncOptionSyncHiddenFile());
        assertTrue(sti.isSyncOptionSyncHiddenDirectory());
        assertTrue(sti.isSyncOptionSyncSubDirectory());
        assertTrue(sti.isSyncProcessRootDirFile());
        assertTrue(sti.isSyncConfirmOverrideOrDelete());
        assertTrue(sti.isSyncOptionConfirmNotExistsExifDate());
        assertFalse(sti.isSyncTestMode());
        assertEquals(SyncTaskItem.SYNC_TASK_TWO_WAY_OPTION_ASK_USER,
                sti.getSyncTwoWayConflictFileRule());
        assertEquals(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL, sti.getMasterFolderType());
        assertEquals(SyncTaskItem.SYNC_FOLDER_TYPE_INTERNAL, sti.getTargetFolderType());
        assertEquals(SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB214, sti.getMasterSmbProtocol());
        assertEquals(SyncTaskItem.SYNC_FOLDER_SMB_PROTOCOL_SMB214, sti.getTargetSmbProtocol());
        assertTrue(sti.isMasterSmbIpcSigningEnforced());
        assertTrue(sti.isTargetSmbIpcSigningEnforced());
        assertEquals(SyncTaskItem.SYNC_WIFI_STATUS_WIFI_CONNECT_ANY_AP,
                sti.getSyncOptionWifiStatusOption());
    }
}
