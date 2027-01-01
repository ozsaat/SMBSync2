package com.sentaroh.smbsync2.sync;

import com.sentaroh.android.Utilities.ThreadCtrl;

import org.junit.Test;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static com.sentaroh.android.SMBSync2.Constants.*;
import static org.junit.Assert.*;

public class ConfirmHandshakeTest {
    private final ThreadCtrl control = new ThreadCtrl();
    private final ConfirmHandshake<Object> gate = new ConfirmHandshake<>(control);
    private final ConfirmHandshake.Decisions decisions = new ConfirmHandshake.Decisions();
    private final Object owner = new Object();

    private class Run extends Thread implements ConfirmHandshake.Effects<Object> {
        final String type;
        final CountDownLatch shown = new CountDownLatch(1), proceed = new CountDownLatch(1);
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        ConfirmHandshake.Prompt prompt;
        Object hiddenOwner;
        boolean approved, interrupted, manual = true;
        int released, acquired, notices, cleared, hidden;
        String fault = "";

        Run(String type) {
            this.type = type;
            setDaemon(true);
        }

        @Override public void run() {
            try {
                approved = gate.ask(decisions, manual, type, "source", "target", this);
                interrupted = isInterrupted();
            } catch (Throwable t) {
                failure.set(t);
            }
        }

        @Override public void pause() {
            assertFalse(Thread.holdsLock(gate));
            assertTrue(gate.active());
            released++;
            notices++;
            if ("pause".equals(fault)) throw new IllegalStateException();
        }

        @Override public void show(Object callback) throws Exception {
            assertFalse(Thread.holdsLock(gate));
            assertSame(owner, callback);
            prompt = gate.pending(owner);
            assertEquals(type, prompt.type);
            assertEquals("source", prompt.path);
            assertEquals("target", prompt.destination);
            assertEquals(1, released);
            shown.countDown();
            if ("show".equals(fault)) throw new IOException();
            assertTrue(proceed.await(3, TimeUnit.SECONDS));
        }

        @Override public void hide(Object callback) throws Exception {
            assertFalse(Thread.holdsLock(gate));
            assertNull(gate.pending(callback));
            hiddenOwner = callback;
            hidden++;
            if ("hide".equals(fault)) throw new IOException();
        }

        @Override public void resumeSync() {
            assertFalse(Thread.holdsLock(gate));
            acquired++;
            cleared++;
        }

        Run publish() throws Exception {
            gate.attach(owner);
            start();
            assertTrue(shown.await(3, TimeUnit.SECONDS));
            return this;
        }

        void waiting() throws Exception {
            proceed.countDown();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (getState() != State.WAITING && isAlive() && System.nanoTime() < deadline) {
                Thread.yield();
            }
            assertEquals(State.WAITING, getState());
        }

        void finish(boolean expected) throws Exception {
            proceed.countDown();
            join(3000);
            assertFalse("stuck worker", isAlive());
            if (failure.get() != null) throw new AssertionError(failure.get());
            assertEquals(expected, approved);
            assertEquals(released, acquired);
            assertEquals(notices, cleared);
            assertFalse(gate.active());
            assertNull(gate.pending(owner));
        }
    }

    @Test public void earlyReplyIsConsumedOnceAndCannotAnswerNextQuestion() throws Exception {
        long previous = 0;
        for (String type : new String[]{"Copy", "DeleteFile", "DeleteDir", "Move", "Archive", "Conflict", "Copy"}) {
            Run run = new Run(type).publish();
            assertFalse(gate.reply(previous, SMBSYNC2_CONFIRM_RESP_YESALL));
            previous = run.prompt.id;
            assertTrue(gate.reply(previous, SMBSYNC2_CONFIRM_RESP_NO));
            assertNull(gate.pending(owner));
            assertFalse(gate.reply(previous, SMBSYNC2_CONFIRM_RESP_YES));
            run.finish(false);
            assertEquals(1, run.hidden);
            assertFalse(gate.reply(previous, SMBSYNC2_CONFIRM_RESP_YES));
        }
        assertTrue(control.isEnabled());
    }

    @Test public void spuriousWakeNeedsRealReplyEvenAfterApproval() throws Exception {
        Run first = new Run("Copy").publish();
        assertTrue(gate.reply(first.prompt.id, SMBSYNC2_CONFIRM_RESP_YES));
        first.finish(true);
        Run run = new Run("Copy").publish();
        run.waiting();
        synchronized (gate) {
            gate.notifyAll();
            // Make the worker contend for the monitor before checking it waits again.
            long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (run.getState() != Thread.State.BLOCKED && System.nanoTime() < until) Thread.yield();
            assertEquals(Thread.State.BLOCKED, run.getState());
        }
        run.waiting();
        assertTrue(gate.reply(run.prompt.id, SMBSYNC2_CONFIRM_RESP_NO));
        run.finish(false);
    }

