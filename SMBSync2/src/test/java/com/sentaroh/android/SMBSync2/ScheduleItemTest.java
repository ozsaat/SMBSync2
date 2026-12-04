package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ObjectStreamClass;
import java.io.ObjectStreamField;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for ScheduleItem — written and observed
 * RED-FIRST (against a deliberately mutated copy) BEFORE any phase16
 * conversion touches it.
 *
 * Pins:
 * - the public-field default table;
 * - the schedule-type constants ("H"/"D"/"W"/"M"/"I" — persisted as the
 *   type column inside the SharedPreferences schedule blob);
 * - clone(): serialization-based deep copy — equal fields AND independent
 *   ArrayLists (no aliasing), AND the two transient fields (isChecked,
 *   isChanged) NOT carried across;
 * - the COMPUTED serialVersionUID 7489232605996823902L: the class declares
 *   NO explicit serialVersionUID, so this number is derived from the exact
 *   field set — any Kotlin conversion that renames/reorders/retypes a
 *   single field changes it. (Schedules persist as a text blob today; the
 *   computed UID is observable behaviour because clone() round-trips
 *   through Java serialisation — a changed UID makes old streams
 *   incompatible, not old blobs.)
 * - the serial FIELD set via ObjectStreamClass (the byte-level witness);
 * - isSame(): positive + which fields participate (the differential
 *   rows below are exhaustive: syncOverrideOptionWifiStatus, the two
 *   Wifi ArrayLists and the transients are DELIBERATELY excluded).
 */
public class ScheduleItemTest {

