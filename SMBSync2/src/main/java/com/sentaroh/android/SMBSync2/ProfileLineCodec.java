/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

/**
 * phase26 precondition extraction (MISSION_V2: "extract the pure profile
 * codec (convertToCodeChar/SpecChar + field-array builder) with golden-line
 * fixtures BEFORE the v10 change"): the PROFILE LINE format's escape codec,
 * moved verbatim out of SyncTaskUtil's private statics so the v10 reader
 * ladders and their oracles can exercise the codec on the pure-JVM seam.
 *
 * BEHAVIOUR-NEUTRAL MOVE, not a rewrite: the escape semantics are the
 * frozen upstream wire format — square brackets collide with the v9-and-
 * earlier list-section delimiters ([...]...]), so they are mapped to
 * U+0001/U+0002 control chars on write and back on read. The ugly
 * repeated-replace loops are preserved EXACTLY (they terminate; a naive
 * String.replace(one-pass) rewrite would be a behaviour change).
 *
 * Binary-compat note: SyncTaskUtil's private methods simply delegate
 * here; nothing serialised or reflected references them.
 */
final class ProfileLineCodec {

    private ProfileLineCodec() {
    }

    /**
     * Decode side: U+0001 -> '[', U+0002 -> ']'. Used for every profile
     * field value on read. Preserves the upstream empty/null contract:
     * null or empty input yields "" (never null).
     */
    static String convertToSpecChar(String in) {
        if (in == null || in.length() == 0) return "";
        boolean cont = true;
        String out = in;
        while (cont) {
            if (out.indexOf("\u0001") >= 0) out = out.replace("\u0001", "[");
            else cont = false;
        }

        cont = true;
        while (cont) {
            if (out.indexOf("\u0002") >= 0) out = out.replace("\u0002", "]");
            else cont = false;
        }

        return out;
    }

    /**
     * Encode side: '[' -> U+0001, ']' -> U+0002. Used for every profile
     * field value on write.
     */
    static String convertToCodeChar(String in) {
        if (in == null || in.length() == 0) return "";
        boolean cont = true;
        String out = in;
        while (cont) {
            if (out.indexOf("[") >= 0) out = out.replace("[", "\u0001");
            else cont = false;
        }

        cont = true;
        while (cont) {
            if (out.indexOf("]") >= 0) out = out.replace("]", "\u0002");
            else cont = false;
        }
        return out;
    }

    /**
     * The field-array builder every VER7+ reader variant begins with:
     * tab-split the payload into a fixed 200-slot array, decoding each
     * element. Missing/partial lines leave "" in the tail slots — the
     * "end"-sentinel and guard-clause readers depend on that. Null
     * elements become "" exactly as the inline loops did.
     */
    static String[] buildDecodedFieldArray(String pl, int capacity) {
        String[] tmp_pl = pl.split("\t");
        String[] parm = new String[capacity];
        for (int i = 0; i < capacity; i++) parm[i] = "";
        for (int i = 0; i < tmp_pl.length; i++) {
            if (tmp_pl[i] == null) parm[i] = "";
            else parm[i] = convertToSpecChar(tmp_pl[i]);
        }
        return parm;
    }
}