    @Test public void liveRebindRekeysAndStaleDetachCannotDismissSuccessor() throws Exception {
        Run run = new Run("Conflict").publish();
        run.waiting();
        Object replacement = new Object();
        gate.attach(replacement);
        gate.detach(owner);
        assertNull(gate.pending(owner));
        ConfirmHandshake.Prompt restored = gate.pending(replacement);
        assertEquals("target", restored.destination);
        assertFalse(gate.reply(run.prompt.id, SMBSYNC2_CONFIRM_RESP_YES));
        assertTrue(gate.reply(restored.id, SMBSYNC2_CONFIRM_RESP_NO));
        run.finish(false);
        assertSame(replacement, run.hiddenOwner);
        assertNull(gate.pending(replacement));
        assertTrue(control.isEnabled());
    }

    @Test public void detachWithoutSuccessorCancelsAndRebindCannotRevive() throws Exception {
        Run run = new Run("Archive").publish();
        run.waiting();
        gate.detach(owner);
        gate.attach(owner);
        assertFalse(gate.reply(run.prompt.id, SMBSYNC2_CONFIRM_RESP_YES));
        run.finish(false);
        assertFalse(control.isEnabled());
    }

    @Test public void interruptCancelsAndRestoresInterruptStatus() throws Exception {
        Run run = new Run("DeleteFile").publish();
        run.waiting();
        run.interrupt();
        run.finish(false);
        assertTrue(run.interrupted);
        assertFalse(control.isEnabled());
        assertEquals(1, run.hidden);
    }

    @Test public void cancellationWakesAndWinsOverUnconsumedYes() throws Exception {
        Run run = new Run("Copy").publish();
        run.waiting();
        gate.cancel();
        run.finish(false);
        assertFalse(control.isEnabled());
        control.initThreadCtrl();
        Run next = new Run("DeleteDir").publish();
        assertTrue(gate.reply(next.prompt.id, SMBSYNC2_CONFIRM_RESP_YESALL));
        gate.cancel();
        next.finish(false);
        assertFalse(control.isEnabled());
    }

    @Test public void noCallbackPreCancelledAndUnattendedHaveNoWaitOrApproval() throws Exception {
        Run missing = new Run("Conflict");
        missing.start();
        missing.finish(false);
        assertFalse(control.isEnabled());
        gate.attach(owner);
        Run cancelled = new Run("Copy");
        cancelled.start();
        cancelled.finish(false);
        assertEquals(0, cancelled.released);
        control.initThreadCtrl();
        gate.background(true);
        Run unattended = new Run("Archive");
        unattended.manual = false;
        unattended.start();
        unattended.finish(false);
        assertFalse(control.isEnabled());
        assertEquals(0, unattended.released);
    }

    @Test public void manualBackgroundAndResumeRetainOneQuestion() throws Exception {
        Run run = new Run("Conflict").publish();
        run.waiting();
        gate.background(true);
        gate.background(false);
        assertSame(run.prompt, gate.pending(owner));
        assertTrue(gate.reply(run.prompt.id, SMBSYNC2_CONFIRM_RESP_YES));
        run.finish(true);
        Run other = new Run("Copy");
        other.manual = false;
        other.publish();
        other.waiting();
        gate.background(true);
        other.finish(false);
        assertFalse(control.isEnabled());
    }

    @Test public void faultsAlwaysUnwindAndNeverApprove() throws Exception {
        gate.attach(owner);
        for (String fault : new String[]{"pause", "show", "hide"}) {
            control.initThreadCtrl();
            Run run = new Run("Move");
            run.fault = fault;
            if ("hide".equals(fault)) {
                run.publish();
                assertTrue(gate.reply(run.prompt.id, SMBSYNC2_CONFIRM_RESP_YES));
            } else run.start();
            run.finish(false);
            assertFalse(control.isEnabled());
            assertEquals(1, run.acquired);
        }
    }

    @Test public void malformedAndCancelRepliesAbort() throws Exception {
        for (int value : new int[]{0, 3, -3, SMBSYNC2_CONFIRM_RESP_CANCEL}) {
            control.initThreadCtrl();
            Run run = new Run("Archive").publish();
            assertTrue(gate.reply(run.prompt.id, value));
            run.finish(false);
            assertFalse(control.isEnabled());
        }
    }

    @Test public void stickyChoicesArePerTypeWithOneDeleteGroup() throws Exception {
        for (String type : new String[]{"Copy", "DeleteFile", "Move", "Conflict", "Archive"}) {
            Run run = new Run(type).publish();
            boolean yes = type.equals("DeleteFile") || type.equals("Conflict");
            assertTrue(gate.reply(run.prompt.id, yes ? SMBSYNC2_CONFIRM_RESP_YESALL : SMBSYNC2_CONFIRM_RESP_NOALL));
            run.finish(yes);
            Run sticky = new Run(type.equals("DeleteFile") ? "DeleteDir" : type);
            sticky.start();
            sticky.finish(yes);
            assertEquals(0, sticky.released);
        }
        gate.cancel();
        Run stopped = new Run("Conflict");
        stopped.start();
        stopped.finish(false);
    }
}
