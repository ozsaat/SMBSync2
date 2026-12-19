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

package com.sentaroh.smbsync2.sync

import android.content.Context
import com.sentaroh.android.SMBSync2.GlobalParameters
import com.sentaroh.android.Utilities.NotifyEvent

/**
 * phase37: the single seam between SyncService and the sync engine
 * (SyncThread). SyncService.startSyncThread() used to construct and
 * start SyncThread directly; future WorkManager / FGS swaps happen
 * behind this interface while the engine stays untouched.
 *
 * The engine's wait()/AIDL handshake is never converted mechanically
 * (redesign barrier) — the gateway only owns launching the engine
 * thread with the existing contract.
 */
interface SyncEngineGateway {
    fun startSyncEngine(
        context: Context,
        gp: GlobalParameters,
        ntfy: NotifyEvent,
    )
}
