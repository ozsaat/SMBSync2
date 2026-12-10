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
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
OR OTHER DEALINGS IN THE SOFTWARE.
*/

import android.annotation.TargetApi;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PersistableBundle;

import com.sentaroh.android.SMBSync2.Log.LogUtil;

/**
 * phase28 (targetSdk 31): expedited JobScheduler retry for the scheduled-sync
 * foreground-service start.
 *
 * Why this exists: at targetSdk 31 an app running in the background cannot
 * start a foreground service. The exact-alarm delivery path IS exempt
 * ("Android considers exact alarms to be critical... exact alarms aren't
 * affected by foreground service launch restrictions" — platform docs), so
 * with "Alarms &amp; reminders" granted the inherited alarm -&gt;
 * startForegroundService chain keeps working unchanged. When the user DENIES
 * that special app access, SyncReceiver.setTimer arms an INEXACT
 * setAndAllowWhileIdle alarm instead, and an inexact alarm broadcast carries
 * NO FGS-start exemption — the inherited code's catch swallowed the resulting
 * ForegroundServiceStartNotAllowedException and the scheduled sync silently
 * died. This job is the recovery leg for exactly that case.
 *
 * Semantics: expedited jobs (API 31+) run as soon as possible, are less
 * restricted under doze/battery-saver and are exempt from job-deferral
 * delays (JobInfo.Builder#setExpedited guarantees), and JobScheduler
 * grants a running job foreground-service-start standing via
 * Service#getForegroundServiceType-time bounds — the same primitive
 * WorkManager's expedited worker maps to on this API level. Inside
 * onStartJob the process is within an active job context, so the
 * startForegroundService attempt here succeeds where the bare
 * alarm-broadcast context failed.
 *
 * Failure honesty: if even this start is refused (quota exhausted or any
 * other refusal), SyncReceiver's caller posts the missed-schedule
 * notification (user-agency fallback) — silent death is never restored.
 *
 * Era consistency: the expedited retry only exists on API 31+ where
 * setExpedited exists; SyncReceiver era-guards the enqueue accordingly. The
 * service is declared with android:permission=
 * android.permission.BIND_JOB_SERVICE so only the system can bind it.
 */
@TargetApi(31)
public class SyncJobService extends JobService {

    static final int JOB_ID = 1;
    static final String EXTRA_SCHEDULE_NAMES =
            "com.sentaroh.android.SMBSync2.SyncJobService.SCHEDULE_NAMES";

    /**
     * Enqueue the expedited retry. Returns true when the schedule was
     * accepted by JobScheduler (RESULT_SUCCESS), false on any refusal —
     * the caller treats false as "fall through to the notification leg".
     */
    static boolean enqueue(Context c, String schedule_name_list) {
        if (Build.VERSION.SDK_INT < 31) return false;
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null) return false;
        PersistableBundle extras = new PersistableBundle();
        extras.putString(EXTRA_SCHEDULE_NAMES, schedule_name_list);
        JobInfo ji = new JobInfo.Builder(JOB_ID,
                new ComponentName(c, SyncJobService.class))
                .setExpedited(true)
                .setExtras(extras)
                .build();
        int result;
        try {
            result = js.schedule(ji);
        } catch(Exception e) {
            return false;
        }
        return result == JobScheduler.RESULT_SUCCESS;
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        PersistableBundle extras = params.getExtras();
        String schedule_names = extras.getString(EXTRA_SCHEDULE_NAMES, "");
        LogUtil log = createLog(this);
        log.addDebugMsg(1, "I", "SyncJobService onStartJob entered, schedules=" + schedule_names);
        Intent send_intent = new Intent(this, SyncService.class);
        send_intent.setAction(ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED);
        send_intent.putExtra(ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY, schedule_names);
        boolean finished = true;
        try {
            startForegroundService(send_intent);
            log.addDebugMsg(1, "I", "SyncJobService startForegroundService issued for schedule=" + schedule_names);
        } catch(Exception e) {
            log.addDebugMsg(1, "W", "SyncJobService startForegroundService failed. error=" + e.getMessage());
            log.addDebugMsg(1, "W", com.sentaroh.android.Utilities.MiscUtil.getStackTraceString(e));
            try {
                NotificationUtil.showMissedScheduleNotification(
                        GlobalWorkArea.getGlobalParameters(this), this, log, schedule_names);
            } catch(Exception ne) {
                log.addDebugMsg(1, "W", "SyncJobService missed-schedule notification also failed. error=" + ne.getMessage());
            }
            finished = true;
        }
        jobFinished(params, false);
        return !finished ? true : false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        // The system dropped the job (quota, shutdown). The missed-schedule
        // notification leg in SyncReceiver fired only on enqueue-refusal;
        // here the sync attempt already went out (onStartJob ran). Do not
        // reschedule — the scheduler alarm chain re-arms the NEXT occurrence
        // independently; a retry would double-run the sync.
        return false;
    }

    private LogUtil createLog(Context c) {
        GlobalParameters gp = GlobalWorkArea.getGlobalParameters(c);
        gp.loadSettingsParms(c);
        gp.setLogParms(c, gp);
        return new LogUtil(c, "SyncJob", gp);
    }

}
