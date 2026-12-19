/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.
*/

package com.sentaroh.android.SMBSync2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;

import com.sentaroh.android.Utilities.NotifyEvent;
import com.sentaroh.smbsync2.sync.DefaultSyncEngineGateway;
import com.sentaroh.smbsync2.sync.SyncEngineGateway;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;

/**
 * phase37 oracle for the SyncEngineGateway seam. Pins the launch
 * contract SyncService.startSyncThread() used before the gateway was
 * introduced: new engine thread, name "SyncThread",
 * priority Thread.MIN_PRIORITY, start() called once.
 */
public class SyncEngineGatewayTest {
    private static class RecordingThread extends Thread {
        int startCount = 0;

        @Override
        public synchronized void start() {
            startCount++;
        }
    }

    @Test
    public void defaultGateway_launchesEngineWithPrePhase37Contract() {
        final AtomicReference<RecordingThread> created = new AtomicReference<>();
        final AtomicReference<Object> seenGp = new AtomicReference<>();
        final AtomicReference<Object> seenNtfy = new AtomicReference<>();
        final AtomicReference<Object> seenCtx = new AtomicReference<>();
        final GlobalParameters gp = new GlobalParameters();
        final NotifyEvent ntfy = new NotifyEvent(null);

        SyncEngineGateway gateway = new DefaultSyncEngineGateway(
                (Context c, GlobalParameters g, NotifyEvent n) -> {
                    seenCtx.set(c);
                    seenGp.set(g);
                    seenNtfy.set(n);
                    RecordingThread t = new RecordingThread();
                    created.set(t);
                    return t;
                });

        Context ctx = new ContextWrapper(null);
        gateway.startSyncEngine(ctx, gp, ntfy);

        RecordingThread engine = created.get();
        assertTrue("engine thread must be created", engine != null);
        assertEquals("engine thread name", "SyncThread", engine.getName());
        assertEquals("engine thread priority", Thread.MIN_PRIORITY, engine.getPriority());
        assertEquals("engine thread started exactly once", 1, engine.startCount);
        assertEquals("context passed through", ctx, seenCtx.get());
        assertEquals("gp passed through", gp, seenGp.get());
        assertEquals("ntfy passed through", ntfy, seenNtfy.get());
    }

    @Test
    public void defaultGateway_noArgConstructorExistsForJavaCallers() {
        SyncEngineGateway gateway = new DefaultSyncEngineGateway();
        assertTrue(gateway != null);
    }
}
