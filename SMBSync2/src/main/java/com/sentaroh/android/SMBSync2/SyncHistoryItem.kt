@file:Suppress("ktlint:standard:package-name")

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

package com.sentaroh.android.SMBSync2

/**
 * phase16: converted Java → Kotlin. Pins (SyncHistoryItemTest +
 * SerializableBoundaryInventoryTest):
 * - fields stay PUBLIC FIELDS (@JvmField): history.txt's text codec and
 *   the adapter read/write these fields directly;
 * - the three NULL-defaulted Strings (sync_date/sync_time/
 *   sync_elapsed_time) stay nullable String? — the codec's
 *   l_array-driven writes never observe a default, and the defaults are
 *   oracle-pinned as null (a non-null "" default is a behaviour change);
 * - the four SYNC_STATUS_* constants keep their exact values and
 *   SyncTaskItem aliases them (declared as references to THESE —
 *   re-typing either side shifts every status comparison);
 * - deliberately NOT Serializable — pinned (converting "by tidying"
 *   changes the boundary inventory);
 * - NO data class: identity semantics, no equals minting.
 *
 * ktlint suppression (reviewed, load-bearing):
 * - property-naming: the snake_case PUBLIC FIELD names are the
 *   binary-compat surface (history.txt's text codec and the adapter
 *   access them directly via @JvmField) — renaming mints accessors and
 *   breaks every caller silently.
 */
@Suppress("ktlint:standard:property-naming")
class SyncHistoryItem {
    @JvmField
    var isChecked = false

    @JvmField
    var sync_date: String? = null

    @JvmField
    var sync_time: String? = null

    @JvmField
    var sync_elapsed_time: String? = null

    @JvmField
    var sync_prof = ""

    @JvmField
    var sync_transfer_speed = ""

    @JvmField
    var sync_req = ""

    @JvmField
    var sync_test_mode = false

    @JvmField
    var sync_status = SYNC_STATUS_SUCCESS

    @JvmField
    var sync_result_no_of_copied = 0

    @JvmField
    var sync_result_no_of_deleted = 0

    @JvmField
    var sync_result_no_of_ignored = 0

    @JvmField
    var sync_result_no_of_retry = 0

    @JvmField
    var sync_error_text = ""

    @JvmField
    var sync_log_file_path = ""

    @JvmField
    var isLogFileAvailable = false

    @JvmField
    var sync_result_file_path = ""

    companion object {
        const val SYNC_STATUS_SUCCESS = 0
        const val SYNC_STATUS_CANCEL = 1
        const val SYNC_STATUS_ERROR = 2
        const val SYNC_STATUS_WARNING = 3
    }
}
