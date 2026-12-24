package com.sleeplock.core.media

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * 播完本集检测：播放器处于播放态且播放头越过当集末尾（容差 1.5s）时触发。
 * 由 app 的自家播放器接入；每次切集后重置。
 */
class TrackEndDetector(
    private val player: Player,
    private val onTrackEnd: () -> Unit,
) : Player.Listener {

    private var pending = false

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        pending = reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
        checkEnd()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) checkEnd()
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)) checkEnd()
    }

    private fun checkEnd() {
        if (!pending) return
        val duration = player.duration
        if (duration != C.TIME_UNSET && duration > 0 && player.currentPosition >= duration - END_EPSILON_MS) {
            pending = false
            onTrackEnd()
        }
    }

    companion object {
        private const val END_EPSILON_MS = 1500L
    }
}