    @Test
    public void defaults_areUpstreamValues() {
        ScheduleItem si = new ScheduleItem();
        assertFalse(si.scheduleEnabled);
        assertEquals("", si.scheduleName);
        assertEquals(0, si.schedulePosition);
        assertEquals(ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_DAY, si.scheduleType);
        assertEquals("1", si.scheduleDay);
        assertEquals("00", si.scheduleHours);
        assertEquals("00", si.scheduleMinutes);
        assertEquals("0000000", si.scheduleDayOfTheWeek);
        assertEquals(0, si.scheduleLastExecTime);
        assertEquals("", si.syncTaskList);
        assertTrue(si.syncAutoSyncTask);
        assertEquals("", si.syncGroupList);
        assertFalse(si.syncWifiOnBeforeStart);
        assertFalse(si.syncWifiOffAfterEnd);
        assertEquals(5, si.syncDelayAfterWifiOn);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE, si.syncOverrideOptionCharge);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE, si.syncOverrideOptionWifiStatus);
        assertTrue(si.syncOverrideOptionWifiApList.isEmpty());
        assertTrue(si.syncOverrideOptionWifiIpAddressList.isEmpty());
        assertFalse(si.isChecked);
        assertFalse(si.isChanged);
    }

    @Test
    public void scheduleTypeConstants_havePinnedWireValues() {
        assertEquals("H", ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS);
        assertEquals("D", ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_DAY);
        assertEquals("W", ScheduleItem.SCHEDULER_SCHEDULE_TYPE_DAY_OF_THE_WEEK);
        assertEquals("M", ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_MONTH);
        assertEquals("I", ScheduleItem.SCHEDULER_SCHEDULE_TYPE_INTERVAL);
    }

    @Test
    public void clone_isFieldEqualButIndependentAndDropsTransients() {
        ScheduleItem si = new ScheduleItem();
        si.scheduleEnabled = true;
        si.scheduleName = "daily";
        si.schedulePosition = 3;
        si.scheduleType = ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS;
        si.syncTaskList = "t1,t2";
        si.syncOverrideOptionWifiApList.add("myap");
        si.syncOverrideOptionWifiIpAddressList.add("192.168.0.0/24");
        si.isChecked = true;
        si.isChanged = true;

        ScheduleItem c = si.clone();
        assertNotNull(c);
        assertEquals("daily", c.scheduleName);
        assertTrue(c.scheduleEnabled);
        assertEquals(3, c.schedulePosition);
        assertEquals("t1,t2", c.syncTaskList);
        assertEquals("myap", c.syncOverrideOptionWifiApList.get(0));

        // transients must NOT cross the serialisation-based clone
        assertFalse("isChecked is transient — clone must reset it", c.isChecked);
        assertFalse("isChanged is transient — clone must reset it", c.isChanged);

        // deep independence: no ArrayList aliasing
        c.syncOverrideOptionWifiApList.add("other");
        c.syncOverrideOptionWifiIpAddressList.clear();
        assertEquals(1, si.syncOverrideOptionWifiApList.size());
        assertEquals(1, si.syncOverrideOptionWifiIpAddressList.size());
    }

    @Test
    public void serialForm_computedSerialVersionUIDIsPinned() {
        // NO explicit serialVersionUID is declared on ScheduleItem — this
        // value is COMPUTED from the declared field set. A conversion that
        // changes any serialisable field name/type/order silently changes
        // it (breaking clone() cross-version compat and any future use of
        // the serial stream). Pinned so the conversion keeps the shape.
        ObjectStreamClass osc = ObjectStreamClass.lookup(ScheduleItem.class);
        assertEquals(7489232605996823902L, osc.getSerialVersionUID());
        assertTrue(Serializable.class.isAssignableFrom(ScheduleItem.class));
    }

    @Test
    public void serialForm_transientFieldsExcluded_wireFieldSetPinned() {
        ObjectStreamClass osc = ObjectStreamClass.lookup(ScheduleItem.class);
        java.util.TreeSet<String> names = new java.util.TreeSet<String>();
        for (ObjectStreamField f : osc.getFields()) {
            names.add(f.getName());
        }
        // the 19 non-transient fields, by exact name
        // (4 Z + 1 J + 2 I primitives, 12 L references — phase14 probe)
        assertEquals(19, names.size());
        assertEquals("[scheduleDay, scheduleDayOfTheWeek, scheduleEnabled, scheduleHours, "
                + "scheduleLastExecTime, scheduleMinutes, scheduleName, schedulePosition, "
                + "scheduleType, syncAutoSyncTask, syncDelayAfterWifiOn, syncGroupList, "
                + "syncOverrideOptionCharge, syncOverrideOptionWifiApList, "
                + "syncOverrideOptionWifiIpAddressList, syncOverrideOptionWifiStatus, "
                + "syncTaskList, syncWifiOffAfterEnd, syncWifiOnBeforeStart]",
                names.toString());
        assertFalse("isChecked is transient", names.contains("isChecked"));
        assertFalse("isChanged is transient", names.contains("isChanged"));
    }

    // ---- isSame differential ------------------------------------------------

    private static ScheduleItem base() {
        ScheduleItem si = new ScheduleItem();
        si.scheduleName = "sched";
        si.syncTaskList = "a,b";
        si.syncGroupList = "g";
        si.syncOverrideOptionWifiApList.add("ap1");
        si.syncOverrideOptionWifiIpAddressList.add("10.0.0.1");
        return si;
    }

    @Test
    public void isSame_equalItemsCompareTrue() {
        assertTrue(base().isSame(base()));
    }

    @Test
    public void isSame_everyComparingFieldDiscriminates() throws Exception {
        String[] comparing = {
            "scheduleEnabled", "scheduleName", "schedulePosition", "scheduleType",
            "scheduleDay", "scheduleHours", "scheduleMinutes", "scheduleDayOfTheWeek",
            "scheduleLastExecTime", "syncTaskList", "syncAutoSyncTask", "syncGroupList",
            "syncWifiOnBeforeStart", "syncWifiOffAfterEnd", "syncDelayAfterWifiOn",
            "syncOverrideOptionCharge",
        };
        for (String fname : comparing) {
            ScheduleItem a = base();
            ScheduleItem b = base();
            Field f = ScheduleItem.class.getDeclaredField(fname);
            f.setAccessible(true);
            if (f.getType() == boolean.class) f.setBoolean(b, !f.getBoolean(b));
            else if (f.getType() == int.class) f.setInt(b, f.getInt(b) + 1);
            else if (f.getType() == long.class) f.setLong(b, f.getLong(b) + 1L);
            else f.set(b, String.valueOf(f.get(a)) + "!");
            assertFalse("isSame must discriminate on " + fname, a.isSame(b));
        }
    }

    @Test
    public void isSame_excludedFieldsDoNotParticipate_byDesign() throws Exception {
        // syncOverrideOptionWifiStatus + the two Wifi override lists are
        // NOT compared (upstream design, pinned so a conversion does not
        // "fix" isSame into comparing them — editors rely on the current
        // no-op to avoid spurious change prompts).
        for (String fname : new String[]{"syncOverrideOptionWifiStatus"}) {
            ScheduleItem a = base();
            ScheduleItem b = base();
            Field f = ScheduleItem.class.getDeclaredField(fname);
            f.setAccessible(true);
            f.set(b, "2");
            assertTrue("isSame must IGNORE " + fname, a.isSame(b));
        }
        ScheduleItem a = base();
        ScheduleItem b = base();
        b.syncOverrideOptionWifiApList.add("extra-ap");
        b.syncOverrideOptionWifiIpAddressList.add("10.0.0.2");
        assertTrue("isSame must IGNORE the Wifi override lists", a.isSame(b));

        // transients obviously never participate
        ScheduleItem c = base();
        ScheduleItem d = base();
        c.isChecked = true;
        d.isChanged = true;
        assertTrue(c.isSame(d));
    }

    @Test
    public void isSame_transientsAndIdentitySanity() {
        ScheduleItem a = base();
        // baseline sanity: the recipe really populated the comparing fields
        assertEquals("sched", a.scheduleName);
        ScheduleItem b = base();
        b.syncGroupList = "different";
        assertFalse(a.isSame(b));
    }
}
