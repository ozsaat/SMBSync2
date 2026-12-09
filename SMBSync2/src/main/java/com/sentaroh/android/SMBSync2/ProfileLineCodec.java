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

    /**
     * phase26 (commit D): the version-router predicates for profile
     * header lines. "PROF 10" is SEVEN characters — every raw
     * substring(6) site became version-aware through
     * stripProfilePayload(), and every startsWith ladder checks
     * VER10 FIRST because "PROF 1" is a PREFIX of "PROF 10". Routing
     * is by RECOGNISED VERSION PREFIX only, never by ciphertext
     * sniffing. Pure-JVM so the router is pinned by
     * ProfileLineCodecRouterTest without Android.
     */
    static String profileVersionPrefixOf(String pl) {
        if (pl == null) return "";
        // VER10 must be tested before VER1 — "PROF 1" is a prefix of "PROF 10"
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER10)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER10;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER9)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER9;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER8)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER8;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER7)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER7;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER6)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER6;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER5)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER5;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER4)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER4;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER3)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER3;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER2)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER2;
        if (pl.startsWith(com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER1)) return com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROF_VER1;
        return "";
    }

    /**
     * Strip a recognised PROF-version prefix from a header line
     * ("PROF 9ENCxxx" -> "ENCxxx", "PROF 10DEC" -> "DEC"). Unknown
     * prefixes return the line unchanged (caller guards already
     * rejected them).
     */
    static String stripProfilePayload(String pl) {
        String pre = profileVersionPrefixOf(pl);
        if (pre.equals("")) return pl;
        return pl.substring(pre.length());
    }

    /**
     * phase26-review: the internal-store file selector between the
     * v10 file and the v9 SAFETY COPY, made RECENCY-AWARE (mtime).
     *
     * The phase26 landing picked v10 on EXISTENCE alone. That is
     * correct for the designed story (v10 written by the new writer,
     * v9 copy never touched after migration), but the downgrade-edit-
     * reupgrade arc breaks it: after a downgrade, the OLD binary keeps
     * profile_v9.txt as its LIVE store (upstream resaves it while
     * running); on re-upgrade, existence-only selection resurrects the
     * STALE pre-downgrade v10 file and the user's downgrade-era edits
     * silently vanish. Newest-mtime wins on BOTH sides: fresh v10
     * (the common case) still wins; a v9 copy edited later wins over
     * the abandoned v10. Files lacking mtime metadata equal 0 — never
     * preferred over a file with a real mtime.
     */
    static String selectInternalProfileFile(long v10_millis, long v9_millis) {
        String v10_name = com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROFILE_FILE_NAME_V10;
        String v9_name = com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_PROFILE_FILE_NAME_V9;
        if (v10_millis <= 0 && v9_millis <= 0) return "";
        if (v10_millis <= 0) return v9_name;
        if (v9_millis <= 0) return v10_name;
        return v9_millis > v10_millis ? v9_name : v10_name;
    }
}
