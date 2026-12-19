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

package com.sentaroh.smbsync2.notification

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sentaroh.android.SMBSync2.R

/**
 * phase37: Notification-owned holder peeled out of GlobalParameters.
 * Carries every notification/window-state field that used to live on
 * GP (NotificationUtil, SyncService and SyncThread access it through
 * gp.notif).
 */
class NotificationHolder {
    @JvmField
    var notificationManager: NotificationManager? = null

    @JvmField
    var notificationEnabled: Boolean = true

    @JvmField
    var notificationSmallIcon: Int = R.drawable.ic_48_smbsync_wait

    @JvmField
    var notification: Notification? = null

    @JvmField
    var notificationBuilder: NotificationCompat.Builder? = null

    @JvmField
    var notificationBigTextStyle: NotificationCompat.BigTextStyle? = null

    @JvmField
    var notificationIntent: Intent? = null

    @JvmField
    var notificationPendingIntent: PendingIntent? = null

    @JvmField
    var notificationLastShowedMessage: String? = null

    @JvmField
    var notificationLastShowedTitle: String = ""

    @JvmField
    var notificationLastShowedWhen: Long = 0

    @JvmField
    var notificationAppName: String = ""

    @JvmField
    var notificationNextShowedTime: Long = 0
}
