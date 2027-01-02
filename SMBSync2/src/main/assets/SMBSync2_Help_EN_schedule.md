### Enable schedule  

Enable/disable schedule.  

On Android 12 and later, enabling the schedule also asks for the "Alarms &amp; reminders" permission so that the sync starts at the exact scheduled time. If you do not grant it, scheduled syncs still run, but the start time can be delayed (up to about one hour). You can change this later in the system settings ("Special app access" → "Alarms &amp; reminders"). On Android 13 and later, it also asks for the notification permission so the missed-schedule warning can be shown; if you deny it, schedules still run, but no notifications are shown. Also note that the sound and vibration cues at the end of a synchronization are delivered through the completion notification: if notifications are disabled for the app (or denied on Android 13 and later), these cues will not play.

### Schedule type  

The schedule can be specified as follows.  

- Every hour (for example, at 10 minutes past each hour)
- Every day (Every day at 20:00)  
- Every month (executed at 10:30 on the 10th of every month)  
- Specify day of the week (executed at 21:00 on Monday and Friday)  
- Interval (Every 10 minutes, for example, every 10 minutes after the terminal is restarted)  

### Sync on the last day of every month

This option runs the sync on the last day of each month, including February 28 or 29. If you choose a fixed date instead, months without that date are skipped. For example, a sync set for the 31st skips April.

### Daylight saving time

Hourly, daily, weekly and monthly schedules follow the device’s local time. When the clock moves forward, a skipped time is missed. When the clock moves back, a repeated time runs only once, at its first occurrence. Intervals count elapsed minutes.

### Reset interval schedule time  

Set the synchronization start time to the interval time. (If the interval time is set to 5 minutes and the save button is pressed at 1:10:20, the task starts at 1: 15: 0)  

### Execute all auto sync tasks  

If unchecked, you can select a synchronization task.  

### Edit Sync List  
Press the button to display the edit screen. Select tasks to sync.  

### Turn on Wi-Fi when Wi-Fi is off at the start of sync (<span style="color: red; "><u>Not available on Android 10 or later</u></span>)  

- Delay period before sync after WIFI enable   
Wait time before starting synchronization after turning on Wi-Fi.  

- If you turn on Wi-Fi at the start of sync, turn off Wi-Fi after the end of sync  
If you turned on Wi-Fi at the start of synchronization, turn off Wi-Fi at the end of synchronization.  

### Sync only starts while charging  

You can change the charging option when starting synchronization. For manual synchronization, you can change the option to "Start synchronization regardless of charging", and for scheduled synchronization, you can change the option to "Start synchronization only when charging".  
