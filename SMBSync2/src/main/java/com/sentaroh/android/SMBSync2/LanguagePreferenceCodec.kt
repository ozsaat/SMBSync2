@file:Suppress("ktlint:standard:package-name")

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

package com.sentaroh.android.SMBSync2

/**
 * phase29 pure seam: the language-preference VALUE codec, extracted so the
 * entryValues migration (numeric legacy index -> BCP-47 language code) and
 * its import/export shims can be pinned by host-JVM oracles (MISSION_V2
 * phase29: the "(code)" paren-format settings arrays migrate to
 * entryValues in this step; S2 requires a read-old/write-new shim).
 *
 * phase36: converted Java -> Kotlin (object + @JvmStatic/@JvmField keep
 * the Java static call surface identical). The migration direction table
 * is FROZEN from the pre-phase29 resource arrays (byte-exact order):
 * values index 0 = system default ("0"), 1=en, 2=fr, 3=ja, 4=ru, 5=zh,
 * 6=it — the same order the entries array carried "English (en)"..
 * "Italiano (it)". Legacy exports/imports and pre-phase29
 * SharedPreferences records store the INDEX STRING; the phase29+ records
 * and the ListPreference entryValues carry the CODE.
 *
 * LOCALE-GROWTH RULE (the upstream "add languages without any change
 * in code" property is GONE and stays gone until phase32): every code
 * added to the res entryValues arrays MUST also be added HERE, to
 * LEGACY_INDEX_TO_CODE (append, at the table tail) — and the
 * accompanying entries/values arrays must grow identically in ALL SIX
 * locale files. A code missing from this table is silently dropped on
 * read (degrades to system default) and never back-synced from the OS
 * store (isLanguageCodeValue gates the sync in GlobalParameters), so
 * the omission is a user-visible data loss, not a build failure. The
 * test oracle pins the CURRENT table; grow the test literal with it.
 */
object LanguagePreferenceCodec {
    /**
     * The legacy value-domain order (indices 0..6). Index 0 is the
     * SYSTEM_DEFAULT sentinel, which is the same literal in both
     * domains and never a code.
     */
    @JvmField
    val LEGACY_INDEX_TO_CODE = arrayOf("0", "en", "fr", "ja", "ru", "zh", "it")

    const val SYSTEM_DEFAULT = "0"

    /**
     * TRUE domain check: is this value an entryValues-code (a phase29+
     * stored preference value, an entryValues slot, or the system
     * sentinel)? "0" counts (the shared sentinel); a legacy bare index
     * like "1".."6" does NOT.
     */
    @JvmStatic
    fun isLanguageCodeValue(value: String?): Boolean {
        if (value == null) return false
        if (SYSTEM_DEFAULT == value) return true
        for (i in 1 until LEGACY_INDEX_TO_CODE.size) {
            if (LEGACY_INDEX_TO_CODE[i] == value) return true
        }
        return false
    }

    /**
     * Read-old side of the S2 shim: map a stored/imported value to its
     * CODE form. Codes and the "0" sentinel pass through unchanged; a
     * legacy index "1".."6" maps through the frozen table; anything
     * else (corrupt/unknown) degrades to the system default, never
     * throwing — a settings restore must never crash the app.
     */
    @JvmStatic
    fun toLanguageCode(storedValue: String?): String {
        if (storedValue == null) return SYSTEM_DEFAULT
        if (isLanguageCodeValue(storedValue)) return storedValue
        try {
            val idx = storedValue.toInt()
            if (idx >= 0 && idx < LEGACY_INDEX_TO_CODE.size) {
                return LEGACY_INDEX_TO_CODE[idx]
            }
        } catch (ignored: NumberFormatException) {
        }
        return SYSTEM_DEFAULT
    }

    /**
     * Write-old side: map a CODE back to the LEGACY INDEX for settings
     * EXPORT lines, so a pre-phase29 binary importing the file keeps
     * working (S2 export-compat: old builds index the entries array;
     * their loadLanguagePreference would crash on "en" with
     * NumberFormatException). Codes map through the frozen table;
     * "0"/unknown degrade to "0" — the safest legacy value.
     */
    @JvmStatic
    fun toLegacyIndex(code: String?): String {
        if (code == null) return SYSTEM_DEFAULT
        for (i in LEGACY_INDEX_TO_CODE.indices) {
            if (LEGACY_INDEX_TO_CODE[i] == code) return i.toString()
        }
        return SYSTEM_DEFAULT
    }
}
