package com.sleeplock.core.media

import android.net.Uri

/** 本地播放集（导入的音视频）。durationMs 0 表示未知。 */
data class EpisodeItem(
    val title: String,
    val uri: Uri,
    val durationMs: Long = 0L,
)