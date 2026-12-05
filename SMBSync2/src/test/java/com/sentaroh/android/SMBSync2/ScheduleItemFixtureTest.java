package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.Test;

/**
 * phase16 PRE-CONVERSION serialisation fixture for ScheduleItem.
 *
 * The committed fixture bytes (src/test/resources/fixtures/
 * schedule-item-v1.ser) were produced by the CURRENT Java class on branch
 * phase16-kt-dtos, BEFORE the phase16 Kotlin conversion. Doctrine
 * (MISSION_V2 test posture): self-round-trip proves nothing about format
 * compatibility — only old-writer→new-reader bytes do. After the
 * conversion the Kotlin class must deserialize this fixture AND
 * re-serialise it BYTE-IDENTICALLY.
 *
 * The fixture population deliberately covers every persisted field,
 * including the two transient fields (isChecked/isChanged — asserted NOT
 * to cross) and both override ArrayLists. The class declares NO explicit
 * serialVersionUID in Java (its computed value 7489232605996823902L is
 * pinned by ScheduleItemTest); the conversion must carry that exact
 * observable svUID forward, so the fixture's class descriptor must
 * resolve — any field/name/type drift, or a changed svUID, breaks the
 * deserialize leg loudly.
 *
 * This file is additions-only evidence; pre-existing test lines are not
 * edited in this change.
 */
public class ScheduleItemFixtureTest {

    private static ScheduleItem fromFixture() throws Exception {
        InputStream in = ScheduleItemFixtureTest.class.getResourceAsStream(
                "/fixtures/schedule-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        try (ObjectInputStream ois = new ObjectInputStream(in)) {
            Object o = ois.readObject();
            assertTrue("fixture must deserialize as ScheduleItem, got " + o.getClass(),
                    o instanceof ScheduleItem);
            return (ScheduleItem) o;
        }
    }

    private static byte[] serialize(Object o) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(bos);
        oos.writeObject(o);
        oos.close();
        return bos.toByteArray();
    }

    private static byte[] fixtureBytes() throws Exception {
        InputStream in = ScheduleItemFixtureTest.class.getResourceAsStream(
                "/fixtures/schedule-item-v1.ser");
        assertNotNull("fixture missing from test resources", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    @Test
    public void fixtureDeserializes_withEveryPersistedFieldIntact() throws Exception {
        ScheduleItem si = fromFixture();
        assertTrue(si.scheduleEnabled);
        assertEquals("fixture-sched", si.scheduleName);
        assertEquals(3, si.schedulePosition);
        assertEquals(ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_HOURS, si.scheduleType);
        assertEquals("15", si.scheduleDay);
        assertEquals("07", si.scheduleHours);
        assertEquals("23", si.scheduleMinutes);
        assertEquals("0101010", si.scheduleDayOfTheWeek);
        assertEquals(1733298000000L, si.scheduleLastExecTime);
        assertEquals("t1,t2", si.syncTaskList);
        assertFalse(si.syncAutoSyncTask);
        assertEquals("grp", si.syncGroupList);
        assertTrue(si.syncWifiOnBeforeStart);
        assertTrue(si.syncWifiOffAfterEnd);
        assertEquals(9, si.syncDelayAfterWifiOn);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_ENABLED, si.syncOverrideOptionCharge);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_DISABLED, si.syncOverrideOptionWifiStatus);
        assertEquals(2, si.syncOverrideOptionWifiApList.size());
        assertEquals("HomeAP", si.syncOverrideOptionWifiApList.get(0));
        assertEquals("SecondAP", si.syncOverrideOptionWifiApList.get(1));
        assertEquals(1, si.syncOverrideOptionWifiIpAddressList.size());
        assertEquals("192.168.100.0/24", si.syncOverrideOptionWifiIpAddressList.get(0));
        // the two transient fields were TRUE in the writer — they must NOT cross
        assertFalse("isChecked is transient — fixture must not carry it", si.isChecked);
        assertFalse("isChanged is transient — fixture must not carry it", si.isChanged);
    }

    @Test
    public void reserialisation_isByteIdenticalToPreconversionFixture() throws Exception {
        byte[] fixture = fixtureBytes();
        byte[] rewritten = serialize(fromFixture());
        assertEquals("re-serialised stream must be byte-identical to the "
                + "pre-conversion fixture (class descriptor + field bytes)",
                java.util.Arrays.toString(fixture), java.util.Arrays.toString(rewritten));
    }
}
