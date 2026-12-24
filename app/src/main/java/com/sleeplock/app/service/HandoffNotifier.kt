package com.sleeplock.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sleeplock.app.MainActivity
import com.sleeplock.app.R

/** 媒体接力常驻倒计时通知（每分钟刷新一次）。 */
object HandoffNotifier {

    fun start(context: Context, totalSeconds: Int) {
        update(context, totalSeconds, totalSeconds)
    }

    fun update(context: Context, remainingSeconds: Int, totalSeconds: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        ReminderScheduler.ensureChannels(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, ReminderScheduler.CHANNEL_HANDOFF)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("媒体接力中")
            .setContentText("剩余 " + format(remainingSeconds) + "，到点自动关闭手机")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        nm.notify(ReminderScheduler.NOTIF_HANDOFF, notification)
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            .cancel(ReminderScheduler.NOTIF_HANDOFF)
    }

    fun format(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%d:%02d".format(m, s)
    }
}