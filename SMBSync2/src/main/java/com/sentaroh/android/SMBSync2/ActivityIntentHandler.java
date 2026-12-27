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
package com.sentaroh.android.SMBSync2;

import android.app.Activity;
import android.app.FragmentManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Window;

import com.sentaroh.android.Utilities.Dialog.MessageDialogAppFragment;
import com.sentaroh.android.Utilities.NotifyEvent;

public class ActivityIntentHandler extends Activity {
    TriggerParser.Trigger readTrigger(Intent intent) {
        return TriggerIntents.readPublic(intent);
    }

    /** Only the private missed-schedule notification target may replay a timer. */
    public static final class ScheduleReplay extends ActivityIntentHandler {
        @Override
        TriggerParser.Trigger readTrigger(Intent intent) {
            return TriggerIntents.readTimer(intent);
        }
    }

    @Override
    // phase29: framework Activity — AppCompatDelegate cannot locale-overlay
    // it; wrap stays BELOW API 33 only (33+ applies the per-app locales
    // natively).
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(new GlobalParameters().setNewLocale(base, false));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TriggerParser.Trigger trigger = readTrigger(getIntent());
        if (trigger == null) {
            finish();
            return;
        }
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_transrucent);
        Intent in = TriggerIntents.forService(this, trigger);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(in);
            } else {
                startService(in);
            }
            finish();
        } catch (Exception e) {
            final FragmentManager fm = getFragmentManager();
            NotifyEvent ntfy = new NotifyEvent(this);
            ntfy.setListener(new NotifyEvent.NotifyEventListener() {
                @Override
                public void positiveResponse(Context context, Object[] objects) {
                    finish();
                }

                @Override
                public void negativeResponse(Context context, Object[] objects) {}
            });
            String message = "ActivityIntentHandler start service error\n" + e.getMessage();
            MessageDialogAppFragment mdf = MessageDialogAppFragment.newInstance(false, "E", "SMBSync2", message);
            mdf.showDialog(fm, mdf, ntfy);
            new CommonUtilities(this, "IntentHandler", GlobalWorkArea.getGlobalParameters(this), null)
                    .addLogMsg("E", message);
        }
    }
}
