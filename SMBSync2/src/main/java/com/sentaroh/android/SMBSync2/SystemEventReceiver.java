package com.sentaroh.android.SMBSync2;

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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.os.PowerManager.WakeLock;

/**
 * phase11 IPC split: owns the SYSTEM broadcasts only (BOOT_COMPLETED,
 * DATE_CHANGED, TIMEZONE_CHANGED, TIME_SET, PACKAGE_REPLACED). Declared
 * android:exported="false" — these protected system actions are sent by
 * the system, which delivers to unexported receivers. All state lives in
 * SyncReceiver's package-private helpers so no receiver holds mutable
 * statics (the retired SyncReceiver antipattern); the scheduling state
 * itself is a GlobalWorkArea singleton owned by the process.
 */
public class SystemEventReceiver extends BroadcastReceiver {

    @android.annotation.SuppressLint("Wakelock")
    @Override
    final public void onReceive(Context c, Intent received_intent) {
        WakeLock wl =
                ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK
                                | PowerManager.ON_AFTER_RELEASE, "smbsync2:SystemEventReceiver");
        try {wl.acquire(1000); } catch(Exception e) {};
        String action = received_intent.getAction();
        if (action != null) SyncReceiver.onSystemEvent(c, action);
    }

}
