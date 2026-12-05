package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.InvalidClassException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.Test;

/**
 * phase16 PRE-CONVERSION serialisation fixture for
 * FileLastModifiedTimeEntry (Externalizable, serialVersionUID 1L).
 *
 * The committed fixture bytes (src/test/resources/fixtures/
 * file-last-modified-time-entry-v1.ser) were produced by the CURRENT
 * Java class on branch phase16-kt-dtos, BEFORE the phase16 Kotlin
 * conversion. Because the class is Externalizable, the fixture is the
 * class descriptor + the raw writeExternal output (UTF path + long +
 * long) — the ONLY Java-serialisation bytes this class has ever emitted
 * (its .txt persistence is the hand-built tab-column codec; the
 * boundary inventory records writeExternal/readExternal have zero live
 * call sites — this fixture keeps the vestigial wire honest anyway).
 *
 * Honest quirk pinned: the Java class has NO no-arg constructor, so
 * DESERIALIZATION of these bytes throws InvalidClassException
 * ("no valid constructor") — verified against the pre-conversion class
 * (probe result: a package-private no-arg ctor also fails the read;
 * only a PUBLIC one flips failure to success). A Kotlin conversion that
 * "helpfully" gives all constructor parameters default values would
 * make KGP emit a synthetic no-arg constructor and silently TURN THIS
 * READ FAILURE INTO A READ SUCCESS — a wire-behaviour change. The pin
 * below fails loudly if that happens.
 *
 * This file is additions-only evidence; pre-existing test lines are not
 * edited in this change.
 */
public class FileLastModifiedTimeEntryFixtureTest {

    private static byte[] fixtureBytes() throws Exception {
        InputStream in = FileLastModifiedTimeEntryFixtureTest.class.getResourceAsStream(
                "/fixtures/file-last-modified-time-entry-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    private static byte[] serialize(Object o) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(o);
        oos.close();
        return bos.toByteArray();
    }

    @Test
    public void deserRequiresValidConstructor_quirkIsPreserved() throws Exception {
        // the byte-identity twin: writing the same entry must reproduce
        // the fixture exactly (descriptor + writeExternal output)
        byte[] fixture = fixtureBytes();
        byte[] rewritten = serialize(new FileLastModifiedTimeEntry(
                "/storage/emulated/0/fixture/lflm.txt", 1234567890123L, 9876543210987L, true));
        assertEquals("re-serialised stream must be byte-identical to the "
                + "pre-conversion fixture (descriptor + writeExternal bytes)",
                java.util.Arrays.toString(fixture), java.util.Arrays.toString(rewritten));

        // and the read side must KEEP failing exactly as the Java class
        // did — a no-valid-constructor InvalidClassException (the class
        // gained a no-arg ctor ⇒ this pin goes red)
        try (ObjectInputStream ois = new ObjectInputStream(
                FileLastModifiedTimeEntryFixtureTest.class.getResourceAsStream(
                        "/fixtures/file-last-modified-time-entry-v1.ser"))) {
            ois.readObject();
            fail("deserializing FileLastModifiedTimeEntry must throw "
                    + "InvalidClassException (no valid constructor) — the "
                    + "pre-conversion behaviour");
        } catch (InvalidClassException e) {
            assertTrue("expected the no-valid-constructor failure, got: " + e.getMessage(),
                    e.getMessage() != null && e.getMessage().contains("constructor"));
        }
    }
}
