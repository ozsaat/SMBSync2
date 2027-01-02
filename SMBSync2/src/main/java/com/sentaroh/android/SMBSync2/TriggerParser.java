package com.sentaroh.android.SMBSync2;

import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_AUTO_SYNC_INTENT;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_EXTRA_PARM_SYNC_PROFILE;
import static com.sentaroh.android.SMBSync2.Constants.SMBSYNC2_START_SYNC_INTENT;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_NAME_MAX_LENGTH;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Pure intent contract. Null extras means the sender supplied no Bundle at all. */
final class TriggerParser {
    private TriggerParser() {}

    static final class Trigger {
        final String action;
        final String[] names; // null only for an automatic request

        private Trigger(String action, String[] names) {
            this.action = action;
            this.names = names;
        }
    }

    static Trigger parsePublic(String action, Map<String, ?> extras) {
        if (SMBSYNC2_AUTO_SYNC_INTENT.equals(action)) {
            return extras == null ? new Trigger(SMBSYNC2_AUTO_SYNC_INTENT, null) : null;
        }
        if (!SMBSYNC2_START_SYNC_INTENT.equals(action)) return null;
        // Legacy START_SYNC without extras runs automatic tasks as an external request.
        if (extras == null) return new Trigger(SMBSYNC2_START_SYNC_INTENT, null);
        return parseNames(SMBSYNC2_START_SYNC_INTENT, extras, SMBSYNC2_EXTRA_PARM_SYNC_PROFILE);
    }

    static Trigger parseTimer(String action, Map<String, ?> extras) {
        if (!SCHEDULER_INTENT_TIMER_EXPIRED.equals(action) || extras == null) return null;
        return parseNames(SCHEDULER_INTENT_TIMER_EXPIRED, extras, SCHEDULER_SCHEDULE_NAME_KEY);
    }

    // SyncRequestItem.sync_task_list capacity. Bound allocation even for separator-only input.
    static final int MAX_NAMES = 1000;
    private static final int MAX_LENGTH = MAX_NAMES * (SYNC_TASK_NAME_MAX_LENGTH + 1) - 1;

    static boolean validName(String name) {
        if (name.length() > SYNC_TASK_NAME_MAX_LENGTH || name.trim().isEmpty() || name.contains(SYNC_TASK_LIST_SEPARATOR)) return false;
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) return false;
        }
        return true;
    }

    private static Trigger parseNames(String action, Map<String, ?> extras, String key) {
        if (extras.size() != 1) return null;
        Object raw = extras.get(key);
        if (!(raw instanceof String)) return null;
        String list = (String) raw;
        if (list.length() > MAX_LENGTH) return null;
        String[] names = list.split(SYNC_TASK_LIST_SEPARATOR, MAX_NAMES + 1);
        if (names.length > MAX_NAMES) return null;
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : names) {
            if (!validName(name) || !seen.add(name)) return null;
        }
        return new Trigger(action, names);
    }
}
