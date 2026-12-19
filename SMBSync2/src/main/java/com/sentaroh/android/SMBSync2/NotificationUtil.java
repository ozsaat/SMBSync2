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
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;

import com.sentaroh.android.SMBSync2.Log.LogUtil;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;

public class NotificationUtil {

    final public static String NOTIFICATION_CHANNEL_DEFAULT="SMBSync2";
    final public static String NOTIFICATION_CHANNEL_SOUND="Sound";
    final public static String NOTIFICATION_CHANNEL_VIBRATE="Vibrate";
    final public static String NOTIFICATION_CHANNEL_BOTH="Vibrate_Sound";
    static final public void setNotificationEnabled(GlobalParameters gwa, boolean p) {
        gwa.notif.notificationEnabled = p;
    }

    static final public boolean isNotificationEnabled(GlobalParameters gwa) {
        return gwa.notif.notificationEnabled;
    }

    private static int piFlags(int base_flags) {
        if (Build.VERSION.SDK_INT >= 23) return base_flags | PendingIntent.FLAG_IMMUTABLE;
        return base_flags;
    }

    static final public void initNotification(GlobalParameters gwa, CommonUtilities util, Context c) {
        gwa.notif.notificationManager = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        gwa.notif.notification = new Notification(R.drawable.ic_48_smbsync_wait,
                c.getString(R.string.app_name), 0);

        gwa.notif.notificationAppName = c.getString(R.string.app_name);

        gwa.notif.notificationIntent = new Intent(c, ActivityMain.class);
        gwa.notif.notificationIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        gwa.notif.notificationIntent.setAction(Intent.ACTION_MAIN);
        gwa.notif.notificationIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        gwa.notif.notificationPendingIntent = PendingIntent.getActivity(c, 0, gwa.notif.notificationIntent,
                piFlags(PendingIntent.FLAG_UPDATE_CURRENT));
//        gwa.notificationLargeIcon = BitmapFactory.decodeResource(c.getResources(), gwa.notif.notificationSmallIcon);
        gwa.notif.notificationBuilder = new NotificationCompat.Builder(c);
        gwa.notif.notificationBuilder.setContentIntent(gwa.notif.notificationPendingIntent)
                .setOngoing(true)
                .setAutoCancel(false)
                .setSmallIcon(R.drawable.ic_48_smbsync_wait)//smbsync_animation)
                .setContentTitle(gwa.notif.notificationAppName)
                .setContentText("")
                .setWhen(0)
        ;
        if (Build.VERSION.SDK_INT>=26) {
            gwa.notif.notificationBuilder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
        }
        gwa.notif.notification = gwa.notif.notificationBuilder.build();
        gwa.notif.notificationBigTextStyle =
                new NotificationCompat.BigTextStyle(gwa.notif.notificationBuilder);
        gwa.notif.notificationBigTextStyle
                .setBigContentTitle(gwa.notif.notificationLastShowedTitle)
                .bigText(gwa.notif.notificationLastShowedMessage);

        if (Build.VERSION.SDK_INT>=26) {
            // phase29 (targetSdk 33): channels are CREATE-IF-ABSENT.
            // The historic delete+recreate-every-launch wiped the user's
            // importance/sound/vibration settings on every SyncService
            // start (initNotification runs in the service's onCreate).
            // createNotificationChannel is a NO-OP when the channel id
            // already exists, so a live, user-configured channel is
            // never touched; the defaults below only seed FIRST
            // creation. This mirrors the phase28 bootstrap in
            // showMissedScheduleNotification (which already avoided the
            // delete).
            NotificationChannel def_ch = new NotificationChannel(
                    "SMBSync2",
                    "SMBSync2",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            def_ch.enableLights(false);
            def_ch.setSound(null,null);
            def_ch.enableVibration(false);
            def_ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            gwa.notif.notificationManager.createNotificationChannel(def_ch);

            NotificationChannel sound_ch = new NotificationChannel(
                    "Sound",
                    "Sound",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            sound_ch.enableLights(false);
            sound_ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null);
            sound_ch.enableVibration(false);
            sound_ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            gwa.notif.notificationManager.createNotificationChannel(sound_ch);

            NotificationChannel vibrate_ch = new NotificationChannel(
                    "Vibrate",
                    "Vibrate",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            vibrate_ch.enableLights(false);
            vibrate_ch.setSound(null, null);
            vibrate_ch.enableVibration(true);
            vibrate_ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            gwa.notif.notificationManager.createNotificationChannel(vibrate_ch);

            NotificationChannel vibrate_sound_ch = new NotificationChannel(
                    "Vibrate_Sound",
                    "Vibrate_Sound",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            vibrate_sound_ch.enableLights(false);
            vibrate_sound_ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null);
            vibrate_sound_ch.enableVibration(true);
            vibrate_sound_ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            gwa.notif.notificationManager.createNotificationChannel(vibrate_sound_ch);

        }

    }

    static final public void setNotificationIcon(GlobalParameters gwa, CommonUtilities util,
                                                 int small_icon, int large_icon) {
        gwa.notif.notificationSmallIcon = small_icon;
//        if (gwa.notificationLargeIcon != null) gwa.notificationLargeIcon.recycle();
//        gwa.notificationLargeIcon = BitmapFactory.decodeResource(c.getResources(), large_icon);
        gwa.notif.notificationBuilder.setContentIntent(gwa.notif.notificationPendingIntent)
                .setSmallIcon(gwa.notif.notificationSmallIcon)//smbsync_animation)
                ;//.setLargeIcon(gwa.notificationLargeIcon);
        ;
        if (Build.VERSION.SDK_INT>=26) {
            gwa.notif.notificationBuilder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
        }
        gwa.notif.notification = gwa.notif.notificationBuilder.build();
        gwa.notif.notificationBigTextStyle =
                new NotificationCompat.BigTextStyle(gwa.notif.notificationBuilder);
        gwa.notif.notificationBigTextStyle
                .setBigContentTitle(gwa.notif.notificationLastShowedTitle)
                .bigText(gwa.notif.notificationLastShowedMessage);
    }

    final static public Notification getNotification(GlobalParameters gwa) {
        return gwa.notif.notification;
    }

    //sets the text of the progress message in system notification area when app is in background
    final static public void setNotificationMessage(GlobalParameters gwa, CommonUtilities util, long when,
                                                    String prof, String fp, String msg, String type) {
        if (prof.equals("")) gwa.notif.notificationLastShowedTitle = gwa.notif.notificationAppName;
        else gwa.notif.notificationLastShowedTitle = prof;//gwa.notif.notificationAppName+"       "+prof;

        String[] msg_list = {fp, msg, type};
        String final_msg = "";
        for (String msg_part : msg_list) {//remove empty messages to avoid empty lines in the notification
            if (!msg_part.equals("")) {
                if (final_msg.equals("")) final_msg = msg_part;
                else final_msg = final_msg.concat("\n").concat(msg_part);
            }
        }

        gwa.notif.notificationLastShowedMessage = final_msg;

        gwa.notif.notificationLastShowedWhen = when;
    }

    final static public Notification showOngoingMsg(GlobalParameters gwa, CommonUtilities util, long when,
                                                    String msg) {
        return showOngoingMsg(gwa, util, when, "", "", msg, "");
    }

    final static public Notification showOngoingMsg(GlobalParameters gwa, CommonUtilities util, long when,
                                                    String prof, String msg) {
        return showOngoingMsg(gwa, util, when, prof, "", msg, "");
    }

    final static public Notification showOngoingMsg(GlobalParameters gwa, CommonUtilities util, long when,
                                                    String prof, String fp, String msg) {
        return showOngoingMsg(gwa, util, when, prof, fp, msg, "");
    }

    //draw the system notification with sync progress when app in background
    final static public Notification showOngoingMsg(GlobalParameters gwa, CommonUtilities util, long when,
                                                    String prof, String fp, String msg, String type) {
        setNotificationMessage(gwa, util, when, prof, fp, msg, type);
        gwa.notif.notificationBuilder
                .setContentIntent(gwa.notif.notificationPendingIntent)
                .setContentTitle(gwa.notif.notificationLastShowedTitle)
                .setContentText(gwa.notif.notificationLastShowedMessage)
                .setSmallIcon(gwa.notif.notificationSmallIcon)//smbsync_animation)
//                .setLargeIcon(gwa.notificationLargeIcon)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)//.PRIORITY_MAX)
        ;
        if (when != 0) gwa.notif.notificationBuilder.setWhen(when);
        if (Build.VERSION.SDK_INT>=26) {
            gwa.notif.notificationBuilder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
        }
        gwa.notif.notificationBigTextStyle
                .setBigContentTitle(gwa.notif.notificationLastShowedTitle)
                .bigText(gwa.notif.notificationLastShowedMessage);
        gwa.notif.notification = gwa.notif.notificationBigTextStyle.build();
        if (isNotificationEnabled(gwa))
            gwa.notif.notificationManager.notify(R.string.app_name, gwa.notif.notification);

        return gwa.notif.notification;
    }

    final static public Notification reShowOngoingMsg(GlobalParameters gwa, CommonUtilities util) {
        gwa.notif.notificationBuilder
                .setContentIntent(gwa.notif.notificationPendingIntent)
                .setContentTitle(gwa.notif.notificationLastShowedTitle)
                .setContentText(gwa.notif.notificationLastShowedMessage)
                .setSmallIcon(gwa.notif.notificationSmallIcon)//smbsync_animation)
//                .setLargeIcon(gwa.notificationLargeIcon)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)//.PRIORITY_MAX)
        ;
        if (Build.VERSION.SDK_INT>=26) {
            gwa.notif.notificationBuilder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
        }
        gwa.notif.notificationBuilder.setWhen(gwa.notif.notificationLastShowedWhen);
        gwa.notif.notificationBigTextStyle
                .setBigContentTitle(gwa.notif.notificationLastShowedTitle)
                .bigText(gwa.notif.notificationLastShowedMessage);
        gwa.notif.notification = gwa.notif.notificationBigTextStyle.build();
        if (isNotificationEnabled(gwa))
            gwa.notif.notificationManager.notify(R.string.app_name, gwa.notif.notification);
//		}

        return gwa.notif.notification;
    }

    final static public void showNoticeMsg(Context c, GlobalParameters gwa, CommonUtilities util, String msg, boolean playback_sound, boolean vibration) {
        clearNotification(gwa, util);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(c);
        builder.setOngoing(false)
                .setAutoCancel(true)
                .setSmallIcon(gwa.notif.notificationSmallIcon)//smbsync_animation)
                .setContentTitle(c.getString(R.string.app_name))
                .setContentText(msg)
                .setWhen(System.currentTimeMillis())
        ;

        if (playback_sound) builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
        if (vibration) builder.setVibrate(new long[]{0, 300, 200, 300});
        if (Build.VERSION.SDK_INT>=26) {
            if (playback_sound && vibration) builder.setChannelId(NOTIFICATION_CHANNEL_BOTH);
            else if (playback_sound && !vibration) builder.setChannelId(NOTIFICATION_CHANNEL_SOUND);
            else if (!playback_sound && vibration) builder.setChannelId(NOTIFICATION_CHANNEL_VIBRATE);
            else builder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
        }
        if (gwa.callbackStub != null || (gwa.syncMessageList != null && gwa.syncMessageList.size() > 0)) {
            Intent activity_intent = new Intent(c, ActivityMain.class);
            PendingIntent activity_pi = PendingIntent.getActivity(c, 0, activity_intent, piFlags(PendingIntent.FLAG_UPDATE_CURRENT));
            builder.setContentIntent(activity_pi);
        }
        if (isNotificationEnabled(gwa)) {
            gwa.notif.notificationManager.notify(R.string.app_name, builder.build());
            util.addDebugMsg(1, "I", "showNoticeMsg issued, msg="+msg);
        }
    }

    // targetSdk 31 (phase28): tier-2 recovery for a scheduled sync whose
    // foreground-service start was refused (inexact alarm delivery after the
    // user denied "Alarms & reminders", expedited-job fallback also
    // unavailable). Without this, the inherited catch silently killed the
    // scheduled sync. The tap opens ActivityIntentHandler — a VISIBLE
    // activity, which is exempt from the background FGS-start restriction —
    // replaying this scheduled sync with the same action+extras, so the
    // full scheduled-sync semantics (Wi-Fi options, per-schedule task
    // selection) run through the ordinary service start path.
    final static public void showMissedScheduleNotification(GlobalParameters gwa, Context c,
                                                            LogUtil log,
                                                            String schedule_name_list) {
        String msg = c.getString(R.string.msgs_schedule_missed_fg_start_notification, schedule_name_list);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(c);
        builder.setOngoing(false)
                .setAutoCancel(true)
                .setSmallIcon(gwa.notif.notificationSmallIcon)
                .setContentTitle(c.getString(R.string.app_name))
                .setContentText(msg)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(
                        c.getString(R.string.msgs_schedule_missed_fg_start_notification_detail, schedule_name_list)))
                .setWhen(System.currentTimeMillis())
        ;
        // Channel + manager bootstrap for a receiver/job-spawned process:
        // neither initNotification() (manager + channels) nor
        // SyncService.onCreate has run there on a fresh process. Posting to
        // a nonexistent channel silently drops at 26+ (found by the phase28
        // T2 drill: numPostedByApp stayed 0). Channel creation mirrors
        // initNotification WITHOUT its delete+recreate (creating an existing
        // channel is a no-op — never destroys user channel settings).
        NotificationManager nm = gwa.notif.notificationManager;
        if (nm == null) {
            nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            gwa.notif.notificationManager = nm;
        }
        if (nm == null) {
            log.addDebugMsg(1, "W", "showMissedScheduleNotification: no NotificationManager, cannot notify");
            return;
        }
        if (Build.VERSION.SDK_INT>=26) {
            builder.setChannelId(NOTIFICATION_CHANNEL_DEFAULT);
            NotificationChannel def_ch = new NotificationChannel(
                    NOTIFICATION_CHANNEL_DEFAULT,
                    "SMBSync2",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            def_ch.enableLights(false);
            def_ch.setSound(null,null);
            def_ch.enableVibration(false);
            def_ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            nm.createNotificationChannel(def_ch);
        }
        // Replay through ActivityIntentHandler with the ORIGINAL scheduler
        // action + schedule-names extra (explicit component — bypasses the
        // activity's public intent filter, which only carries the documented
        // ACTION_START_SYNC/ACTION_AUTO_SYNC surface). The handler
        // forwards action+extras to SyncService verbatim, so the tap runs
        // startSyncByScheduler with THIS schedule's full semantics; and
        // because the handler is a visible activity when tapped, its
        // startForegroundService is exempt from the background-FGS-start
        // restriction that killed the original alarm-side start.
        Intent replay_intent = new Intent(c, ActivityIntentHandler.class);
        replay_intent.setAction(ScheduleConstants.SCHEDULER_INTENT_TIMER_EXPIRED);
        replay_intent.putExtra(ScheduleConstants.SCHEDULER_SCHEDULE_NAME_KEY, schedule_name_list);
        PendingIntent replay_pi = PendingIntent.getActivity(c, 0, replay_intent,
                piFlags(PendingIntent.FLAG_UPDATE_CURRENT));
        builder.setContentIntent(replay_pi);
        if (isNotificationEnabled(gwa)) {
            nm.notify(R.string.app_name, builder.build());
            log.addDebugMsg(1, "W", "showMissedScheduleNotification issued, schedules="+schedule_name_list);
        }
    }

    final static public void clearNotification(GlobalParameters gwa, CommonUtilities util) {
        try {
            gwa.notif.notificationManager.cancelAll();
            util.addDebugMsg(1, "I", "clearNotification() issued");
        } catch(SecurityException e) {
            if (util!=null) {
                final StringWriter sw = new StringWriter();
                final PrintWriter pw = new PrintWriter(sw);
                e.printStackTrace(pw);
                pw.flush();
                pw.close();
                util.addLogMsg("E","Error occured at clearNotification()","\n",sw.toString());
            }
        }
    }

}
