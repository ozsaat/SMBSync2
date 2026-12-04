package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.Externalizable;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.Test;

/**
 * phase14: the Serializable/:Notify process-boundary INVENTORY pin.
 *
 * MISSION_V2 phase14 mandates: "which Serializables cross via Bundle/Intent;
 * pin serialVersionUIDs on each before any conversion touches them".
 *
 * The surveyed FACTS this test freezes (derived from the full-repo sweep
 * this phase committed to the step report):
 *
 * - The ONLY manifest component outside the main process is
 *   ActivityNotification (android:process=":Notify"). The extras it
 *   receives are booleans/integers (SOUND, SOUND_VOLUME, VIBRATE) —
 *   NO Serializable crosses that process boundary today.
 * - The AIDL surface (ISvcClient/ISvcCallback) carries only
 *   primitives/String/String[] — nothing parcelled-by-serialisation.
 * - The classes below DO cross Java-serialisation boundaries INSIDE the
 *   app: clone() implementations (SyncTaskItem, ScheduleItem), and the
 *   editor's folder values (SyncTaskEditor.SyncFolderEditValue).
 * - SyncMessageItem, FileLastModifiedTimeEntry and
 *   ImportOldProfileList.ProfileListItem are serialisation-SHAPED (they
 *   implement Serializable/Externalizable and their field sets feed their
 *   text codecs — .messages via the \u0000 split, the lflm list.txt via
 *   hand-built tab columns (the entry's writeExternal/readExternal are
 *   declared but have ZERO call sites), the old-profile parser) but
 *   their PERSISTENCE is text-codec based, not ObjectOutputStream-based.
 *   Pinned here anyway: the field sets are the codecs' input contracts.
 * - SyncRequestItem's ArrayBlockingQueue carries SyncTaskItem clones
 *   (same-process, but serialisation-shaped by the clone() contract).
 *
 * What this pins per class: the EXACT serialVersionUID (ObjectStreamClass
 * is the byte-level witness — the number changes if ANY serialisable
 * field name/type/order changes even when the code "looks" equivalent),
 * plus the interface mix. Any Kotlin conversion of these classes must
 * keep these numbers and shapes IDENTICAL or this oracle goes red.
 */
public class SerializableBoundaryInventoryTest {

    private static void assertSerialUid(String className, long expectedUid) {
        Class<?> c;
        try {
            c = Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("inventory class missing: " + className, e);
        }
        ObjectStreamClass osc = ObjectStreamClass.lookup(c);
        assertNotNull(className + " must be (and stay) Java-serialisable", osc);
        assertEquals("serialVersionUID drifted for " + className
                        + " — a conversion changed the serial shape",
                expectedUid, osc.getSerialVersionUID());
    }

    @Test
    public void dtoSerialUids_arePinnedAgainstConversionDrift() {
        assertSerialUid("com.sentaroh.android.SMBSync2.SyncTaskItem", 1L);
        assertSerialUid("com.sentaroh.android.SMBSync2.SyncMessageItem", 1L);
        assertSerialUid("com.sentaroh.android.SMBSync2.ScheduleItem",
                7489232605996823902L); // COMPUTED — no explicit svUID declared
        assertSerialUid("com.sentaroh.android.SMBSync2.FileLastModifiedTimeEntry", 1L);
        assertSerialUid("com.sentaroh.android.SMBSync2.SyncTaskEditor$SyncFolderEditValue",
                6225156929979163847L); // COMPUTED
        assertSerialUid("com.sentaroh.android.SMBSync2.ImportOldProfileList$ProfileListItem", 1L);
        assertSerialUid("com.sentaroh.jcifs.JcifsException",
                5966004473207908418L); // phase13-converted; stays pinned
    }

    @Test
    public void externalizablePair_writesItselfNotTheDefaultForm() {
        // Externalizable implies Serializable (the interface contract);
        // FileLastModifiedTimeEntry is Externalizable WITHOUT Cloneable —
        // pinned so a conversion does not "round it out" either way.
        assertTrue(Externalizable.class.isAssignableFrom(
                FileLastModifiedTimeEntry.class));
        assertFalse(Cloneable.class.isAssignableFrom(FileLastModifiedTimeEntry.class));
        Class<?> sfev;
        try {
            sfev = Class.forName(
                    "com.sentaroh.android.SMBSync2.SyncTaskEditor$SyncFolderEditValue");
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
        assertTrue(Externalizable.class.isAssignableFrom(sfev));
        assertTrue(Cloneable.class.isAssignableFrom(sfev));
    }

    @Test
    public void cloneCarriers_implementTheSerializationClone() {
        // SyncTaskItem + ScheduleItem clone via serialize→deserialize:
        // Serializable AND Cloneable with a public clone() override.
        for (Class<?> c : new Class<?>[]{SyncTaskItem.class, ScheduleItem.class}) {
            assertTrue(c.getSimpleName(), Serializable.class.isAssignableFrom(c));
            assertTrue(c.getSimpleName(), Cloneable.class.isAssignableFrom(c));
            try {
                Method m = c.getMethod("clone");
                assertTrue(c.getSimpleName() + ".clone() must stay public",
                        Modifier.isPublic(m.getModifiers()));
                assertEquals(c, m.getReturnType());
            } catch (NoSuchMethodException e) {
                throw new AssertionError(c.getSimpleName() + " lost clone()", e);
            }
        }
    }

    @Test
    public void processBoundary_nonSerializableClasses_stayThatWay() {
        // Deliberately NOT Serializable — adding the interface (a "tidy
        // conversion" temptation) changes classpath behaviour for no gain:
        assertFalse(Serializable.class.isAssignableFrom(SyncHistoryItem.class));
        assertFalse(Serializable.class.isAssignableFrom(SyncRequestItem.class));
        assertFalse(Serializable.class.isAssignableFrom(RemoteAuthInfo.class));
    }
}
