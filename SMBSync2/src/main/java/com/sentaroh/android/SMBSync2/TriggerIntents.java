package com.sentaroh.android.SMBSync2;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import java.util.Collections;
import java.util.Map;

import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_AUTO_SYNC_INTENT;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_EXTRA_PARM_SYNC_PROFILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_START_SYNC_INTENT;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY;

/** The only Android Bundle reads for sync starts. Never copy the caller's Intent or extras. */
final class TriggerIntents {
    private TriggerIntents() {}

    static TriggerParser.Trigger readPublic(Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!SMBSYNC2_START_SYNC_INTENT.equals(action) && !SMBSYNC2_AUTO_SYNC_INTENT.equals(action)) return null;
        return TriggerParser.parsePublic(action, readExtras(intent, SMBSYNC2_EXTRA_PARM_SYNC_PROFILE));
    }

    static TriggerParser.Trigger readTimer(Intent intent) {
        if (intent == null || !SCHEDULER_INTENT_TIMER_EXPIRED.equals(intent.getAction())) return null;
        return TriggerParser.parseTimer(intent.getAction(), readExtras(intent, SCHEDULER_SCHEDULE_NAME_KEY));
    }

    private static Map<String, ?> readExtras(Intent intent, String key) {
        try {
            Bundle extras = intent.getExtras();
            if (extras == null) return null;
            if (extras.size() == 1 && extras.containsKey(key)) {
                return Collections.singletonMap(key, extras.get(key));
            }
        } catch (RuntimeException malformed) {
            // Unparceling can fail on any read. Never turn failure into the no-extras auto trigger.
        }
        return Collections.emptyMap();
    }

    static Intent forService(Context context, TriggerParser.Trigger trigger) {
        Intent out = new Intent(context, SyncService.class).setAction(trigger.action);
        if (trigger.names != null) {
            String key = SCHEDULER_INTENT_TIMER_EXPIRED.equals(trigger.action)
                    ? SCHEDULER_SCHEDULE_NAME_KEY : SMBSYNC2_EXTRA_PARM_SYNC_PROFILE;
            out.putExtra(key, TextUtils.join(SYNC_TASK_LIST_SEPARATOR, trigger.names));
        }
        return out;
    }
}
