package com.sleeplock.core.media

/**
 * 媒体接力关闭策略。
 * Timed：固定时长后尽力暂停全局媒体 + 息屏封锁（第三方平台只能用此模式）。
 * AfterCurrentTrack：播完本集后封锁（仅自家播放器可用）。
 */
sealed class HandoffPolicy {
    data class Timed(val seconds: Int) : HandoffPolicy()

    data object AfterCurrentTrack : HandoffPolicy()

    companion object {
        const val DEFAULT_SECONDS = 30 * 60
        const val MIN_SECONDS = 60
        const val MAX_SECONDS = 12 * 60 * 60

        val PRESET_SECONDS = listOf(15 * 60, 30 * 60, 45 * 60)

        fun clampSeconds(seconds: Int): Int = seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)

        fun default(): HandoffPolicy = Timed(DEFAULT_SECONDS)
    }
}

/** 一次进行中的媒体接力。 */
data class MediaHandoff(
    val platform: PlatformLink,
    val policy: HandoffPolicy,
    val startedAtMillis: Long,
)