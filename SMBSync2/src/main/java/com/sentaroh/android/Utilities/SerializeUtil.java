package com.sentaroh.android.Utilities;

import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.util.ArrayList;

/**
 * Clean-room port of the Utilities-1.0.19 aar's SerializeUtil
 * (bytecode-recovered semantics, phase17 Stage A' leaf): a streaming
 * array codec. Census-verified: ZERO call sites anywhere today (app
 * AND surviving aar bytecode) — ported to complete the plan's
 * 13-leaf set; phase19+ ports may adopt it, so its wire format is
 * frozen now.
 *
 * Wire conventions frozen by oracle (SerializeUtilTest):
 * - null ARRAY   => int -1 sentinel;
 * - empty array  => int 0, nothing further;
 * - String[] null ELEMENT => byte 0 marker, non-null => byte 1 + UTF.
 */
public final class SerializeUtil {

    public static final String[] readArrayString(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        String[] result = null;
        if (lsz != -1) {
            result = new String[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readByte() == 0 ? null : input.readUTF();
            }
        }
        return result;
    }

    public static final void writeArrayString(ObjectOutput output, String[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                if (al[i] == null) {
                    output.writeByte(0);
                    continue;
                }
                output.writeByte(1);
                output.writeUTF(al[i]);
            }
        }
    }

    public static final long[] readArrayLong(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        long[] result = null;
        if (lsz != -1) {
            result = new long[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readLong();
            }
        }
        return result;
    }

    public static final void writeArrayLong(ObjectOutput output, long[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeLong(al[i]);
            }
        }
    }

    public static final int[] readArrayInt(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        int[] result = null;
        if (lsz != -1) {
            result = new int[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readInt();
            }
        }
        return result;
    }

    public static final void writeArrayInt(ObjectOutput output, int[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeInt(al[i]);
            }
        }
    }

    public static final boolean[] readArrayBoolean(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        boolean[] result = null;
        if (lsz != -1) {
            result = new boolean[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readBoolean();
            }
        }
        return result;
    }

    public static final void writeArrayBoolean(ObjectOutput output, boolean[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeBoolean(al[i]);
            }
        }
    }

    public static final float[] readArrayFloat(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        float[] result = null;
        if (lsz != -1) {
            result = new float[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readFloat();
            }
        }
        return result;
    }

    public static final void writeArrayFloat(ObjectOutput output, float[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeFloat(al[i]);
            }
        }
    }

    public static final double[] readArrayDouble(ObjectInput input) throws IOException {
        int lsz = input.readInt();
        double[] result = null;
        if (lsz != -1) {
            result = new double[lsz];
            for (int i = 0; i < lsz; ++i) {
                result[i] = input.readDouble();
            }
        }
        return result;
    }

    public static final void writeArrayDouble(ObjectOutput output, double[] al) throws IOException {
        int lsz = -1;
        if (al != null) {
            lsz = al.length != 0 ? al.length : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeDouble(al[i]);
            }
        }
    }

    public static final Object readArrayList(ObjectInput input) throws IOException, ClassNotFoundException {
        int lsz = input.readInt();
        ArrayList<Object> result = null;
        if (lsz != -1) {
            result = new ArrayList<Object>();
            for (int i = 0; i < lsz; ++i) {
                result.add(input.readObject());
            }
        }
        return result;
    }

    public static final void writeArrayList(ObjectOutput output, Object io) throws IOException {
        ArrayList<?> al = (ArrayList<?>) io;
        int lsz = -1;
        if (al != null) {
            lsz = al.size() != 0 ? al.size() : 0;
        }
        output.writeInt(lsz);
        if (lsz > 0) {
            for (int i = 0; i < lsz; ++i) {
                output.writeObject(al.get(i));
            }
        }
    }

    public static final String readUtf(ObjectInput input) throws IOException, ClassNotFoundException {
        if (input.readByte() == 0) {
            return null;
        }
        return input.readUTF();
    }

    public static final void writeUtf(ObjectOutput output, String str) throws IOException {
        if (str == null) {
            output.writeByte(0);
        } else {
            output.writeByte(1);
            output.writeUTF(str);
        }
    }
}
