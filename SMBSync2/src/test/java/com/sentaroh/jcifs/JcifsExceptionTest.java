package com.sentaroh.jcifs;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.ObjectStreamField;
import java.lang.reflect.Field;

import org.junit.Test;

/**
 * phase13 behaviour-freeze oracle for JcifsException — written and observed
 * RED-FIRST (against deliberate mutations of the pre-conversion Java class)
 * BEFORE the Java→Kotlin conversion of this class. The pin set:
 *
 * - the serial form: serialVersionUID 5966004473207908418L plus the EXACT
 *   wire field set the Java serialisation contract encodes (mNtStatus:int,
 *   mException:Throwable, mMessage:String — ObjectStreamClass is the
 *   byte-level witness; a data class, a rename, or a field-type change
 *   alters this shape silently);
 * - semantic behaviour: the Throwable-ctor must store a NEW wrapper
 *   Exception sharing the original's message/stackTrace (never the original
 *   object) with the passed cause; getMessage()/getCause() are fed by the
 *   stored fields (not the inherited detailMessage); the -1 sentinel of the
 *   String ctor; and the toString() quirk (Throwable.toString() routes
 *   through the OVERRIDDEN getMessage(), so the message renders even
 *   though the inherited detailMessage stays null);
 * - the COMMITTED fixture: bytes written by the PRE-conversion Java class
 *   (src/test/resources/fixtures/jcifs-exception-v1.ser, produced from the
 *   clean-room reference on this branch) — the converted class must
 *   deserialize it AND re-serialise it byte-identically. Doctrine:
 *   self-round-trip proves nothing about format compatibility; only
 *   old-writer→new-reader bytes do.
 *
 * Oracles never follow the code they pin: this file is additions-only
 * evidence and is NOT edited in the conversion commit.
 */
public class JcifsExceptionTest {

    private static JcifsException fromFixture() throws Exception {
        InputStream in = JcifsExceptionTest.class.getResourceAsStream(
                "/fixtures/jcifs-exception-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        try (ObjectInputStream ois = new ObjectInputStream(in)) {
            Object o = ois.readObject();
            assertTrue("fixture must deserialize as JcifsException, got " + o.getClass(),
                    o instanceof JcifsException);
            return (JcifsException) o;
        }
    }

    private static byte[] readFixtureBytes() throws Exception {
        InputStream in = JcifsExceptionTest.class.getResourceAsStream(
                "/fixtures/jcifs-exception-v1.ser");
        assertNotNull(in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    // --- serial-form pins ------------------------------------------------------

    @Test
    public void serialVersionUidIsPinned() throws Exception {
        Field f = JcifsException.class.getDeclaredField("serialVersionUID");
        f.setAccessible(true);
        assertEquals("serialVersionUID must stay pinned for the " +
                        ":Notify process boundary (and old-writer->new-reader)",
                5966004473207908418L, f.getLong(null));
    }

    @Test
    public void objectStreamClassPinsWireFieldNamesOrderAndTypes() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(JcifsException.class);
        assertEquals(5966004473207908418L, osc.getSerialVersionUID());
        ObjectStreamField[] fields = osc.getFields();
        assertEquals(3, fields.length);
        // wire order is primitives first, then object fields by name
        assertEquals("mNtStatus", fields[0].getName());
        assertEquals(int.class, fields[0].getType());
        assertEquals('I', fields[0].getTypeCode());
        assertEquals("mException", fields[1].getName());
        assertEquals(Throwable.class, fields[1].getType());
        assertEquals('L', fields[1].getTypeCode());
        assertEquals("mMessage", fields[2].getName());
        assertEquals(String.class, fields[2].getType());
        assertEquals('L', fields[2].getTypeCode());
    }

    // --- behaviour pins ---------------------------------------------------------

    @Test
    public void throwableCtorStoresNewWrapperNotTheOriginal() throws Exception {
        RuntimeException original = new RuntimeException("Access is denied.");
        IllegalStateException theCause = new IllegalStateException("root cause");
        JcifsException e = new JcifsException(original, 0xC0000022, theCause);
        // the stored mException must be a NEW wrapper (Exception sharing the
        // original's message and stackTrace) — NOT the original throwable
        Field f = JcifsException.class.getDeclaredField("mException");
        f.setAccessible(true);
        Object stored = f.get(e);
        assertTrue("stored mException must be an Exception, was " +
                        (stored == null ? "null" : stored.getClass()),
                stored instanceof Exception);
        assertTrue("stored mException must NOT be the original throwable object",
                stored != original);
        assertEquals("wrapper shares the original's message",
                "Access is denied.", ((Exception) stored).getMessage());
        assertSame("wrapper carries the passed cause", theCause, ((Exception) stored).getCause());
        assertArrayEquals("wrapper copies the original's stackTrace",
                original.getStackTrace(), ((Throwable) stored).getStackTrace());
    }

    @Test
    public void gettersAreFedByStoredFieldsNotInheritedDetailMessage() {
        JcifsException e = new JcifsException(new RuntimeException("boom"),
                0xC0000022, null);
        assertEquals(0xC0000022, e.getNtStatus());
        assertEquals("boom", e.getMessage());
        assertNull("cause was null at construction", e.getCause());
    }

    @Test
    public void stringCtorUsesMinusOneSentinelAndToStringQuirk() {
        JcifsException e = new JcifsException("JcifsAuth is null.");
        assertEquals(-1, e.getNtStatus());
        assertEquals("JcifsAuth is null.", e.getMessage());
        // quirk: Throwable.toString() renders the OVERRIDDEN getMessage()
        // (the stored mMessage) even though the inherited detailMessage is
        // null (implicit super() in the String ctor) — user-facing log lines
        // depend on this
        assertEquals("com.sentaroh.jcifs.JcifsException: JcifsAuth is null.",
                e.toString());
        // and with a null String the same override leaves toString bare
        JcifsException n = new JcifsException((String) null);
        assertNull(n.getMessage());
        assertEquals("com.sentaroh.jcifs.JcifsException", n.toString());
    }

    // --- old-writer → new-reader: the committed fixture ---------------------------

    @Test
    public void fixtureDeserializesWithPinnedBehaviour() throws Exception {
        JcifsException e = fromFixture();
        assertEquals(-1073741790, e.getNtStatus()); // 0xC0000022 as signed int
        assertEquals("Access is denied.", e.getMessage());
        assertNotNull(e.getCause());
        assertEquals("root cause", e.getCause().getMessage());
    }

    @Test
    public void deserializedFixtureReSerializesByteIdentical() throws Exception {
        // the strongest pin: the committed PRE-conversion bytes must
        // deserialize under the (converted) class AND re-serialise to the
        // byte-identical stream — any field-name/type/order or svUID drift
        // changes the emitted class descriptor and fails HERE. The nested
        // stackTrace bytes ride inside mException's fields and are
        // restored+rewritten verbatim (verified deterministic pre-landing).
        JcifsException e = fromFixture();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(e);
        }
        assertArrayEquals(readFixtureBytes(), bos.toByteArray());
    }
}
