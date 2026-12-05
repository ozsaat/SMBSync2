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

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable

/**
 * Created by sentaroh on 2018/03/21.
 *
 * phase16: converted Java → Kotlin. Pins (ScheduleItemTest +
 * ScheduleItemFixtureTest + SerializableBoundaryInventoryTest):
 * - the public FIELD names are load-bearing: the schedule persists as a
 *   text blob built from these fields AND clone() round-trips them
 *   through Java serialisation — @JvmField keeps direct Java field
 *   access compiling unchanged (a property would mint accessors and
 *   break every caller);
 * - serialVersionUID: the Java class declared NONE, so its value was
 *   COMPUTED (7489232605996823902L) from the exact class shape. Kotlin
 *   necessarily changes the shape (Companion field, <clinit>, final),
 *   so the OBSERVABLE svUID survives only by declaring the historical
 *   computed value explicitly — pinned by the oracle, proven by the
 *   committed pre-conversion fixture (descriptor resolves + bytes
 *   re-serialise identically);
 * - the transients (isChecked/isChanged) stay @Transient: they must NOT
 *   cross clone()'s serialisation (oracle-pinned);
 * - isSame() keeps its exact participant set (the Wifi override status
 *   + two override lists + transients are deliberately excluded);
 * - clone() is the serialisation-based deep copy returning a typed
 *   ScheduleItem — covariance via the Java bridge, public as pinned;
 * - NO data class: auto-generated equals would silently diverge from
 *   isSame() semantics.
 *
 * ktlint suppression (reviewed, load-bearing):
 * - property-naming: the Java body's clone() snake_case LOCALS
 *   (new_si/ba_buff) are kept verbatim — the public fields themselves
 *   are camelCase-conforming; the suppressed findings are the two
 *   locals only.
 */
@Suppress("ktlint:standard:property-naming")
class ScheduleItem :
    Serializable,
    Cloneable {
    @JvmField
    var scheduleEnabled = false

    @JvmField
    var scheduleName = ""

    @JvmField
    var schedulePosition = 0

    @JvmField
    var scheduleType: String = SCHEDULER_SCHEDULE_TYPE_EVERY_DAY

    @JvmField
    var scheduleDay = "1"

    @JvmField
    var scheduleHours = "00"

    @JvmField
    var scheduleMinutes = "00"

    @JvmField
    var scheduleDayOfTheWeek = "0000000"

    @JvmField
    var scheduleLastExecTime: Long = 0

    @JvmField
    var syncTaskList = ""

    @JvmField
    var syncAutoSyncTask = true

    @JvmField
    var syncGroupList = ""

    @JvmField
    var syncWifiOnBeforeStart = false

    @JvmField
    var syncWifiOffAfterEnd = false

    @JvmField
    var syncDelayAfterWifiOn = 5

    @JvmField
    var syncOverrideOptionCharge: String = OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE

    @JvmField
    var syncOverrideOptionWifiStatus: String = OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE

    @JvmField
    var syncOverrideOptionWifiApList: ArrayList<String> = ArrayList()

    @JvmField
    var syncOverrideOptionWifiIpAddressList: ArrayList<String> = ArrayList()

    @JvmField
    @Transient
    var isChecked = false

    @JvmField
    @Transient
    var isChanged = false

    fun isSame(new_item: ScheduleItem): Boolean {
        if (scheduleEnabled == new_item.scheduleEnabled &&
            scheduleName == new_item.scheduleName &&
            schedulePosition == new_item.schedulePosition &&
            scheduleType == new_item.scheduleType &&
            scheduleDay == new_item.scheduleDay &&
            scheduleHours == new_item.scheduleHours &&
            scheduleMinutes == new_item.scheduleMinutes &&
            scheduleDayOfTheWeek == new_item.scheduleDayOfTheWeek &&
            scheduleLastExecTime == new_item.scheduleLastExecTime &&
            syncTaskList == new_item.syncTaskList &&
            syncAutoSyncTask == new_item.syncAutoSyncTask &&
            syncGroupList == new_item.syncGroupList &&
            syncWifiOnBeforeStart == new_item.syncWifiOnBeforeStart &&
            syncWifiOffAfterEnd == new_item.syncWifiOffAfterEnd &&
            syncDelayAfterWifiOn == new_item.syncDelayAfterWifiOn &&
            syncOverrideOptionCharge == new_item.syncOverrideOptionCharge
        ) {
            return true
        }
        return false
    }

    public override fun clone(): ScheduleItem {
        var new_si: ScheduleItem? = null
        try {
            val baos = ByteArrayOutputStream()
            val oos = ObjectOutputStream(baos)
            oos.writeObject(this)
            oos.flush()
            oos.close()
            baos.flush()
            val ba_buff = baos.toByteArray()
            baos.close()
            val bais = ByteArrayInputStream(ba_buff)
            val ois = ObjectInputStream(bais)
            new_si = ois.readObject() as ScheduleItem
            ois.close()
            bais.close()
        } catch (e: IOException) {
            e.printStackTrace()
        } catch (e: ClassNotFoundException) {
            e.printStackTrace()
        }
        return new_si!!
    }

    companion object {
        private const val serialVersionUID: Long = 7489232605996823902L

        const val SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS = "H"
        const val SCHEDULER_SCHEDULE_TYPE_EVERY_DAY = "D"
        const val SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK = "W"
        const val SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH = "M"
        const val SCHEDULER_SCHEDULE_TYPE_INTERVAL = "I"

        const val OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE = "0"
        const val OVERRIDE_SYNC_OPTION_ENABLED = "1"
        const val OVERRIDE_SYNC_OPTION_DISABLED = "2"
    }
}
