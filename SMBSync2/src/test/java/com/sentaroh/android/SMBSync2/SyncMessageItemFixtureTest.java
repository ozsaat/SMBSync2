package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.Test;

/**
 * phase16 PRE-CONVERSION serialisation fixture for SyncMessageItem.
 *
 * The committed fixture bytes (src/test/resources/fixtures/
 * sync-message-item-v1.ser) were produced by the CURRENT Java class on
 * branch phase16-kt-dtos, BEFORE the phase16 Kotlin conversion. The
 * conversion must deserialize the fixture and re-serialise it
 * BYTE-IDENTICALLY (serialVersionUID 1L + the exact 7 msg* field names
 * pinned by SyncMessageItemTest; the fixture is the old-writer→new-reader
 * byte proof on top of the shape pins).
 *
 * This file is additions-only evidence; pre-existing test lines are not
 * edited in this change.
 */
public class SyncMessageItemFixtureTest {

    private static SyncMessageItem fromFixture() throws Exception {
        InputStream in = SyncMessageItemFixtureTest.class.getResourceAsStream(
                "/fixtures/sync-message-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        try (ObjectInputStream ois = new ObjectInputStream(in)) {
            Object o = ois.readObject();
            assertTrue("fixture must deserialize as SyncMessageItem, got " + o.getClass(),
                    o instanceof SyncMessageItem);
            return (SyncMessageItem) o;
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
        InputStream in = SyncMessageItemFixtureTest.class.getResourceAsStream(
                "/fixtures/sync-message-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    @Test
    public void fixtureDeserializes_withAccessorValuesIntact() throws Exception {
        SyncMessageItem mi = fromFixture();
        assertEquals("MSGCAT", mi.getCategory());
        assertEquals("2026/12/04", mi.getDate());
        assertEquals("10:11:12", mi.getTime());
        assertEquals("the-title", mi.getTitle());
        assertEquals("the body with spaces", mi.getMessage());
        assertEquals("/storage/emulated/0/fixture", mi.getPath());
        assertEquals("INFO", mi.getType());
    }

    @Test
    public void reserialisation_isByteIdenticalToPreconversionFixture() throws Exception {
        byte[] fixture = fixtureBytes();
        byte[] rewritten = serialize(fromFixture());
        assertEquals("re-serialised stream must be byte-identical to the "
                + "pre-conversion fixture",
                java.util.Arrays.toString(fixture), java.util.Arrays.toString(rewritten));
    }
}
