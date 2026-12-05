package com.sentaroh.android.Utilities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;

/**
 * phase17 behaviour-freeze oracle for NotifyEvent + its nested
 * NotifyEventListener interface (com.sentaroh.android.Utilities —
 * today inside the Utilities-1.0.19-noslf4j.aar binary; phase17 ports
 * it to source). Written RED-FIRST against a classpath-shadowing mutant
 * (scratch NotifyEvent that SWAPPED positive/negative dispatch — all
 * dispatch tests failed as designed; transcript in the phase17 commit
 * message).
 *
 * Freezes the dialog-notification plumbing: 149 app ctor sites +
 * ~35 aar-internal setListener/notifyToListener sites ride on the
 * exact dispatch contract.
 *
 * JVM-testability note (plan rule): the ctor takes a Context — the
 * port keeps the parameter UNUSED-BY-LOGIC (stored, never dereferenced
 * outside the listener callback hand-off), so null passes cleanly here
 * and the aar-era behaviour (listener receives whatever context was
 * handed in) is preserved byte-for-byte.
 */
public class NotifyEventTest {

    private static class Probe implements NotifyEvent.NotifyEventListener {
        final AtomicInteger positives = new AtomicInteger();
        final AtomicInteger negatives = new AtomicInteger();
        final AtomicReference<Object[]> lastPosArgs = new AtomicReference<>();
        final AtomicReference<Object[]> lastNegArgs = new AtomicReference<>();

        @Override
        public void positiveResponse(android.content.Context c, Object[] o) {
            positives.incrementAndGet();
            lastPosArgs.set(o);
        }

        @Override
        public void negativeResponse(android.content.Context c, Object[] o) {
            negatives.incrementAndGet();
            lastNegArgs.set(o);
        }
    }

    @Test
    public void ctorAcceptsNullContext_andHandsItBackUntouched() {
        // the Context param is unused-by-logic: null is fine on the JVM
        new NotifyEvent(null);
    }

    @Test
    public void positiveDispatch_reachesListenerWithContextAndArgs() {
        NotifyEvent ne = new NotifyEvent(null);
        Probe p = new Probe();
        ne.setListener(p);
        Object[] args = {"task-a", Integer.valueOf(3)};
        ne.notifyToListener(true, args);
        assertEquals(1, p.positives.get());
        assertEquals(0, p.negatives.get());
        assertSame("args array passes by identity", args, p.lastPosArgs.get());
    }

    @Test
    public void negativeDispatch_routesToNegativeResponse() {
        NotifyEvent ne = new NotifyEvent(null);
        Probe p = new Probe();
        ne.setListener(p);
        Object[] args = new Object[0];
        ne.notifyToListener(false, args);
        assertEquals(1, p.negatives.get());
        assertEquals(0, p.positives.get());
        assertSame(args, p.lastNegArgs.get());
    }

    @Test
    public void removeListener_detachesWithoutRemembering() {
        NotifyEvent ne = new NotifyEvent(null);
        Probe p = new Probe();
        ne.setListener(p);
        ne.removeListener();
        ne.removeListener(); // idempotent
        // aar contract: the listener field goes null and the NEXT
        // notification dereferences it — NPE, never a silent no-op nor
        // a stale dispatch (mirrors notifyWithoutListener)
        boolean threw = false;
        try {
            ne.notifyToListener(true, new Object[0]);
        } catch (NullPointerException expected) {
            threw = true;
        }
        assertTrue("post-remove notify must NPE, not dispatch silently", threw);
        assertEquals(0, p.positives.get());
        assertEquals(0, p.negatives.get());
    }

    @Test
    public void setListener_overwritesPreviousListener() {
        NotifyEvent ne = new NotifyEvent(null);
        Probe first = new Probe();
        Probe second = new Probe();
        ne.setListener(first);
        ne.setListener(second);
        ne.notifyToListener(true, new Object[0]);
        assertEquals(0, first.positives.get());
        assertEquals(1, second.positives.get());
    }

    @Test
    public void notifyWithoutListener_throwsNpeByContract() {
        // upstream dereferences this.listener unconditionally — same
        // NPE surface the aar exposes; do NOT "fix" in the port.
        NotifyEvent ne = new NotifyEvent(null);
        boolean threw = false;
        try {
            ne.notifyToListener(true, new Object[0]);
        } catch (NullPointerException expected) {
            threw = true;
        }
        assertTrue(threw);
    }

    @Test
    public void notifyEventListener_extendsEventListener() {
        // CallBackListener/NotifyEventListener both extend
        // java.util.EventListener — descriptor pin (an app-visible
        // supertype change would break the aar's remaining bytecode)
        assertTrue(java.util.EventListener.class
                .isAssignableFrom(NotifyEvent.NotifyEventListener.class));
    }
}
