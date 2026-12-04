package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for SyncMessageItem — written and observed
 * RED-FIRST (against a deliberately mutated copy) BEFORE any phase16
 * conversion touches it.
 *
 * Pins:
 * - the 7-arg ctor → accessor mapping (positional order is the wire
 *   contract: the .messages file's split("\u0000") columns feed this ctor
 *   in CommonUtilities.saveMsgList/loadMsgList);
 * - toString()'s concatenation order (cat date time title PATH body type —
 *   note path before body, an easy transpose to miss);
 * - the serial form: serialVersionUID 1L + exactly the 7 String fields
 *   under these exact names (Kotlin data-class/property renames shift
 *   ObjectStreamClass silently);
 * - round-trip fidelity.
 */
public class SyncMessageItemTest {

    private static SyncMessageItem sample() {
        return new SyncMessageItem("CAT", "2026/12/04", "10:11:12",
                "the-title", "the body", "/storage/emulated/0/x", "TYPE");
    }

    @Test
    public void ctorMapsPositionalArgsToAccessors() {
        SyncMessageItem mi = sample();
        assertEquals("CAT", mi.getCategory());
        assertEquals("2026/12/04", mi.getDate());
        assertEquals("10:11:12", mi.getTime());
        assertEquals("the-title", mi.getTitle());
        assertEquals("the body", mi.getMessage());
        assertEquals("/storage/emulated/0/x", mi.getPath());
        assertEquals("TYPE", mi.getType());
    }

    @Test
    public void toString_concatenationOrderIsPinned() {
        assertEquals(
                "CAT 2026/12/04 10:11:12 the-title /storage/emulated/0/x the body TYPE",
                sample().toString());
    }

    @Test
    public void serialForm_uidAndFieldNamesArePinned() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(SyncMessageItem.class);
        assertEquals(1L, osc.getSerialVersionUID());
        java.io.ObjectStreamField[] fields = osc.getFields();
        assertEquals(7, fields.length);
        String[] names = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            assertEquals("every field must be a String reference",
                    String.class, fields[i].getType());
            names[i] = fields[i].getName();
        }
        java.util.Arrays.sort(names);
        assertEquals(java.util.Arrays.toString(names),
                "[msgBody, msgCat, msgDate, msgPath, msgTime, msgTitle, msgType]");
    }

    @Test
    public void serialisation_roundTripPreservesAccessorValues() throws Exception {
        SyncMessageItem original = sample();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(original);
        oos.close();

        ObjectInputStream ois = new ObjectInputStream(
                new ByteArrayInputStream(bos.toByteArray()));
        SyncMessageItem restored = (SyncMessageItem) ois.readObject();
        ois.close();

        assertEquals(original.getCategory(), restored.getCategory());
        assertEquals(original.getDate(), restored.getDate());
        assertEquals(original.getTime(), restored.getTime());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getMessage(), restored.getMessage());
        assertEquals(original.getPath(), restored.getPath());
        assertEquals(original.getType(), restored.getType());
        assertEquals(original.toString(), restored.toString());
    }

    @Test
    public void serializable_interfacePresent() {
        assertTrue(Serializable.class.isAssignableFrom(SyncMessageItem.class));
    }
}
