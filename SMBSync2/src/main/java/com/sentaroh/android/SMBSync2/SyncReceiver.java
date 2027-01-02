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

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.os.PowerManager.WakeLock;

import com.sentaroh.android.SMBSync2.Log.LogUtil;
import com.sentaroh.android.Utilities.MiscUtil;
import com.sentaroh.android.Utilities.StringUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.TimeZone;

import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_SET_TIMER;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_SET_TIMER_IF_NOT_SET;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY;

public class SyncReceiver extends BroadcastReceiver {

    @SuppressLint("Wakelock")
    @Override
    final public void onReceive(Context c, Intent received_intent) {
        WakeLock wl =
                ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK
                                | PowerManager.ON_AFTER_RELEASE, "Receiver");
        try {wl.acquire(1000); } catch(Exception e) {};
        String action = received_intent.getAction();
        if (action != null) {
            if (action.equals(SCHEDULER_INTENT_SET_TIMER)) {
                requestSetTimer(c, false);
            } else if (action.equals(SCHEDULER_INTENT_SET_TIMER_IF_NOT_SET)) {
                requestSetTimer(c, true);
            } else if (action.equals(SCHEDULER_INTENT_TIMER_EXPIRED)) {
                GlobalParameters gp = initGlobalParameters(c);
                LogUtil log = createLog(c, gp);
                if (received_intent.getExtras() != null && received_intent.getExtras().containsKey(SCHEDULER_SCHEDULE_NAME_KEY)) {
                    log.addDebugMsg(1, "I", "Receiver action=" + action);
                    timerExpired(c, gp, log, received_intent.getStringExtra(SCHEDULER_SCHEDULE_NAME_KEY));
                }
            } else {
                GlobalParameters gp = initGlobalParameters(c);
                LogUtil log = createLog(c, gp);
                log.addDebugMsg(1, "I", "Receiver action=" + action);
            }
        }
    }

    static void requestSetTimer(Context c, boolean only_if_not_set) {
        GlobalParameters gp = initGlobalParameters(c);
        LogUtil log = createLog(c, gp);
        log.addDebugMsg(1, "I", "Receiver requestSetTimer entered, only_if_not_set="+only_if_not_set+
                ", settingScheduleSyncEnabled="+gp.settingScheduleSyncEnabled);
        ArrayList<ScheduleItem> sched_list = loadScheduleData(c, gp, log);
        if (only_if_not_set && gp.settingScheduleSyncEnabled && pendingTimer(c) != null) {
            if (gp.ui.armedSchedule != null) return;
            NextSchedule pending = NextSchedule.pending(sched_list,
                    ScheduleUtil.getSchedulerLastScheduleTime(c), TimeZone.getDefault());
            if (pending != null) publishTimer(c, gp, sched_list, pending);
            return;
        }
        setTimer(c, gp, log, sched_list);
    }

    static void onSystemEvent(Context c, String action) {
        GlobalParameters gp = initGlobalParameters(c);
        LogUtil log = createLog(c, gp);
        log.addDebugMsg(1, "I", "SystemEventReceiver action=" + action);
        ArrayList<ScheduleItem> sched_list = loadScheduleData(c, gp, log);
        long now = System.currentTimeMillis();
        for (ScheduleItem si : sched_list) si.scheduleLastExecTime = now;
        ScheduleUtil.saveScheduleData(c, gp, sched_list, true);//Use apply by shared preference edit
        setTimer(c, gp, log, sched_list);
    }

    private static void timerExpired(Context c, GlobalParameters gp, LogUtil log, String schedule_name_list) {
        ArrayList<ScheduleItem> sched_list = loadScheduleData(c, gp, log);
        Intent send_intent = new Intent(c, SyncService.class);
        send_intent.setAction(SCHEDULER_INTENT_TIMER_EXPIRED);
        send_intent.putExtra(SCHEDULER_SCHEDULE_NAME_KEY, schedule_name_list);
        try {
            if (Build.VERSION.SDK_INT>=26) {
                c.startForegroundService(send_intent);
            } else {
                c.startService(send_intent);
            }
        } catch(Exception e) {
            // targetSdk 31 (phase28): a ForegroundServiceStartNotAllowedException
            // here means this delivery carried no foreground-service-start
            // exemption — an INEXACT alarm ("Alarms & reminders" denied, see
            // the canScheduleExactAlarms() era-split in setTimer), or an
            // unexpected refusal. The inherited code swallowed this failure
            // and the scheduled sync SILENTLY DIED. Two-tier recovery now:
            //  1. expedited JobScheduler retry (SyncJobService, API 31+ —
            //     expedited work is the platform-sanctioned "important work
            //     from the background" primitive at 31; platform docs:
            //     "When targeting Android 12 or higher, foreground services
            //     remain available to you through the corresponding
            //     setForeground method" — WorkManager's expedited worker maps
            //     to this same JobScheduler primitive, adopted directly to
            //     keep the fragile dependency graph untouched).
            //     If the enqueue/start is refused, tier 2 fires.
            //  2. missed-schedule notification whose tap opens a visible
            //     activity (ScheduleReplay), which replays THIS
            //     scheduled sync with the same semantics — a visible
            //     activity makes the FGS start legal by exemption.
            // setTimer below still re-arms the NEXT occurrence, so nothing
            // is lost beyond this one start either way.
            log.addDebugMsg(1, "W", "startForegroundService failed (" + e.getClass().getSimpleName() +
                    "), falling back. error=" + e.getMessage());
            log.addDebugMsg(1, "W", MiscUtil.getStackTraceString(e));
            if (Build.VERSION.SDK_INT >= 31 && SyncJobService.enqueue(c, schedule_name_list)) {
                log.addDebugMsg(1, "W", "expedited fallback job enqueued for schedule=" + schedule_name_list);
            } else {
                try {
                    NotificationUtil.showMissedScheduleNotification(gp, c, log, schedule_name_list);
                } catch(Exception ne) {
                    log.addDebugMsg(1, "W", "missed-schedule notification also failed. error=" + ne.getMessage());
                }
            }
        }
        long now = System.currentTimeMillis();
        for (String name : schedule_name_list.split(",")) {
            ScheduleItem item = ScheduleUtil.getScheduleInformation(sched_list, name);
            if (item != null) item.scheduleLastExecTime = now;
        }
        ScheduleUtil.saveScheduleData(c, gp, sched_list);
        setTimer(c, gp, log, sched_list);
    }

    private static GlobalParameters initGlobalParameters(Context c) {
        GlobalParameters gp = GlobalWorkArea.getGlobalParameters(c);
        gp.loadSettingsParms(c);
        gp.setLogParms(c, gp);
        return gp;
    }

    private static LogUtil createLog(Context c, GlobalParameters gp) {
        return new LogUtil(c, "Receiver", gp);
    }

    private static ArrayList<ScheduleItem> loadScheduleData(Context c, GlobalParameters gp, LogUtil log) {
        ArrayList<ScheduleItem> sched_list = ScheduleUtil.loadScheduleData(c, gp);
        if (gp.settingDebugLevel >= 2)
            for (ScheduleItem si : sched_list) {
                log.addDebugMsg(2, "I", "loadScheduleData " +
                        "enabled=" + si.scheduleEnabled +
                        ", name=" + si.scheduleName +
                        ", type=" + si.scheduleType +
                        ", sync=" + si.syncTaskList +
                        ", group=" + si.syncGroupList +
                        ", hours=" + si.scheduleHours +
                        ", minutes=" + si.scheduleMinutes +
                        ", dw=" + si.scheduleDayOfTheWeek +
                        ", Wifi On=" + si.syncWifiOnBeforeStart +
                        ", Wifi Off=" + si.syncWifiOffAfterEnd +
                        ", Wifi On dlayed=" + si.syncDelayAfterWifiOn
                );
            }
        return sched_list;
    }

    static private void setTimer(Context c, GlobalParameters gp, LogUtil log, ArrayList<ScheduleItem> sched_list) {
        log.addDebugMsg(1, "I", "setTimer entered, settingScheduleSyncEnabled="+gp.settingScheduleSyncEnabled);
        cancelTimer(c, gp, log);
        NextSchedule next = gp.settingScheduleSyncEnabled
                ? NextSchedule.select(sched_list, System.currentTimeMillis(), TimeZone.getDefault()) : null;
        gp.ui.scheduleAlarmFailed = next != null && next.time != NextSchedule.NONE && !armTimer(c, log, next);
        publishTimer(c, gp, sched_list, gp.ui.scheduleAlarmFailed ? null : next);
    }

    private static void publishTimer(Context c, GlobalParameters gp, ArrayList<ScheduleItem> sched_list, NextSchedule next) {
        gp.ui.armedSchedule = next;
        ScheduleUtil.showNextSchedule(c, gp, next);
        if (gp.ui.syncScheduleAdapter != null) {
            // Keep the live adapter's interval anchors current across expiry and system events.
            HashMap<String, Long> anchors = new HashMap<>();
            for (ScheduleItem saved : sched_list) anchors.put(saved.scheduleName, saved.scheduleLastExecTime);
            for (ScheduleItem live : gp.syncScheduleList) {
                Long anchor = anchors.get(live.scheduleName);
                if (anchor != null) live.scheduleLastExecTime = anchor;
            }
            gp.ui.syncScheduleAdapter.notifyDataSetChanged();
        }
    }

    private static boolean armTimer(Context c, LogUtil log, NextSchedule next) {
        long time = next.time;
        String sched_names = next.names;
        long prev_set_time=ScheduleUtil.getSchedulerLastScheduleTime(c);
        log.addDebugMsg(1, "I", "setTimer result=" + StringUtil.convDateTimeTo_YearMonthDayHourMinSec(time) + ", name=(" + sched_names+")"+
                ", Next schedule UTC=("+CommonUtilities.convertDateTimeWithTimzone("UTC", time)+"), TimeValue="+time+
                ", Prev schedule UTC=("+CommonUtilities.convertDateTimeWithTimzone("UTC", prev_set_time)+"), TimeValue="+prev_set_time);
        Intent in = new Intent();
        in.setAction(SCHEDULER_INTENT_TIMER_EXPIRED);
        in.putExtra(SCHEDULER_SCHEDULE_NAME_KEY, sched_names);
        in.setClass(c, SyncReceiver.class);
        PendingIntent pi = null;
        try {
            pi = PendingIntent.getBroadcast(c, 0, in, piFlags(PendingIntent.FLAG_UPDATE_CURRENT));
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (Build.VERSION.SDK_INT >= 23 && canScheduleExact(c, am)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                // targetSdk 31 (phase28): "Alarms & reminders" special
                // app access denied — setExactAndAllowWhileIdle would
                // throw SecurityException. setAndAllowWhileIdle is
                // the sanctioned fallback (never before trigger time;
                // ≤1h deferral at 31+, subject to doze batching).
                // Its INEXACT delivery is not FGS-start-exempt, so
                // timerExpired() pairs with the expedited-job
                // fallback for that leg.
                log.addDebugMsg(1, "W", "Exact alarm capability not granted (canScheduleExactAlarms=false), arming inexact setAndAllowWhileIdle fallback");
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, time, pi);
            }
        } catch(Exception e) {
            if (pi != null) pi.cancel();
            log.addDebugMsg(1, "W", "setTimer failed: " + e.getClass().getSimpleName());
            return false;
        }
        ScheduleUtil.setSchedulerLastScheduleTime(c, time);
        return true;
    }

    private static PendingIntent pendingTimer(Context c) {
        Intent iw = new Intent();
        iw.setAction(SCHEDULER_INTENT_TIMER_EXPIRED);
        iw.setClass(c, SyncReceiver.class);
        return PendingIntent.getBroadcast(c, 0, iw, piFlags(PendingIntent.FLAG_NO_CREATE));
    }

    // targetSdk 31 (phase28): SCHEDULE_EXACT_ALARM is declared, but it is a
    // revocable special-app-access permission — on API 31+ the grant state
    // must be probed before every exact arming (on 31 it is pre-granted for
    // target<=31 apps; Android 14 stopped pre-granting and revocation kills
    // the process + cancels pending exact alarms, so the probe is mandatory
    // on every path, not cached).
    private static boolean canScheduleExact(Context c, AlarmManager am) {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            return am.canScheduleExactAlarms();
        } catch(Exception e) {
            return false;
        }
    }

    private static int piFlags(int base_flags) {
        if (Build.VERSION.SDK_INT >= 23) return base_flags | PendingIntent.FLAG_IMMUTABLE;
        return base_flags;
    }

    static private void cancelTimer(Context c, GlobalParameters gp, LogUtil log) {
        if (gp.settingDebugLevel > 0) log.addDebugMsg(1, "I", "cancelTimer entered");
        PendingIntent pi = pendingTimer(c);
        if (pi == null) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi);
        pi.cancel();
    }
}
