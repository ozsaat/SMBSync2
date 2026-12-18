/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * phase26 Commit D router oracle: the PROF 9 -> PROF 10 version router
 * (MISSION_V2 phase26 "route by recognisable version prefix, never
 * ciphertext sniffing"; the plan's own trap list: "'PROF 10' is 7 chars
 * so every substring(6)-style site needs version-aware handling; check
 * VER10 first in startsWith ladders").
 *
 * Pins ProfileLineCodec.profileVersionPrefixOf/stripProfilePayload —
 * the pure seam the three reader ladders in SyncTaskUtil delegate to
 * (import prof_pre chain, internal decrypt ladder, filename selection,
 * isSyncTaskListFileEncrypted/OldFormat, promptPasswordForImport).
 *
 * Red-first evidence: the killOrder mutant (drop the VER10-before-VER1
 * ordering by testing VER1 first) turns v10Prefix_beats_v9prefixAlias
 * red ("PROF 1" is a PREFIX of "PROF 10"); the substring(6) retro
 * mutant (strip fixed 6 chars) turns tenCharLiteral_stripsSevenChars
 * red. Both replayed red, restored green.
 */
public class ProfileLineCodecRouterTest {

    // ---- profileVersionPrefixOf --------------------------------------------------

    @Test
    public void v10Prefix_beats_v9prefixAlias() {
        // "PROF 1" is a PREFIX of "PROF 10" — the router MUST return
        // the full seven-char VER10 for a v10 line. A reversed ladder
        // (VER1 first) would classify v10 traffic as v1 and hand the
        // v9/v1 decrypt paths a 7-char-prefixed envelope they cannot
        // open (and lose the "0" payload byte).
        assertEquals("PROF 10", ProfileLineCodec.profileVersionPrefixOf("PROF 10AbCdEf"));
        assertEquals("PROF 9", ProfileLineCodec.profileVersionPrefixOf("PROF 9AbCdEf"));
        assertEquals("PROF 1", ProfileLineCodec.profileVersionPrefixOf("PROF 1AbCdEf"));
    }

    @Test
    public void allTenVersions_recognised() {
        for (int v = 1; v <= 10; v++) {
            String lit = "PROF " + v;
            assertEquals(lit, ProfileLineCodec.profileVersionPrefixOf(lit + "zz"));
        }
    }

    @Test
    public void unknownLines_returnEmptyPrefix() {
        assertEquals("", ProfileLineCodec.profileVersionPrefixOf(null));
        assertEquals("", ProfileLineCodec.profileVersionPrefixOf(""));
        assertEquals("", ProfileLineCodec.profileVersionPrefixOf("S\tDefault\t..."));
        assertEquals("", ProfileLineCodec.profileVersionPrefixOf("PROF"));
        assertEquals("", ProfileLineCodec.profileVersionPrefixOf("PROF "));
        // FROZEN UPSTREAM SEMANTICS: a hypothetical "PROF 11" line
        // matches the "PROF 1" prefix — identical to the original
        // startsWith ladders (every PRO line routed by longest-
        // recognised-prefix of the KNOWN set; "PROF 11" is not a v10
        // line because 10 precedes it in the ladder and the literal
        // is "PROF 10" exactly). Pinned so a "cleanup" cannot silently
        // change routing for legacy quirk lines.
        assertEquals("PROF 1", ProfileLineCodec.profileVersionPrefixOf("PROF 11zz"));
    }

    @Test
    public void encDecHeaders_routeByPayloadNotSniffing() {
        // The isSyncTaskListFileEncrypted/OldFormat + import-prompt
        // sites call the router on HEADER lines ("PROF v" + ENC/DEC +
        // optional b64). Both v9 and v10 headers must resolve.
        assertEquals("PROF 10", ProfileLineCodec.profileVersionPrefixOf("PROF 10ENCaGVsbG8="));
        assertEquals("PROF 10", ProfileLineCodec.profileVersionPrefixOf("PROF 10DEC"));
        assertEquals("PROF 9", ProfileLineCodec.profileVersionPrefixOf("PROF 9ENCaGVsbG8="));
        assertEquals("PROF 9", ProfileLineCodec.profileVersionPrefixOf("PROF 9DEC"));
        // byte-identity with the frozen literals
        assertEquals(Constants.SMBSYNC2_PROF_VER10, "PROF 10");
        assertEquals(Constants.SMBSYNC2_PROF_VER9, "PROF 9");
        // CURRENT_* flipped by phase26-D: writer emits v10
        assertEquals(Constants.CURRENT_SMBSYNC2_PROFILE_VERSION, Constants.SMBSYNC2_PROF_VER10);
        assertEquals(Constants.CURRENT_SMBSYNC2_PROFILE_FILE_NAME, "profile_v10.txt");
    }

    // ---- stripProfilePayload -----------------------------------------------------

    @Test
    public void tenCharLiteral_stripsSevenChars() {
        // The exact substring(6) retro mutant: a v10 line stripped by 6
        // leaves a leading "0" glued to the envelope — decode then
        // fails (Base64 corruption) instead of routing to the v10
        // engine. Seven chars must come off.
        assertEquals("AbCdEf", ProfileLineCodec.stripProfilePayload("PROF 10AbCdEf"));
        assertEquals("ENCaGVsbG8=", ProfileLineCodec.stripProfilePayload("PROF 10ENCaGVsbG8="));
        assertEquals("DEC", ProfileLineCodec.stripProfilePayload("PROF 10DEC"));
    }

    @Test
    public void nineAndBelow_stripSixChars() {
        assertEquals("AbCdEf", ProfileLineCodec.stripProfilePayload("PROF 9AbCdEf"));
        assertEquals("AbCdEf", ProfileLineCodec.stripProfilePayload("PROF 1AbCdEf"));
        assertEquals("ENC", ProfileLineCodec.stripProfilePayload("PROF 8ENC"));
    }

    @Test
    public void unknownPrefix_passesLineThroughUnchanged() {
        assertEquals("S\tDefault\t...", ProfileLineCodec.stripProfilePayload("S\tDefault\t..."));
        assertEquals("", ProfileLineCodec.stripProfilePayload(""));
        // "PROF 11zz" carries the recognised "PROF 1" prefix (frozen
        // upstream prefix-routing semantics, pinned above) — stripping
        // removes exactly those 6 chars, leaving "1zz".
        assertEquals("1zz", ProfileLineCodec.stripProfilePayload("PROF 11zz"));
    }

    @Test
    public void stripThenRoute_roundTripsEveryVersion() {
        // For every version: prefix(strip(line)) == prefix(line) and
        // prefix + strip(line) == line — the invariant the reader
        // ladders' "prof_pre + dec_str" reconstruction relies on.
        for (int v = 1; v <= 10; v++) {
            String line = "PROF " + v + "payload-bytes";
            String pre = ProfileLineCodec.profileVersionPrefixOf(line);
            String stripped = ProfileLineCodec.stripProfilePayload(line);
            assertEquals(pre + stripped, line);
            assertEquals(pre, ProfileLineCodec.profileVersionPrefixOf(pre + stripped));
        }
    }

    // ---- phase26-review: internal-store file selection --------------------

    @Test
    public void selectInternalProfileFile_rows() {
        // Designed story: fresh v10 beats the (stale) v9 safety copy.
        assertEquals("profile_v10.txt",
                ProfileLineCodec.selectInternalProfileFile(1_000L, 999L));
        // Normal save-flow tie within the same timestamp tick: v10 is
        // the writer's own file, so ties favour it.
        assertEquals("profile_v10.txt",
                ProfileLineCodec.selectInternalProfileFile(1_000L, 1_000L));
        // The downgrade-edit-reupgrade arc the phase26 landing missed:
        // the OLD binary resaves profile_v9.txt as its live store after
        // the downgrade, so a LATER v9 mtime must WIN over the abandoned
        // pre-downgrade v10 file — existence-only selection resurrects
        // the stale v10 and silently drops the downgrade-era edits.
        assertEquals("profile_v9.txt",
                ProfileLineCodec.selectInternalProfileFile(1_000L, 2_000L));
        // Missing file (mtime <= 0) never wins:
        assertEquals("profile_v10.txt",
                ProfileLineCodec.selectInternalProfileFile(1_000L, 0L));
        assertEquals("profile_v9.txt",
                ProfileLineCodec.selectInternalProfileFile(0L, 1_000L));
        assertEquals("", ProfileLineCodec.selectInternalProfileFile(0L, 0L));
        // Negative mtimes (pathological metadata) behave as missing.
        assertEquals("", ProfileLineCodec.selectInternalProfileFile(-1L, -1L));
    }

    @Test
    public void stripProfilePayload_nullPassesThrough() {
        // phase36: Java returned the input unchanged for null; the Kotlin
        // conversion keeps the nullable param so a null line does not NPE.
        assertNull(ProfileLineCodec.stripProfilePayload(null));
    }
}
