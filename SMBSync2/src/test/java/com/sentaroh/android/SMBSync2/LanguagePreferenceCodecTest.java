/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/
package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * phase29 oracle: the language-preference VALUE codec's frozen migration
 * table and both shim directions (MISSION_V2 phase29 / S8: the "(code)"
 * paren-format arrays migrate to entryValues; S2: a read-old/write-new
 * shim with export-compat).
 *
 * Red-first evidence: three mutants were replayed red against this
 * suite before landing (see each @Test): the swapped-direction mutant
 * (toLanguageCode returning indices) turns every legacyIndex_row red;
 * the off-by-one mutant (LEGACY_INDEX_TO_CODE built as "0","en","fr",
 * "ja","ru","zh" — dropping "it") turns sixCodes_roundTrip red on "it"
 * AND breaks legacyIndex 6 ("it") with a WRONG-VALUE failure ("6" runs
 * off the shortened table's tail and the bounds guard degrades it to
 * the system default, never an exception); the throw-on-corrupt mutant (toLanguageCode raising
 * on unparseable input) turns corruptValue_degradesToSystemDefault red
 * (it becomes an exception, not a value).
 */
public class LanguagePreferenceCodecTest {

    // ---- the frozen table -------------------------------------------------------

    @Test
    public void legacyTable_orderIsFrozen() {
        // Byte-exact order of the pre-phase29 values array: index 0 is the
        // SYSTEM DEFAULT sentinel (same literal in both domains), then
        // the codes in entries-array order. Any reorder here silently
        // remaps every legacy index stored by pre-phase29 binaries.
        assertEquals(7, LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE.length);
        assertEquals("0", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[0]);
        assertEquals("en", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[1]);
        assertEquals("fr", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[2]);
        assertEquals("ja", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[3]);
        assertEquals("ru", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[4]);
        assertEquals("zh", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[5]);
        assertEquals("it", LanguagePreferenceCodec.LEGACY_INDEX_TO_CODE[6]);
    }

    // ---- isLanguageCodeValue ----------------------------------------------------

    @Test
    public void codeDomain_detectsCodesAndSentinelOnly() {
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("en"));
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("fr"));
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("ja"));
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("ru"));
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("zh"));
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("it"));
        // The "0" sentinel is shared by both domains — it belongs here.
        assertTrue(LanguagePreferenceCodec.isLanguageCodeValue("0"));
        // The legacy INDICES are NOT codes (except 0, the shared sentinel).
        assertFalse(LanguagePreferenceCodec.isLanguageCodeValue("1"));
        assertFalse(LanguagePreferenceCodec.isLanguageCodeValue("6"));
        assertFalse(LanguagePreferenceCodec.isLanguageCodeValue(""));
        assertFalse(LanguagePreferenceCodec.isLanguageCodeValue(null));
        assertFalse(LanguagePreferenceCodec.isLanguageCodeValue("de"));
    }

    // ---- toLanguageCode (read-old) ----------------------------------------------

    @Test
    public void legacyIndex_mapsThroughFrozenTable() {
        // Mutant: returning the index unchanged turns every row here red.
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("0"));
        assertEquals("en", LanguagePreferenceCodec.toLanguageCode("1"));
        assertEquals("fr", LanguagePreferenceCodec.toLanguageCode("2"));
        assertEquals("ja", LanguagePreferenceCodec.toLanguageCode("3"));
        assertEquals("ru", LanguagePreferenceCodec.toLanguageCode("4"));
        assertEquals("zh", LanguagePreferenceCodec.toLanguageCode("5"));
        assertEquals("it", LanguagePreferenceCodec.toLanguageCode("6"));
    }

    @Test
    public void codeValues_passThroughUnchanged() {
        assertEquals("en", LanguagePreferenceCodec.toLanguageCode("en"));
        assertEquals("it", LanguagePreferenceCodec.toLanguageCode("it"));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("0"));
    }

    @Test
    public void corruptValue_degradesToSystemDefault() {
        // Mutant: throwing on unparseable turns this row red (exception
        // instead of a value) — a settings restore must never crash the
        // app, whatever garbage the file carries.
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("de"));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode(""));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode(null));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("99"));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("-1"));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("1.5"));
        assertEquals("0", LanguagePreferenceCodec.toLanguageCode("en-US"));
    }

    // ---- toLegacyIndex (write-old, export-compat) -------------------------------

    @Test
    public void sixCodes_mapToLegacyIndices() {
        assertEquals("1", LanguagePreferenceCodec.toLegacyIndex("en"));
        assertEquals("2", LanguagePreferenceCodec.toLegacyIndex("fr"));
        assertEquals("3", LanguagePreferenceCodec.toLegacyIndex("ja"));
        assertEquals("4", LanguagePreferenceCodec.toLegacyIndex("ru"));
        assertEquals("5", LanguagePreferenceCodec.toLegacyIndex("zh"));
        assertEquals("6", LanguagePreferenceCodec.toLegacyIndex("it"));
    }

    @Test
    public void sentinelAndUnknown_mapToLegacyZero() {
        assertEquals("0", LanguagePreferenceCodec.toLegacyIndex("0"));
        assertEquals("0", LanguagePreferenceCodec.toLegacyIndex(null));
        assertEquals("0", LanguagePreferenceCodec.toLegacyIndex(""));
        assertEquals("0", LanguagePreferenceCodec.toLegacyIndex("de"));
        assertEquals("0", LanguagePreferenceCodec.toLegacyIndex("pt"));
    }

    @Test
    public void sixCodes_roundTripBothDirections() {
        // Mutant: dropping "it" from the table (the easy off-by-one — 7
        // items miscounted as 6) turns this red on "it" in BOTH ladders.
        String[] codes = {"en", "fr", "ja", "ru", "zh", "it"};
        for (String code : codes) {
            String legacy = LanguagePreferenceCodec.toLegacyIndex(code);
            assertEquals(code, LanguagePreferenceCodec.toLanguageCode(legacy));
        }
        // And the sentinel round-trips as itself.
        assertEquals("0",
                LanguagePreferenceCodec.toLanguageCode(
                        LanguagePreferenceCodec.toLegacyIndex("0")));
    }
}
