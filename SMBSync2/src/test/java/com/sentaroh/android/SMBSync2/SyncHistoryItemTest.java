package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.Serializable;

import org.junit.Test;

/**
 * phase14 behaviour-freeze oracle for SyncHistoryItem — written and observed
 * RED-FIRST (against a deliberately mutated copy) BEFORE any phase16
 * conversion touches it.
 *
 * Pins: the public-field default table and the SYNC_STATUS_* constant values
 * (SyncTaskItem aliases them: SYNC_STATUS_SUCCESS/CANCEL/ERROR/WARNING are
 * declared as references to THESE constants — a conversion that re-types
 * them shifts every status comparison in the engine).
 *
 * Deliberately NOT Serializable (ObjectStreamClass.lookup returns null) —
 * persisted as text rows in history.txt via its fields, not object
 * serialisation. A conversion must not "fix" this by adding the interface
 * (that would change the class's serialisable-classpath participation).
 */
public class SyncHistoryItemTest {

    @Test
    public void defaults_areUpstreamValues() {
        SyncHistoryItem hi = new SyncHistoryItem();
        assertFalse(hi.isChecked);
        assertEquals(null, hi.sync_date);
        assertEquals(null, hi.sync_time);
        assertEquals(null, hi.sync_elapsed_time);
        assertEquals("", hi.sync_prof);
        assertEquals("", hi.sync_transfer_speed);
        assertEquals("", hi.sync_req);
        assertFalse(hi.sync_test_mode);
        assertEquals(SyncHistoryItem.SYNC_STATUS_SUCCESS, hi.sync_status);
        assertEquals(0, hi.sync_result_no_of_copied);
        assertEquals(0, hi.sync_result_no_of_deleted);
        assertEquals(0, hi.sync_result_no_of_ignored);
        assertEquals(0, hi.sync_result_no_of_retry);
        assertEquals("", hi.sync_error_text);
        assertEquals("", hi.sync_log_file_path);
        assertFalse(hi.isLogFileAvailable);
        assertEquals("", hi.sync_result_file_path);
    }

    @Test
    public void statusConstants_havePinnedWireValues() {
        assertEquals(0, SyncHistoryItem.SYNC_STATUS_SUCCESS);
        assertEquals(1, SyncHistoryItem.SYNC_STATUS_CANCEL);
        assertEquals(2, SyncHistoryItem.SYNC_STATUS_ERROR);
        assertEquals(3, SyncHistoryItem.SYNC_STATUS_WARNING);
        // SyncTaskItem aliases these SAME constants (declared as references)
        assertEquals(SyncHistoryItem.SYNC_STATUS_SUCCESS, SyncTaskItem.SYNC_STATUS_SUCCESS);
        assertEquals(SyncHistoryItem.SYNC_STATUS_CANCEL, SyncTaskItem.SYNC_STATUS_CANCEL);
        assertEquals(SyncHistoryItem.SYNC_STATUS_ERROR, SyncTaskItem.SYNC_STATUS_ERROR);
        assertEquals(SyncHistoryItem.SYNC_STATUS_WARNING, SyncTaskItem.SYNC_STATUS_WARNING);
    }

    @Test
    public void notSerializable_serialFormMustStayAbsent() {
        assertFalse(Serializable.class.isAssignableFrom(SyncHistoryItem.class));
    }
}
