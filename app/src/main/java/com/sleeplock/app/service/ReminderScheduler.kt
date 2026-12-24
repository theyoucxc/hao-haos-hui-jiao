package com.sleeplock.app.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sleeplock.app.AppServices
import com.sleeplock.app.R
import com.sleeplock.app.data.SleepPlan
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** 作息闹钟调度：提前提醒（每分钟刷新）+ 到点关闭。 */
object ReminderScheduler {

    private const val REQUEST_REMINDER_START = 1000
    private const val REQUEST_CLOSE = 2000
    private const val REQUEST_HANDOFF_TICK = 3000
    private const val REQUEST_HANDOFF_END = 4000

    fun rescheduleAll(context: Context) {
        val plans = AppServices.db.plans().filter { it.enabled }
        plans.forEach { plan ->
            val closeAt = nextCloseMillis(plan, System.currentTimeMillis()) ?: return@forEach
            scheduleNight(context, plan, closeAt)
        }
    }

    /** 取消该计划当晚的全部闹钟。 */
    fun cancelNight(context: Context, planId: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.cancel(AlarmReceiver.pendingBroadcast(context, AlarmReceiver.ACTION_TICK, (REQUEST_REMINDER_START + planId).toInt()))
        alarm.cancel(AlarmReceiver.pendingBroadcast(context, AlarmReceiver.ACTION_CLOSE, (REQUEST_CLOSE + planId).toInt()))
    }

    fun scheduleNight(context: Context, plan: SleepPlan, closeAtMillis: Long) {
        cancelNight(context, plan.id)

        val remindAt = closeAtMillis - plan.remindMinutes * 60_000L
        val tickIntent = AlarmReceiver.pendingBroadcast(
            context,
            AlarmReceiver.ACTION_TICK,
            (REQUEST_REMINDER_START + plan.id).toInt(),
            mapOf(
                AlarmReceiver.EXTRA_PLAN_ID to plan.id,
                AlarmReceiver.EXTRA_CLOSE_AT to closeAtMillis,
            ),
        )
        setExact(context, remindAt.coerceAtLeast(System.currentTimeMillis()), tickIntent)

        val closeIntent = AlarmReceiver.pendingBroadcast(
            context,
            AlarmReceiver.ACTION_CLOSE,
            (REQUEST_CLOSE + plan.id).toInt(),
            mapOf(
                AlarmReceiver.EXTRA_PLAN_ID to plan.id,
                AlarmReceiver.EXTRA_CLOSE_AT to closeAtMillis,
            ),
        )
        setExact(context, closeAtMillis, closeIntent)
    }

    /** 提醒刷新 tick：从提醒时刻起每分钟一次，直到关闭时间。 */
    fun scheduleNextTick(context: Context, planId: Long, closeAt: Long, tickAt: Long) {
        if (tickAt >= closeAt) return
        val pi = AlarmReceiver.pendingBroadcast(
            context,
            AlarmReceiver.ACTION_TICK,
            (REQUEST_REMINDER_START + planId).toInt(),
            mapOf(
                AlarmReceiver.EXTRA_PLAN_ID to planId,
                AlarmReceiver.EXTRA_CLOSE_AT to closeAt,
            ),
        )
        setExact(context, tickAt, pi)
    }

    // ---------- 媒体接力倒计时 ----------

    fun scheduleHandoffEnd(context: Context, endAtMillis: Long) {
        val pi = AlarmReceiver.pendingBroadcast(
            context,
            AlarmReceiver.ACTION_HANDOFF_END,
            REQUEST_HANDOFF_END,
            mapOf(AlarmReceiver.EXTRA_END_AT to endAtMillis),
        )
        setExact(context, endAtMillis, pi)
    }

    fun scheduleHandoffTick(context: Context, endAt: Long, tickAt: Long) {
        if (tickAt >= endAt) return
        val pi = AlarmReceiver.pendingBroadcast(
            context,
            AlarmReceiver.ACTION_HANDOFF_TICK,
            REQUEST_HANDOFF_TICK,
            mapOf(AlarmReceiver.EXTRA_END_AT to endAt),
        )
        setExact(context, tickAt, pi)
    }

    fun cancelHandoff(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.cancel(AlarmReceiver.pendingBroadcast(context, AlarmReceiver.ACTION_HANDOFF_TICK, REQUEST_HANDOFF_TICK))
        alarm.cancel(AlarmReceiver.pendingBroadcast(context, AlarmReceiver.ACTION_HANDOFF_END, REQUEST_HANDOFF_END))
    }

    // ---------- 提醒通知 ----------

    fun showReminderNotification(context: Context, remainingMinutes: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        ensureChannels(context)
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, com.sleeplock.app.MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_REMIND)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("距离自动关闭手机还有 " + remainingMinutes + " 分钟")
            .setContentText("放下手机，准备睡觉啦")
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_REMIND, notification)
    }

    // ---------- 精确闹钟 ----------

    private fun setExact(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val canExact = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
        if (canExact) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    // ---------- 频道 ----------

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMIND, context.getString(R.string.channel_remind), NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_HANDOFF, context.getString(R.string.channel_handoff), NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CLOSE, context.getString(R.string.channel_close), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    // ---------- 时间计算 ----------

    /** 计算计划下一次关闭时间（未来 8 天内第一个命中）。 */
    fun nextCloseMillis(plan: SleepPlan, nowMillis: Long): Long? {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        val local = LocalTime.of(plan.hour, plan.minute)
        for (offset in 0..7) {
            val day = now.toLocalDate().plusDays(offset.toLong())
            val dayIndex = day.dayOfWeek.value - 1 // Monday=0
            if (!plan.matchesDay(dayIndex)) continue
            val candidate = ZonedDateTime.of(day, local, zone)
            if (candidate.toInstant().toEpochMilli() > nowMillis) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }

    const val CHANNEL_REMIND = "channel_remind"
    const val CHANNEL_HANDOFF = "channel_handoff"
    const val CHANNEL_CLOSE = "channel_close"
    const val NOTIF_REMIND = 101
    const val NOTIF_HANDOFF = 102
    const val NOTIF_CLOSE = 103
}