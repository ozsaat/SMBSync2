/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.smbsync2.data

/**
 * phase37: plain settings access seam introduced by the
 * GlobalParameters surgery. Keys stay byte-identical with the
 * pre-phase37 SharedPreferences surface (S2 frozen keys); DataStore
 * remains rejected (the attachBaseContext locale seam).
 */
interface SettingsRepository {
    fun getBoolean(
        key: String,
        defValue: Boolean,
    ): Boolean

    fun getString(
        key: String,
        defValue: String?,
    ): String?

    fun getInt(
        key: String,
        defValue: Int,
    ): Int

    fun getLong(
        key: String,
        defValue: Long,
    ): Long

    fun contains(key: String): Boolean

    fun putBoolean(
        key: String,
        value: Boolean,
    )

    fun putString(
        key: String,
        value: String?,
    )

    fun putInt(
        key: String,
        value: Int,
    )

    fun putLong(
        key: String,
        value: Long,
    )

    fun remove(key: String)
}
