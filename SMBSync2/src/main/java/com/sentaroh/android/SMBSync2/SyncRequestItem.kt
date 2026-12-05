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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

package com.sentaroh.android.SMBSync2

import java.util.ArrayList
import java.util.concurrent.ArrayBlockingQueue

/**
 * Created by sentaroh on 2018/03/21.
 *
 * phase16: converted Java → Kotlin. Pins (SyncRequestItemTest +
 * SerializableBoundaryInventoryTest):
 * - the public-field default table (empty strings/false/0/DO_NOT_CHANGE);
 * - OVERRIDE_SYNC_OPTION_* constant values "0"/"1"/"2" (mirrored in
 *   ScheduleItem — the schedule→request handoff compares on them);
 * - the sync_task_list ArrayBlockingQueue contract: capacity exactly 1000
 *   (overflow is offer()==false / add() throws IllegalStateException —
 *   SyncService add()s task clones during queueing);
 * - deliberately NOT Serializable (queue of non-null bound size is not
 *   persistable anyway) — must stay unserialisable;
 * - public snake_case fields keep @JvmField (Java callers read/write them
 *   directly; Kotlin properties otherwise mint get/set pairs the Java
 *   surface never had);
 * - NO data class: no equals minting.
 *
 * ktlint suppression (reviewed, load-bearing):
 * - property-naming: the snake_case PUBLIC FIELD names are the
 *   binary-compat surface (SyncService/SyncThread read/write them
 *   directly via @JvmField) — renaming mints accessors and breaks every
 *   caller silently.
 */
@Suppress("ktlint:standard:property-naming")
class SyncRequestItem {
    @JvmField
    var request_id = ""

    @JvmField
    var request_id_display = ""

    @JvmField
    var schedule_name = ""

    @JvmField
    var wifi_off_after_sync_ended = false

    @JvmField
    var wifi_on_before_sync_start = false

    @JvmField
    var start_delay_time_after_wifi_on = 0

    @JvmField
    var overrideSyncOptionCharge: String = OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE

    @JvmField
    var overrideSyncOptionWifiStatus: String = OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE

    @JvmField
    var overrideSyncOptionWifiApList: ArrayList<String> = ArrayList()

    @JvmField
    var overrideSyncOptionWifiIpAddressList: ArrayList<String> = ArrayList()

    @JvmField
    var sync_task_list: ArrayBlockingQueue<SyncTaskItem> = ArrayBlockingQueue(1000)

    companion object {
        const val OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE = "0"
        const val OVERRIDE_SYNC_OPTION_ENABLED = "1"
        const val OVERRIDE_SYNC_OPTION_DISABLED = "2"
    }
}
