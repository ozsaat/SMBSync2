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

import android.content.SharedPreferences

/**
 * phase37: SharedPreferences-backed SettingsRepository. Writes use
 * commit() to preserve the pre-phase37 synchronous write semantics
 * relied on by the settings restart prompts.
 */
class SharedPreferencesSettingsRepository(
    private val prefs: SharedPreferences,
) : SettingsRepository {
    override fun getBoolean(
        key: String,
        defValue: Boolean,
    ): Boolean = prefs.getBoolean(key, defValue)

    override fun getString(
        key: String,
        defValue: String?,
    ): String? = prefs.getString(key, defValue)

    override fun getInt(
        key: String,
        defValue: Int,
    ): Int = prefs.getInt(key, defValue)

    override fun getLong(
        key: String,
        defValue: Long,
    ): Long = prefs.getLong(key, defValue)

    override fun contains(key: String): Boolean = prefs.contains(key)

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        prefs.edit().putBoolean(key, value).commit()
    }

    override fun putString(
        key: String,
        value: String?,
    ) {
        prefs.edit().putString(key, value).commit()
    }

    override fun putInt(
        key: String,
        value: Int,
    ) {
        prefs.edit().putInt(key, value).commit()
    }

    override fun putLong(
        key: String,
        value: Long,
    ) {
        prefs.edit().putLong(key, value).commit()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }
}
