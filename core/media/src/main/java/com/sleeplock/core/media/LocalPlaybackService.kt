package com.sleeplock.core.media

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * 自家播放器骨架（Media3 MediaSessionService）。
 * app 模块继承后：在 onPlayerReady 里挂 TrackEndDetector 实现「播完本集封锁」，
 * 并在 manifest 中声明 service（含 FOREGROUND_SERVICE 相关权限与 filter）。
 */
abstract class LocalPlaybackService : MediaSessionService() {

    protected lateinit var player: ExoPlayer
        private set

    protected lateinit var mediaSession: MediaSession
        private set

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build()
        mediaSession = MediaSession.Builder(this, player).build()
        onPlayerReady(player)
    }

    /** 子类挂载 TrackEndDetector / 通知 / 回调的时机。 */
    protected open fun onPlayerReady(player: ExoPlayer) {
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    protected fun playEpisode(uri: Uri) {
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.play()
    }

    override fun onDestroy() {
        mediaSession.run {
            player.release()
            release()
        }
        super.onDestroy()
    }
}