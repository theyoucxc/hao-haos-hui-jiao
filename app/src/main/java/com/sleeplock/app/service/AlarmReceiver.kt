package com.sleeplock.app.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sleeplock.app.AppServices
import com.sleeplock.core.enforce.LockController
import com.sleeplock.core.media.MediaGate

/** 闹钟/提醒/接力到点的统一接收器。 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK -> handleTick(context, intent)
            ACTION_CLOSE -> handleClose(context, intent)
            ACTION_HANDOFF_TICK -> handleHandoffTick(context, intent)
            ACTION_HANDOFF_END -> handleHandoffEnd(context)
            ACTION_BOOT -> AppServices.rescheduleAll()
        }
    }

    private fun handleTick(context: Context, intent: Intent) {
        val planId = intent.getLongExtra(EXTRA_PLAN_ID, -1L)
        val closeAt = intent.getLongExtra(EXTRA_CLOSE_AT, 0L)
        val now = System.currentTimeMillis()
        if (closeAt <= 0L) return
        if (now < closeAt) {
            val remainingMin = ((closeAt - now) / 60_000L).coerceAtLeast(1L)
            ReminderScheduler.showReminderNotification(context, remainingMin.toInt())
            ReminderScheduler.scheduleNextTick(context, planId, closeAt, now + 60_000L)
        } else {
            handleClose(context, intent)
        }
    }

    private fun handleClose(context: Context, intent: Intent) {
        val planId = intent.getLongExtra(EXTRA_PLAN_ID, -1L)
        if (planId >= 0L) {
            AppServices.db.plan(planId)?.takeIf { it.vibration }?.let { vibrate(context) }
        }
        performClose(context)
    }

    /** 到点轻震动（可选，默认关）。 */
    private fun vibrate(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
                vm.vibrate(android.os.CombinedVibration.createParallel(android.os.VibrationEffect.createOneShot(400, android.os.VibrationEffect.DEFAULT_AMPLITUDE)))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(android.os.VibrationEffect.createOneShot(400, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(400)
                }
            }
        } catch (t: Throwable) {
            // 无震动权限或硬件时静默
        }
    }

    private fun performClose(context: Context) {
        AppServices.engine.onCloseTimeReached()
        AppServices.recordLockEvent()
        LockController.lockNow()
        AppServices.openIntercept(delayMs = 1600L)
    }

    private fun handleHandoffTick(context: Context, intent: Intent) {
        val endAt = intent.getLongExtra(EXTRA_END_AT, 0L)
        val now = System.currentTimeMillis()
        if (endAt <= 0L) return
        if (now < endAt) {
            val remaining = ((endAt - now) / 1000L).toInt().coerceAtLeast(1)
            HandoffNotifier.update(context, remaining, 0)
            ReminderScheduler.scheduleHandoffTick(context, endAt, now + 60_000L)
        } else {
            handleHandoffEnd(context)
        }
    }

    private fun handleHandoffEnd(context: Context) {
        HandoffNotifier.cancel(context)
        MediaGate.expireHandoff()
        AppServices.recordEvent("handoff_end", 0)
    }

    companion object {
        const val ACTION_TICK = "com.sleeplock.app.action.TICK"
        const val ACTION_CLOSE = "com.sleeplock.app.action.CLOSE"
        const val ACTION_HANDOFF_TICK = "com.sleeplock.app.action.HANDOFF_TICK"
        const val ACTION_HANDOFF_END = "com.sleeplock.app.action.HANDOFF_END"
        const val ACTION_BOOT = "com.sleeplock.app.action.BOOT"

        const val EXTRA_PLAN_ID = "plan_id"
        const val EXTRA_CLOSE_AT = "close_at"
        const val EXTRA_TOTAL_SECONDS = "total_seconds"
        const val EXTRA_END_AT = "end_at"

        fun pendingBroadcast(
            context: Context,
            action: String,
            requestCode: Int,
            extras: Map<String, Any> = emptyMap(),
        ): PendingIntent {
            val intent = Intent(context, AlarmReceiver::class.java).setAction(action)
            extras.forEach { (k, v) ->
                when (v) {
                    is Int -> intent.putExtra(k, v)
                    is Long -> intent.putExtra(k, v)
                    is String -> intent.putExtra(k, v)
                    is Boolean -> intent.putExtra(k, v)
                }
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}