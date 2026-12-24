package com.sleeplock.app.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.sleeplock.app.AppServices
import com.sleeplock.app.MainActivity
import com.sleeplock.app.R
import com.sleeplock.core.media.HandoffPolicy
import com.sleeplock.core.media.LocalPlaybackService
import com.sleeplock.core.media.MediaGate
import com.sleeplock.core.media.TrackEndDetector

/** 自家播放器：本地音视频 + 播完本集自动封锁。 */
class LocalPlayerService : LocalPlaybackService() {

    override fun onPlayerReady(player: androidx.media3.exoplayer.ExoPlayer) {
        val detector = TrackEndDetector(player) {
            if (AppServices.currentHandoff?.policy is HandoffPolicy.AfterCurrentTrack) {
                MediaGate.expireHandoff()
            }
        }
        player.addListener(detector)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val uriText = intent.getStringExtra(EXTRA_URI)
                if (uriText != null) {
                    playEpisode(Uri.parse(uriText))
                    AppServices.currentHandoff = null // 播完本集策略在 UI 启动时设置
                }
                startForeground(NOTIF_ID, buildNotification("正在播放"))
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun buildNotification(text: String): Notification {
        ReminderScheduler.ensureChannels(this)
        val contentIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, ReminderScheduler.CHANNEL_HANDOFF)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("该睡了 · 播放器")
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_PLAY = "com.sleeplock.app.action.PLAY"
        const val EXTRA_URI = "uri"
        private const val NOTIF_ID = 300

        fun play(context: Context, uri: Uri) {
            val intent = Intent(context, LocalPlayerService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_URI, uri.toString())
            }
            context.startForegroundService(intent)
        }
    }
}