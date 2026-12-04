package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.Serializable;
import java.util.concurrent.ArrayBlockingQueue;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for SyncRequestItem — written and observed
 * RED-FIRST (against a deliberately mutated copy) BEFORE any phase16
 * conversion touches it.
 *
 * Pins:
 * - the public-field default table;
 * - OVERRIDE_SYNC_OPTION_* constant values ("0"/"1"/"2" — mirrored in
 *   ScheduleItem; a conversion re-typing either side silently splits the
 *   schedule→request handoff);
 * - the sync_task_list ArrayBlockingQueue contract: capacity exactly 1000
 *   (overflow is offer()==false / add() throws IllegalStateException —
 *   SyncService add()s task clones during queueing; a Kotlin conversion
 *   keeping the field but not the queue SEMANTICS breaks that contract);
 * - deliberately NOT Serializable (queue of non-null bound size is not
 *   persistable anyway) — must stay unserialisable.
 */
public class SyncRequestItemTest {

    @Test
    public void defaults_areUpstreamValues() {
        SyncRequestItem sri = new SyncRequestItem();
        assertEquals("", sri.request_id);
        assertEquals("", sri.request_id_display);
        assertEquals("", sri.schedule_name);
        assertFalse(sri.wifi_off_after_sync_ended);
        assertFalse(sri.wifi_on_before_sync_start);
        assertEquals(0, sri.start_delay_time_after_wifi_on);
        assertEquals(SyncRequestItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE, sri.overrideSyncOptionCharge);
        assertEquals(SyncRequestItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE, sri.overrideSyncOptionWifiStatus);
        assertTrue(sri.overrideSyncOptionWifiApList.isEmpty());
        assertTrue(sri.overrideSyncOptionWifiIpAddressList.isEmpty());
    }

    @Test
    public void overrideOptionConstants_havePinnedWireValues() {
        assertEquals("0", SyncRequestItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE);
        assertEquals("1", SyncRequestItem.OVERRIDE_SYNC_OPTION_ENABLED);
        assertEquals("2", SyncRequestItem.OVERRIDE_SYNC_OPTION_DISABLED);
        // mirrored pair in ScheduleItem must agree
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE,
                SyncRequestItem.OVERRIDE_SYNC_OPTION_DO_NOT_CHANGE);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_ENABLED,
                SyncRequestItem.OVERRIDE_SYNC_OPTION_ENABLED);
        assertEquals(ScheduleItem.OVERRIDE_SYNC_OPTION_DISABLED,
                SyncRequestItem.OVERRIDE_SYNC_OPTION_DISABLED);
    }

    @Test
    public void taskQueue_capacityIsExactly1000_andBoundedSemanticsHold() {
        SyncRequestItem sri = new SyncRequestItem();
        ArrayBlockingQueue<SyncTaskItem> q = sri.sync_task_list;
        assertEquals(1000, q.remainingCapacity());
        assertTrue(q.isEmpty());

        SyncTaskItem item = new SyncTaskItem("t", true, false);
        assertTrue(q.offer(item));
        assertEquals(999, q.remainingCapacity());

        // fill to the brim, then prove the bound
        for (int i = 0; i < 999; i++) {
            assertTrue(q.offer(new SyncTaskItem("t" + i, true, false)));
        }
        assertEquals(0, q.remainingCapacity());
        assertFalse(q.offer(new SyncTaskItem("overflow", true, false)));
        try {
            q.add(new SyncTaskItem("overflow", true, false));
            throw new AssertionError("add() on full queue must throw");
        } catch (IllegalStateException e) {
            assertEquals("Queue full", e.getMessage());
        }
        // bound intact after the rejected insert
        assertEquals(1000, q.size());
    }

    @Test
    public void notSerializable_serialFormMustStayAbsent() {
        assertFalse(Serializable.class.isAssignableFrom(SyncRequestItem.class));
    }
}
