package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutput;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for SerializeUtil (com.sentaroh.
 * android.Utilities — today inside the Utilities-1.0.19-noslf4j.aar
 * binary; phase17 ports it to source). Written RED-FIRST against a
 * classpath-shadowing mutant (scratch SerializeUtil emitting -2 as the
 * null-array marker — every cross pair failed as designed; transcript
 * in the phase17 commit message).
 *
 * Freezes the streaming-array codec used by the aar's remaining
 * serialising classes (the Externalizable writers/Readers of the zip
 * tree listings): the wire format is length-prefixed primitives with
 * TWO null conventions that must survive the port byte-for-byte:
 * - null ARRAY   => int -1 sentinel;
 * - empty array  => int 0 (writes nothing further);
 * - null ELEMENT inside String[] => byte 0 marker, non-null => byte 1
 *   + modified-UTF8.
 * Live-oracle note: no surviving aar class calls SerializeUtil and no
 * app class imports it (census: zero call sites both sides) — the
 * format matters for phase19+ ports that will adopt it; pinning now
 * keeps the port honest.
 */
public class SerializeUtilTest {

    private static byte[] serialize(java.util.function.Consumer<ObjectOutput> writer)
            throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            writer.accept(oos);
        }
        return bos.toByteArray();
    }

    private static ObjectInputStream in(byte[] b) throws Exception {
        return new ObjectInputStream(new ByteArrayInputStream(b));
    }

    @Test
    public void stringArray_nullRoundTripsThroughMinusOne() throws Exception {
        byte[] b = serialize(oos -> {
            try {
                SerializeUtil.writeArrayString(oos, null);
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        assertNull(SerializeUtil.readArrayString(in(b)));
    }

    @Test
    public void stringArray_emptyIsZero_notNull() throws Exception {
        byte[] b = serialize(oos -> {
            try {
                SerializeUtil.writeArrayString(oos, new String[0]);
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        String[] out = SerializeUtil.readArrayString(in(b));
        assertTrue(out != null && out.length == 0);
    }

    @Test
    public void stringArray_elementsPreserveNullMarkers() throws Exception {
        String[] src = {"alpha", null, "", "omega"};
        byte[] b = serialize(oos -> {
            try {
                SerializeUtil.writeArrayString(oos, src);
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        String[] out = SerializeUtil.readArrayString(in(b));
        assertEquals(4, out.length);
        assertEquals("alpha", out[0]);
        assertNull(out[1]);
        assertEquals("", out[2]);
        assertEquals("omega", out[3]);
    }

    @Test
    public void stringArray_wireShapeIsLengthThenMarkerUtf8Pairs() throws Exception {
        // byte-level pin: readInt()=2, then 1,utf8, 0-marker
        byte[] b = serialize(oos -> {
            try {
                SerializeUtil.writeArrayString(oos, new String[]{"a", null});
            } catch (Exception e) { throw new RuntimeException(e); }
        });
        try (ObjectInputStream ois = in(b)) {
            assertEquals(2, ois.readInt());
            assertEquals(1, ois.readByte());
            assertEquals("a", ois.readUTF());
            assertEquals(0, ois.readByte());
        }
    }

    @Test
    public void primitiveArrays_allSixPairsRoundTripWithSentinels() throws Exception {
        // long[]/int[]/boolean[]/float[]/double[] share the -1/0/+n
        // length convention; null in => -1 => null out
        byte[] bL = serialize(o -> { try { SerializeUtil.writeArrayLong(o, new long[]{-5L, 0L, 123456789012345L}); } catch (Exception e) { throw new RuntimeException(e);} });
        long[] outL = SerializeUtil.readArrayLong(in(bL));
        assertEquals(3, outL.length);
        assertEquals(123456789012345L, outL[2]);
        byte[] bLnull = serialize(o -> { try { SerializeUtil.writeArrayLong(o, null); } catch (Exception e) { throw new RuntimeException(e);} });
        assertNull(SerializeUtil.readArrayLong(in(bLnull)));

        byte[] bI = serialize(o -> { try { SerializeUtil.writeArrayInt(o, new int[]{Integer.MIN_VALUE, -1, 0, Integer.MAX_VALUE}); } catch (Exception e) { throw new RuntimeException(e);} });
        int[] outI = SerializeUtil.readArrayInt(in(bI));
        assertEquals(4, outI.length);
        assertEquals(Integer.MIN_VALUE, outI[0]);
        assertEquals(Integer.MAX_VALUE, outI[3]);

        byte[] bB = serialize(o -> { try { SerializeUtil.writeArrayBoolean(o, new boolean[]{true, false, true}); } catch (Exception e) { throw new RuntimeException(e);} });
        boolean[] outB = SerializeUtil.readArrayBoolean(in(bB));
        assertTrue(outB[0] && !outB[1] && outB[2]);

        byte[] bF = serialize(o -> { try { SerializeUtil.writeArrayFloat(o, new float[]{1.5f, -2.25f}); } catch (Exception e) { throw new RuntimeException(e);} });
        float[] outF = SerializeUtil.readArrayFloat(in(bF));
        assertEquals(1.5f, outF[0], 0f);
        assertEquals(-2.25f, outF[1], 0f);

        byte[] bD = serialize(o -> { try { SerializeUtil.writeArrayDouble(o, new double[]{Math.PI, -0.0d}); } catch (Exception e) { throw new RuntimeException(e);} });
        double[] outD = SerializeUtil.readArrayDouble(in(bD));
        assertEquals(Math.PI, outD[0], 0d);
        assertEquals(-0.0d, outD[1], 0d);

        byte[] bIn = serialize(o -> { try { SerializeUtil.writeArrayInt(o, new int[0]); } catch (Exception e) { throw new RuntimeException(e);} });
        assertEquals(0, SerializeUtil.readArrayInt(in(bIn)).length);
    }

    @Test
    public void arrayList_nullSentinelPlusElementRoundTrip() throws Exception {
        byte[] bNull = serialize(o -> { try { SerializeUtil.writeArrayList(o, null); } catch (Exception e) { throw new RuntimeException(e);} });
        assertNull(SerializeUtil.readArrayList(in(bNull)));

        ArrayList<Object> src = new ArrayList<>();
        src.add("x");
        src.add(Integer.valueOf(42));
        byte[] b = serialize(o -> { try { SerializeUtil.writeArrayList(o, src); } catch (Exception e) { throw new RuntimeException(e);} });
        @SuppressWarnings("unchecked")
        ArrayList<Object> out = (ArrayList<Object>) SerializeUtil.readArrayList(in(b));
        assertEquals(2, out.size());
        assertEquals("x", out.get(0));
        assertEquals(42, out.get(1));
    }

    @Test
    public void utf_nullMarkerAndValueRoundTrip() throws Exception {
        byte[] bNull = serialize(o -> { try { SerializeUtil.writeUtf(o, null); } catch (Exception e) { throw new RuntimeException(e);} });
        assertNull(SerializeUtil.readUtf(in(bNull)));
        byte[] b = serialize(o -> { try { SerializeUtil.writeUtf(o, "\u540c\u671f"); } catch (Exception e) { throw new RuntimeException(e);} });
        assertEquals("\u540c\u671f", SerializeUtil.readUtf(in(b)));
        // byte-level pin: 1-marker + modified UTF-8
        try (ObjectInputStream ois = in(b)) {
            assertEquals(1, ois.readByte());
            assertEquals("\u540c\u671f", ois.readUTF());
        }
    }

    @Test
    public void crossPair_thisPortsWriterIsTheReadersReader() throws Exception {
        // writeArrayString via a FRESH output stream, read back with
        // readArrayString — catches any asymmetry the byte-pins miss
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            SerializeUtil.writeArrayString(oos, new String[]{"one", null, "three"});
            SerializeUtil.writeArrayLong(oos, new long[]{1L});
            SerializeUtil.writeUtf(oos, "tail");
        }
        try (ObjectInputStream ois = in(bos.toByteArray())) {
            String[] sa = SerializeUtil.readArrayString(ois);
            assertEquals("three", sa[2]);
            assertNull(sa[1]);
            long[] la = SerializeUtil.readArrayLong(ois);
            assertEquals(1L, la[0]);
            assertEquals("tail", SerializeUtil.readUtf(ois));
        }
    }
}
