package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * phase14 Stage-A prep oracle for ThreadCtrl (com.sentaroh.android.Utilities
 * — today inside the Utilities-1.0.19-noslf4j.aar binary; phase17 ports it
 * to source). Written RED-FIRST against a classpath-shadowing mutant.
 *
 * This is the engine's cancellation/status token: SyncService, SyncThread
 * workers and GlobalParameters all share instances, and the monitor-based
 * engine handshake depends on its transition semantics. State table pins:
 *
 * - fresh instance: threadEnabled THREAD_ENABLED("1"), threadStatus
 *   THREAD_RESULT_SUCCESS("0"), threadMessage "", threadActive false,
 *   activityForeGround TRUE (upstream default), result-accessor
 *   isThreadResultSuccess() true;
 * - setters return true and last-write-wins across the three statuses
 *   (status is a single value, NOT flags);
 * - initThreadCtrl() resets message/status/extras (but keeps foreground);
 * - setEnabled/setDisabled gate flag; toString() format is
 *   "threadEnabled=1,threadStatus=0, threadMessage=" (note the mixed
 *   separators: comma-space between fields 2 and 3, plain comma between
 *   1 and 2 — upstream quirk, log-parsing depends on it).
 */
public class ThreadCtrlTest {

    @Test
    public void freshInstanceState_isTheQuiescentTable() {
        ThreadCtrl tc = new ThreadCtrl();
        assertTrue(tc.isActivityForeGround());
        assertFalse(tc.isThreadActive());
        assertTrue(tc.setThreadMessage(""));
        assertEquals("", tc.getThreadMessage());
        assertTrue(tc.isThreadResultSuccess());
        assertFalse(tc.isThreadResultError());
        assertFalse(tc.isThreadResultCancelled());
        assertEquals(ThreadCtrl.THREAD_RESULT_SUCCESS, tc.getThreadResult());
        assertTrue(tc.isEnabled());
        assertEquals(0, tc.getExtraDataInt());
        assertNull(tc.getExtraDataObject());
    }

    @Test
    public void constants_wireValuesPinned() {
        assertEquals("1", ThreadCtrl.THREAD_ENABLED);
        assertEquals("0", ThreadCtrl.THREAD_DISABLED);
        assertEquals("0", ThreadCtrl.THREAD_RESULT_SUCCESS);
        assertEquals("C", ThreadCtrl.THREAD_RESULT_CANCELLED);
        assertEquals("E", ThreadCtrl.THREAD_RESULT_ERROR);
    }

    @Test
    public void statusTransitions_areLastWriteWinsNotFlags() {
        ThreadCtrl tc = new ThreadCtrl();
        assertTrue(tc.setThreadResultError());
        assertTrue(tc.isThreadResultError());
        assertFalse("error replaces success (single status value)",
                tc.isThreadResultSuccess());
        assertTrue(tc.setThreadResultCancelled());
        assertTrue(tc.isThreadResultCancelled());
        assertFalse("cancelled replaces error", tc.isThreadResultError());
        assertTrue(tc.setThreadResultSuccess());
        assertTrue(tc.isThreadResultSuccess());
        assertFalse(tc.isThreadResultCancelled());
        assertEquals(ThreadCtrl.THREAD_RESULT_SUCCESS, tc.getThreadResult());
    }

    @Test
    public void threadMessageSetterAcceptsAndStores() {
        ThreadCtrl tc = new ThreadCtrl();
        assertTrue(tc.setThreadMessage("cancelling"));
        assertEquals("cancelling", tc.getThreadMessage());
        assertTrue(tc.setThreadMessage(""));
        assertEquals("", tc.getThreadMessage());
    }

    @Test
    public void threadActiveAndForeground_flagsAreIndependent() {
        ThreadCtrl tc = new ThreadCtrl();
        tc.setThreadActive(true);
        assertTrue(tc.isThreadActive());
        tc.setActivityForeGround(false);
        assertFalse(tc.isActivityForeGround());
        assertTrue("active must not track foreground", tc.isThreadActive());
        tc.setThreadActive(false);
        assertFalse(tc.isThreadActive());
    }

    @Test
    public void initThreadCtrl_resetsVolatileState() {
        ThreadCtrl tc = new ThreadCtrl();
        tc.setThreadActive(true);
        tc.setThreadMessage("busy");
        tc.setThreadResultError();
        tc.setActivityForeGround(false);
        tc.setExtraDataInt(7);
        tc.setExtraDataObject(new Object[]{"x"});

        tc.initThreadCtrl();

        assertFalse("active resets", tc.isThreadActive());
        assertEquals("message clears", "", tc.getThreadMessage());
        assertTrue("status resets to success", tc.isThreadResultSuccess());
        assertEquals(0, tc.getExtraDataInt());
        assertEquals("foreground survives init (upstream keeps it)",
                false, tc.isActivityForeGround());
    }

    @Test
    public void enabledDisabledGate_flagToggles() {
        ThreadCtrl tc = new ThreadCtrl();
        assertTrue("fresh is enabled", tc.isEnabled());
        assertTrue(tc.setDisabled());
        assertFalse(tc.isEnabled());
        assertTrue(tc.setEnabled());
        assertTrue(tc.isEnabled());
        assertTrue("repeat enable still returns true", tc.setEnabled());
    }

    @Test
    public void toString_formatIsPinnedIncludingSeparatorQuirk() {
        ThreadCtrl tc = new ThreadCtrl();
        assertEquals("threadEnabled=1,threadStatus=0, threadMessage=",
                tc.toString());
        tc.setThreadResultCancelled();
        tc.setThreadMessage("stop");
        assertEquals("threadEnabled=1,threadStatus=C, threadMessage=stop",
                tc.toString());
        tc.setDisabled();
        assertEquals("threadEnabled=0,threadStatus=C, threadMessage=stop",
                tc.toString());
    }

    @Test
    public void extraData_roundTripsThroughInitOnlyReset() {
        ThreadCtrl tc = new ThreadCtrl();
        tc.setExtraDataInt(42);
        Object[] objs = {"a", Integer.valueOf(1)};
        tc.setExtraDataObject(objs);
        assertEquals(42, tc.getExtraDataInt());
        // identity, not a defensive copy (live-aar-probed): the engine
        // relies on mutating shared tokens in place
        assertTrue(tc.getExtraDataObject() == objs);
        tc.initThreadCtrl();
        assertEquals(0, tc.getExtraDataInt());
        assertNull(tc.getExtraDataObject());
    }
}
